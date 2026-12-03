from rest_framework import serializers

from .models import DeliveryFeeRule, DeliverySlot, DeliveryZone


class DeliveryFeeRuleSerializer(serializers.ModelSerializer):
    class Meta:
        model = DeliveryFeeRule
        fields = ("id", "zone", "category_type", "fee", "created_at", "updated_at")
        read_only_fields = ("id", "created_at", "updated_at")


class DeliveryZoneSerializer(serializers.ModelSerializer):
    fee_rules = DeliveryFeeRuleSerializer(many=True, read_only=True)

    class Meta:
        model = DeliveryZone
        fields = ("id", "code", "name", "is_active", "fee_rules", "created_at", "updated_at")
        read_only_fields = ("id", "created_at", "updated_at", "fee_rules")


class DeliverySlotSerializer(serializers.ModelSerializer):
    class Meta:
        model = DeliverySlot
        fields = ("id", "delivery_date", "starts_at", "ends_at", "is_active", "created_at", "updated_at")
        read_only_fields = ("id", "created_at", "updated_at")
