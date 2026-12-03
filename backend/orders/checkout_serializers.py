from rest_framework import serializers

from .models import PAYMENT_METHOD_CHOICES


class CheckoutItemSerializer(serializers.Serializer):
    product_id = serializers.IntegerField(min_value=1)
    quantity = serializers.IntegerField(min_value=1)


class CheckoutSerializer(serializers.Serializer):
    items = CheckoutItemSerializer(many=True, allow_empty=False)
    full_name = serializers.CharField(max_length=160)
    phone = serializers.CharField(max_length=30)
    email = serializers.EmailField(required=False, allow_blank=True)
    address = serializers.CharField(max_length=500)
    area = serializers.CharField(max_length=120)
    zone_id = serializers.IntegerField(min_value=1)
    slot_id = serializers.IntegerField(min_value=1)
    payment_method = serializers.ChoiceField(choices=PAYMENT_METHOD_CHOICES)
    idempotency_key = serializers.CharField(max_length=128, required=False, allow_blank=False)

    def validate_items(self, value):
        product_ids = [item["product_id"] for item in value]
        if len(product_ids) != len(set(product_ids)):
            raise serializers.ValidationError("Each product may appear only once.")
        return value
