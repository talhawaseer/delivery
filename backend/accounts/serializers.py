from django.contrib.auth import get_user_model, password_validation
from django.core.exceptions import ValidationError as DjangoValidationError
from rest_framework import serializers


class CustomerCredentialsSerializer(serializers.Serializer):
    email = serializers.EmailField(max_length=254)
    password = serializers.CharField(write_only=True, trim_whitespace=False, max_length=256)

    def validate_email(self, value):
        return value.strip().lower()


class CustomerRegistrationSerializer(CustomerCredentialsSerializer):
    def validate_email(self, value):
        email = super().validate_email(value)
        user_model = get_user_model()
        if user_model.objects.filter(email__iexact=email).exists():
            raise serializers.ValidationError("An account with this email is already registered.")
        return email

    def validate(self, attrs):
        user_model = get_user_model()
        candidate = user_model(email=attrs["email"])
        try:
            password_validation.validate_password(attrs["password"], user=candidate)
        except DjangoValidationError as exc:
            raise serializers.ValidationError({"password": list(exc.messages)}) from exc
        return attrs


class CustomerPublicSerializer(serializers.Serializer):
    id = serializers.IntegerField()
    email = serializers.EmailField()


class CsrfBootstrapResponseSerializer(serializers.Serializer):
    csrf_ready = serializers.BooleanField()


class CustomerSessionResponseSerializer(serializers.Serializer):
    authenticated = serializers.BooleanField()
    user = CustomerPublicSerializer(allow_null=True)


class LogoutResponseSerializer(serializers.Serializer):
    logged_out = serializers.BooleanField()


class ApiErrorDetailSerializer(serializers.Serializer):
    code = serializers.CharField()
    detail = serializers.JSONField()


class ApiErrorResponseSerializer(serializers.Serializer):
    error = ApiErrorDetailSerializer()
