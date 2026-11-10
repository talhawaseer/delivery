from rest_framework import serializers

from catalog.models import Product

from .models import InventoryAdjustment, InventoryStock
from .services import InsufficientStockError, adjust_stock


class InventoryStockSerializer(serializers.ModelSerializer):
    product_name = serializers.CharField(source="product.name", read_only=True)
    sku = serializers.CharField(source="product.sku", read_only=True)

    class Meta:
        model = InventoryStock
        fields = ("id", "product", "product_name", "sku", "quantity", "created_at", "updated_at")
        read_only_fields = fields


class InventoryAdjustmentSerializer(serializers.ModelSerializer):
    product = serializers.PrimaryKeyRelatedField(queryset=Product.objects.all())
    actor_username = serializers.CharField(source="actor.username", read_only=True)

    class Meta:
        model = InventoryAdjustment
        fields = (
            "id",
            "product",
            "quantity_delta",
            "quantity_before",
            "quantity_after",
            "reason",
            "actor_username",
            "created_at",
        )
        read_only_fields = ("id", "quantity_before", "quantity_after", "actor_username", "created_at")

    def validate_quantity_delta(self, value):
        if value == 0:
            raise serializers.ValidationError("quantity_delta must not be zero.")
        return value

    def create(self, validated_data):
        actor = self.context["request"].user
        product = validated_data.pop("product")
        try:
            result = adjust_stock(product_id=product.pk, actor=actor, **validated_data)
        except InsufficientStockError as exc:
            raise serializers.ValidationError({"quantity_delta": str(exc)}) from exc
        return result.adjustment
