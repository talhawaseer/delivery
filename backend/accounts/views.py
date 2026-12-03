import uuid

from django.contrib.auth import authenticate, get_user_model, login, logout
from django.db import IntegrityError, transaction
from django.middleware.csrf import CsrfViewMiddleware
from django.utils.decorators import method_decorator
from django.views.decorators.csrf import ensure_csrf_cookie
from drf_spectacular.utils import OpenApiParameter, extend_schema
from rest_framework import status
from rest_framework.authentication import SessionAuthentication
from rest_framework.exceptions import APIException, PermissionDenied, ValidationError
from rest_framework.permissions import AllowAny, IsAuthenticated
from rest_framework.response import Response
from rest_framework.throttling import ScopedRateThrottle
from rest_framework.views import APIView

from .serializers import (
    ApiErrorResponseSerializer,
    CsrfBootstrapResponseSerializer,
    CustomerCredentialsSerializer,
    CustomerPublicSerializer,
    CustomerRegistrationSerializer,
    CustomerSessionResponseSerializer,
    LogoutResponseSerializer,
)

CSRF_HEADERS = [
    OpenApiParameter("X-CSRFToken", str, OpenApiParameter.HEADER, required=True),
    OpenApiParameter("Origin", str, OpenApiParameter.HEADER, required=True),
]


class CsrfValidationError(PermissionDenied):
    default_detail = "CSRF validation failed. Refresh the security token and try again."
    default_code = "csrf_failed"


class InvalidCustomerCredentials(APIException):
    status_code = status.HTTP_401_UNAUTHORIZED
    default_detail = "Email or password is incorrect."
    default_code = "invalid_credentials"


class CsrfEnforcedAPIView(APIView):
    """Explicitly enforce Django CSRF checks on public DRF mutation views."""

    @staticmethod
    def enforce_csrf(request):
        def callback(_request):
            return None

        middleware = CsrfViewMiddleware(callback)
        failure = middleware.process_view(request._request, callback, (), {})
        if failure is not None:
            raise CsrfValidationError()


class CustomerCsrfView(APIView):
    authentication_classes = []
    permission_classes = [AllowAny]

    @extend_schema(responses=CsrfBootstrapResponseSerializer)
    @method_decorator(ensure_csrf_cookie)
    def get(self, request):
        return Response({"csrf_ready": True})


class CustomerRegistrationView(CsrfEnforcedAPIView):
    authentication_classes = []
    permission_classes = [AllowAny]
    throttle_classes = [ScopedRateThrottle]
    throttle_scope = "customer_registration"

    @extend_schema(
        parameters=CSRF_HEADERS,
        request=CustomerRegistrationSerializer,
        responses={
            201: CustomerPublicSerializer,
            400: ApiErrorResponseSerializer,
            403: ApiErrorResponseSerializer,
            429: ApiErrorResponseSerializer,
        },
        description="Creates a regular customer. Does not authenticate the new account.",
    )
    def post(self, request):
        self.enforce_csrf(request)
        serializer = CustomerRegistrationSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        email = serializer.validated_data["email"]
        password = serializer.validated_data["password"]
        user_model = get_user_model()

        try:
            with transaction.atomic():
                user = user_model.objects.create_user(
                    username=f"customer-{uuid.uuid4().hex}",
                    email=email,
                    password=password,
                    is_staff=False,
                    is_superuser=False,
                    is_active=True,
                )
        except IntegrityError:
            # A concurrent registration can win after serializer validation.
            if user_model.objects.filter(email__iexact=email).exists():
                raise ValidationError({"email": ["An account with this email is already registered."]})
            raise

        return Response(CustomerPublicSerializer(user).data, status=status.HTTP_201_CREATED)


class CustomerLoginView(CsrfEnforcedAPIView):
    authentication_classes = []
    permission_classes = [AllowAny]
    throttle_classes = [ScopedRateThrottle]
    throttle_scope = "customer_login"

    @extend_schema(
        parameters=CSRF_HEADERS,
        request=CustomerCredentialsSerializer,
        responses={
            200: CustomerPublicSerializer,
            400: ApiErrorResponseSerializer,
            401: ApiErrorResponseSerializer,
            403: ApiErrorResponseSerializer,
            429: ApiErrorResponseSerializer,
        },
        description="On success, establishes a Django session and sets an HttpOnly session cookie.",
    )
    def post(self, request):
        self.enforce_csrf(request)
        serializer = CustomerCredentialsSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        email = serializer.validated_data["email"]
        matches = get_user_model().objects.filter(email__iexact=email, is_active=True)
        if matches.count() != 1:
            # Keep the absent-account path closer to the password-hash cost of a real login.
            get_user_model()().set_password(serializer.validated_data["password"])
            raise InvalidCustomerCredentials()

        candidate = matches.first()
        user = authenticate(
            request=request._request,
            username=candidate.get_username(),
            password=serializer.validated_data["password"],
        )
        if user is None or user.is_staff or user.is_superuser:
            raise InvalidCustomerCredentials()

        login(request._request, user)
        return Response(CustomerPublicSerializer(user).data)


class CustomerSessionView(APIView):
    authentication_classes = [SessionAuthentication]
    permission_classes = [AllowAny]

    @extend_schema(responses=CustomerSessionResponseSerializer)
    def get(self, request):
        user = request.user
        is_customer = user.is_authenticated and not user.is_staff and not user.is_superuser
        return Response(
            {
                "authenticated": bool(is_customer),
                "user": CustomerPublicSerializer(user).data if is_customer else None,
            }
        )


class CustomerLogoutView(APIView):
    authentication_classes = [SessionAuthentication]
    permission_classes = [IsAuthenticated]

    @extend_schema(
        parameters=CSRF_HEADERS,
        request=None,
        responses={200: LogoutResponseSerializer, 401: ApiErrorResponseSerializer, 403: ApiErrorResponseSerializer},
        description="Requires an authenticated customer session; invalidates that Django session.",
    )
    def post(self, request):
        if request.user.is_staff or request.user.is_superuser:
            raise PermissionDenied("Staff sessions cannot be logged out through customer authentication.")
        logout(request._request)
        return Response({"logged_out": True})
