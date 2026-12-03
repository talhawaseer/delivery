from django.db import IntegrityError
from drf_spectacular.utils import extend_schema
from rest_framework import permissions, status
from rest_framework.response import Response
from rest_framework.views import APIView

from .checkout_serializers import CheckoutSerializer
from .checkout_services import CheckoutError, create_checkout_order
from .serializers import OrderReadSerializer


class CheckoutView(APIView):
    permission_classes = [permissions.AllowAny]

    @extend_schema(request=CheckoutSerializer, responses={201: OrderReadSerializer, 200: OrderReadSerializer})
    def post(self, request):
        serializer = CheckoutSerializer(data={**request.data, "idempotency_key": request.data.get("idempotency_key") or request.headers.get("Idempotency-Key", "")})
        serializer.is_valid(raise_exception=True)
        try:
            order, created = create_checkout_order(customer=request.user if request.user.is_authenticated else None, data=serializer.validated_data)
        except CheckoutError as exc:
            return Response({"error": {"code": "checkout_invalid", "detail": str(exc)}}, status=status.HTTP_400_BAD_REQUEST)
        except IntegrityError:
            return Response({"error": {"code": "duplicate_checkout", "detail": "This checkout request has already been submitted."}}, status=status.HTTP_409_CONFLICT)
        return Response(OrderReadSerializer(order).data, status=status.HTTP_201_CREATED if created else status.HTTP_200_OK)


class GuestOrderLookupView(APIView):
    permission_classes = [permissions.AllowAny]

    def post(self, request):
        reference = str(request.data.get("public_reference", "")).strip()
        phone = str(request.data.get("phone", "")).strip()
        order = __import__("orders.models", fromlist=["Order"]).Order.objects.filter(public_reference=reference, customer_contact_snapshot__phone=phone).prefetch_related("items").first()
        if not order:
            return Response({"error": {"code": "order_not_found", "detail": "Order reference or phone number is incorrect."}}, status=404)
        return Response(OrderReadSerializer(order).data)
