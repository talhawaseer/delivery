import uuid
from decimal import Decimal

from django.conf import settings
from django.core.validators import MinValueValidator
from django.db import models

from common.models import TimeStampedModel

ORDER_STATUS_PLACED = "placed"
ORDER_STATUS_CONFIRMED = "confirmed"
ORDER_STATUS_PREPARING = "preparing"
ORDER_STATUS_READY_FOR_DISPATCH = "ready_for_dispatch"
ORDER_STATUS_OUT_FOR_DELIVERY = "out_for_delivery"
ORDER_STATUS_DELIVERED = "delivered"
ORDER_STATUS_REJECTED = "rejected"
ORDER_STATUS_CANCELLED = "cancelled"
ORDER_STATUS_DELIVERY_FAILED = "delivery_failed"

ORDER_STATUS_CHOICES = (
    (ORDER_STATUS_PLACED, "Placed"),
    (ORDER_STATUS_CONFIRMED, "Confirmed"),
    (ORDER_STATUS_PREPARING, "Preparing"),
    (ORDER_STATUS_READY_FOR_DISPATCH, "Ready for Dispatch"),
    (ORDER_STATUS_OUT_FOR_DELIVERY, "Out for Delivery"),
    (ORDER_STATUS_DELIVERED, "Delivered"),
    (ORDER_STATUS_REJECTED, "Rejected"),
    (ORDER_STATUS_CANCELLED, "Cancelled"),
    (ORDER_STATUS_DELIVERY_FAILED, "Delivery Failed"),
)

PAYMENT_METHOD_CHOICES = (("cod", "Cash on delivery"), ("bank_transfer", "Bank transfer"))
PAYMENT_STATE_CHOICES = (
    ("pending", "Pending"),
    ("verified", "Verified"),
    ("rejected", "Rejected"),
    ("collected", "Collected"),
)


def generate_public_reference():
    return f"HD-{uuid.uuid4().hex[:16].upper()}"


class Order(TimeStampedModel):
    public_reference = models.CharField(max_length=19, unique=True, default=generate_public_reference, editable=False)
    idempotency_key = models.CharField(max_length=128, unique=True, null=True, blank=True, editable=False)
    customer = models.ForeignKey(
        settings.AUTH_USER_MODEL,
        on_delete=models.PROTECT,
        null=True,
        blank=True,
        related_name="orders",
    )
    customer_contact_snapshot = models.JSONField(default=dict, blank=True)
    delivery_address_snapshot = models.JSONField(default=dict, blank=True)
    status = models.CharField(max_length=32, choices=ORDER_STATUS_CHOICES, default=ORDER_STATUS_PLACED, db_index=True)
    subtotal = models.DecimalField(max_digits=12, decimal_places=2, validators=[MinValueValidator(Decimal("0.00"))])
    discount_amount = models.DecimalField(
        max_digits=12, decimal_places=2, default=Decimal("0.00"), validators=[MinValueValidator(Decimal("0.00"))]
    )
    delivery_fee = models.DecimalField(
        max_digits=12, decimal_places=2, default=Decimal("0.00"), validators=[MinValueValidator(Decimal("0.00"))]
    )
    tax_amount = models.DecimalField(
        max_digits=12, decimal_places=2, default=Decimal("0.00"), validators=[MinValueValidator(Decimal("0.00"))]
    )
    grand_total = models.DecimalField(max_digits=12, decimal_places=2, validators=[MinValueValidator(Decimal("0.00"))])
    currency = models.CharField(max_length=3, default="PKR", editable=False)
    payment_method = models.CharField(max_length=20, choices=PAYMENT_METHOD_CHOICES, default="cod")
    payment_state = models.CharField(max_length=20, choices=PAYMENT_STATE_CHOICES, default="pending")

    class Meta:
        permissions = (("verify_payment", "Can verify bank-transfer payments"),)
        ordering = ("-created_at", "-id")
        indexes = [
            models.Index(fields=("customer", "-created_at")),
            models.Index(fields=("status", "-created_at")),
        ]
        constraints = [
            models.CheckConstraint(condition=models.Q(subtotal__gte=0), name="order_subtotal_non_negative"),
            models.CheckConstraint(condition=models.Q(discount_amount__gte=0), name="order_discount_non_negative"),
            models.CheckConstraint(condition=models.Q(delivery_fee__gte=0), name="order_delivery_fee_non_negative"),
            models.CheckConstraint(condition=models.Q(tax_amount__gte=0), name="order_tax_non_negative"),
            models.CheckConstraint(condition=models.Q(grand_total__gte=0), name="order_grand_total_non_negative"),
        ]


class OrderItem(models.Model):
    order = models.ForeignKey(Order, on_delete=models.CASCADE, related_name="items")
    product = models.ForeignKey("catalog.Product", on_delete=models.PROTECT, null=True, blank=True, related_name="order_items")
    product_name_snapshot = models.CharField(max_length=180)
    sku_snapshot = models.CharField(max_length=80)
    category_snapshot = models.CharField(max_length=120)
    unit_price = models.DecimalField(max_digits=12, decimal_places=2, validators=[MinValueValidator(Decimal("0.00"))])
    quantity = models.PositiveIntegerField(validators=[MinValueValidator(1)])
    line_total = models.DecimalField(max_digits=12, decimal_places=2, validators=[MinValueValidator(Decimal("0.00"))])

    class Meta:
        ordering = ("id",)
        indexes = [models.Index(fields=("order", "product"))]
        constraints = [
            models.CheckConstraint(condition=models.Q(unit_price__gte=0), name="order_item_unit_price_non_negative"),
            models.CheckConstraint(condition=models.Q(quantity__gte=1), name="order_item_quantity_positive"),
            models.CheckConstraint(condition=models.Q(line_total__gte=0), name="order_item_line_total_non_negative"),
        ]


class OrderStatusHistory(models.Model):
    order = models.ForeignKey(Order, on_delete=models.CASCADE, related_name="status_history")
    previous_status = models.CharField(max_length=32, choices=ORDER_STATUS_CHOICES, null=True, blank=True)
    new_status = models.CharField(max_length=32, choices=ORDER_STATUS_CHOICES)
    actor = models.ForeignKey(
        settings.AUTH_USER_MODEL,
        on_delete=models.SET_NULL,
        null=True,
        blank=True,
        related_name="order_status_changes",
    )
    reason = models.TextField(blank=True)
    created_at = models.DateTimeField(auto_now_add=True)

    class Meta:
        ordering = ("created_at", "id")
        indexes = [models.Index(fields=("order", "created_at"))]
