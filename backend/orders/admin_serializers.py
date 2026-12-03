from rest_framework import serializers

from deliveries.models import RiderAssignment, RiderAssignmentHistory, phone_validator

from .models import ORDER_STATUS_CHOICES, Order, OrderItem, OrderStatusHistory


class AdminOrderItemSerializer(serializers.ModelSerializer):
    class Meta:
        model = OrderItem
        fields = (
            "product_name_snapshot", "sku_snapshot", "category_snapshot", "unit_price", "quantity", "line_total",
        )


class OrderStatusHistorySerializer(serializers.ModelSerializer):
    actor_username = serializers.CharField(source="actor.username", read_only=True, default=None)

    class Meta:
        model = OrderStatusHistory
        fields = ("previous_status", "new_status", "actor_username", "reason", "created_at")


class RiderAssignmentHistorySerializer(serializers.ModelSerializer):
    actor_username = serializers.CharField(source="actor.username", read_only=True, default=None)

    class Meta:
        model = RiderAssignmentHistory
        fields = ("rider_name", "rider_phone", "actor_username", "created_at")


class RiderAssignmentSerializer(serializers.ModelSerializer):
    assigned_by_username = serializers.CharField(source="assigned_by.username", read_only=True, default=None)

    class Meta:
        model = RiderAssignment
        fields = ("rider_name", "rider_phone", "assigned_at", "assigned_by_username")
        read_only_fields = ("assigned_at", "assigned_by_username")


class AdminOrderListSerializer(serializers.ModelSerializer):
    customer_name = serializers.SerializerMethodField()
    rider_assigned = serializers.SerializerMethodField()

    class Meta:
        model = Order
        fields = (
            "public_reference", "customer_name", "created_at", "grand_total", "currency", "payment_method",
            "payment_state", "status", "rider_assigned",
        )

    def get_customer_name(self, obj) -> str:
        if not obj.customer:
            return "Guest customer"
        return obj.customer.get_full_name() or obj.customer.username

    def get_rider_assigned(self, obj) -> bool:
        return hasattr(obj, "rider_assignment")


class AdminOrderDetailSerializer(serializers.ModelSerializer):
    items = AdminOrderItemSerializer(many=True, read_only=True)
    status_history = OrderStatusHistorySerializer(many=True, read_only=True)
    rider_assignment = RiderAssignmentSerializer(read_only=True)
    rider_assignment_history = RiderAssignmentHistorySerializer(many=True, read_only=True)
    payment_receipt_id = serializers.SerializerMethodField()
    payment_receipt_state = serializers.SerializerMethodField()

    def get_payment_receipt_id(self, obj):
        return getattr(obj, "payment_receipt", None).pk if hasattr(obj, "payment_receipt") else None

    def get_payment_receipt_state(self, obj):
        return getattr(obj, "payment_receipt", None).state if hasattr(obj, "payment_receipt") else None

    class Meta:
        model = Order
        fields = (
            "public_reference", "customer_contact_snapshot", "delivery_address_snapshot", "status", "subtotal",
            "discount_amount", "delivery_fee", "tax_amount", "grand_total", "currency", "payment_method", "payment_state", "payment_receipt_id", "payment_receipt_state",
            "created_at", "updated_at", "items", "status_history", "rider_assignment", "rider_assignment_history",
        )
        read_only_fields = fields


class OrderTransitionSerializer(serializers.Serializer):
    new_status = serializers.ChoiceField(choices=ORDER_STATUS_CHOICES)
    reason = serializers.CharField(required=False, allow_blank=True, max_length=1000)


class RiderAssignmentWriteSerializer(serializers.Serializer):
    rider_name = serializers.CharField(max_length=120, trim_whitespace=True)
    rider_phone = serializers.CharField(max_length=30, trim_whitespace=True, validators=[phone_validator])
