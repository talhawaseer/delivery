from rest_framework import serializers

from .models import PlatformSettings


class PlatformSettingsSerializer(serializers.ModelSerializer):
    class Meta:
        model = PlatformSettings
        fields = ("minimum_order_amount", "tax_enabled", "tax_rate_percent", "guest_email_required", "cancellation_before_confirmation", "cancellation_after_confirmation", "cancellation_reason_required", "refund_approval_authority", "bank_transfer_refund_method", "cod_cancellation_handling", "refund_audit_required", "mixed_category_fee_strategy", "promotions_enabled", "updated_at")
        read_only_fields = ("guest_email_required", "mixed_category_fee_strategy", "promotions_enabled", "updated_at")

    def to_representation(self, instance):
        data = super().to_representation(instance)
        data["guest_email_required"] = False
        return data

    def validate_tax_rate_percent(self, value):
        if value is not None and value > 100:
            raise serializers.ValidationError("Tax rate cannot exceed 100 percent.")
        return value
