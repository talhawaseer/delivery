from django.conf import settings
from django.core.validators import RegexValidator
from django.db import models
from decimal import Decimal
from django.core.validators import MinValueValidator

from common.models import TimeStampedModel

phone_validator = RegexValidator(
    regex=r"^[0-9+()\-\s]{7,30}$",
    message="Enter a valid rider contact number.",
)


class DeliveryZone(TimeStampedModel):
    code = models.SlugField(max_length=40, unique=True)
    name = models.CharField(max_length=120)
    is_active = models.BooleanField(default=True)

    class Meta:
        ordering = ("name",)


class DeliveryFeeRule(TimeStampedModel):
    class Category(models.TextChoices):
        FOOD = "food", "Food"
        GROCERY = "grocery", "Groceries"

    zone = models.ForeignKey(DeliveryZone, on_delete=models.PROTECT, related_name="fee_rules")
    category_type = models.CharField(max_length=20, choices=Category.choices)
    fee = models.DecimalField(max_digits=12, decimal_places=2, validators=[MinValueValidator(Decimal("0.00"))])

    class Meta:
        ordering = ("zone", "category_type")
        constraints = [
            models.UniqueConstraint(fields=("zone", "category_type"), name="unique_delivery_fee_zone_category"),
            models.CheckConstraint(condition=models.Q(fee__gte=0), name="delivery_fee_non_negative"),
        ]


class DeliverySlot(TimeStampedModel):
    delivery_date = models.DateField()
    starts_at = models.TimeField()
    ends_at = models.TimeField()
    is_active = models.BooleanField(default=True)

    class Meta:
        ordering = ("delivery_date", "starts_at")
        constraints = [
            models.UniqueConstraint(fields=("delivery_date", "starts_at", "ends_at"), name="unique_delivery_slot"),
            models.CheckConstraint(condition=models.Q(ends_at__gt=models.F("starts_at")), name="delivery_slot_positive_duration"),
        ]


class RiderAssignment(TimeStampedModel):
    order = models.OneToOneField("orders.Order", on_delete=models.CASCADE, related_name="rider_assignment")
    rider_name = models.CharField(max_length=120)
    rider_phone = models.CharField(max_length=30, validators=[phone_validator])
    assigned_by = models.ForeignKey(
        settings.AUTH_USER_MODEL,
        on_delete=models.SET_NULL,
        null=True,
        blank=True,
        related_name="rider_assignments",
    )
    assigned_at = models.DateTimeField(auto_now=True)

    class Meta:
        permissions = (
            ("assign_rider", "Can assign rider details"),
            ("change_delivery_status", "Can change delivery status"),
        )


class RiderAssignmentHistory(models.Model):
    order = models.ForeignKey("orders.Order", on_delete=models.CASCADE, related_name="rider_assignment_history")
    rider_name = models.CharField(max_length=120)
    rider_phone = models.CharField(max_length=30, validators=[phone_validator])
    actor = models.ForeignKey(
        settings.AUTH_USER_MODEL,
        on_delete=models.SET_NULL,
        null=True,
        blank=True,
        related_name="rider_assignment_changes",
    )
    created_at = models.DateTimeField(auto_now_add=True)

    class Meta:
        ordering = ("-created_at", "-id")
        indexes = [models.Index(fields=("order", "-created_at"))]
