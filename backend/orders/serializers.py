from rest_framework import serializers

from .models import Order, OrderItem


class OrderItemReadSerializer(serializers.ModelSerializer):
    class Meta:
        model = OrderItem
        fields = ("product_name_snapshot", "sku_snapshot", "category_snapshot", "unit_price", "quantity", "line_total")


class OrderReadSerializer(serializers.ModelSerializer):
    items = OrderItemReadSerializer(many=True, read_only=True)

    class Meta:
        model = Order
        fields = (
            "public_reference", "status", "subtotal", "discount_amount", "delivery_fee", "grand_total",
            "tax_amount", "currency", "payment_method", "payment_state", "created_at", "updated_at", "items",
        )
        read_only_fields = fields
