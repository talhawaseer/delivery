from rest_framework import serializers

from .models import Cart, CartItem
from .services import (
    CartError,
    InsufficientCartStockError,
    ProductUnavailableError,
    merge_guest_items,
    set_cart_item,
)


class CartItemSerializer(serializers.ModelSerializer):
    product_id = serializers.IntegerField(read_only=True)
    product_name = serializers.CharField(source="product.name", read_only=True)
    image_url = serializers.CharField(source="product.image_url", read_only=True)
    unit_price = serializers.DecimalField(source="current_unit_price", max_digits=12, decimal_places=2, read_only=True)
    line_subtotal = serializers.DecimalField(source="current_line_subtotal", max_digits=12, decimal_places=2, read_only=True)
    price_changed = serializers.BooleanField(read_only=True)

    class Meta:
        model = CartItem
        fields = (
            "id",
            "product_id",
            "product_name",
            "image_url",
            "quantity",
            "unit_price",
            "line_subtotal",
            "price_changed",
        )


class CartSerializer(serializers.ModelSerializer):
    items = CartItemSerializer(many=True, read_only=True)
    subtotal = serializers.DecimalField(max_digits=12, decimal_places=2, read_only=True)

    class Meta:
        model = Cart
        fields = ("id", "items", "subtotal", "updated_at")
        read_only_fields = fields

    def to_representation(self, instance):
        data = super().to_representation(instance)
        data["subtotal"] = instance.subtotal
        return data


class CartItemWriteSerializer(serializers.Serializer):
    product_id = serializers.IntegerField(min_value=1)
    quantity = serializers.IntegerField(min_value=1)

    def create(self, validated_data):
        try:
            return set_cart_item(customer=self.context["request"].user, **validated_data).item
        except (CartError, ProductUnavailableError, InsufficientCartStockError) as exc:
            raise serializers.ValidationError({"cart": str(exc)}) from exc


class CartItemValidationSerializer(serializers.Serializer):
    product_id = serializers.IntegerField(min_value=1)
    quantity = serializers.IntegerField(min_value=1)


class GuestCartItemSerializer(serializers.Serializer):
    product_id = serializers.IntegerField(min_value=1)
    quantity = serializers.IntegerField(min_value=1)


class CartMergeSerializer(serializers.Serializer):
    items = GuestCartItemSerializer(many=True, allow_empty=True)

    def create(self, validated_data):
        return merge_guest_items(customer=self.context["request"].user, guest_items=validated_data["items"])
