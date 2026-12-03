from django.conf import settings
from django.core.exceptions import ValidationError
from django.core.validators import MinValueValidator
from django.db import models

from catalog.models import Product
from common.models import TimeStampedModel


class InventoryStock(TimeStampedModel):
    product = models.OneToOneField(Product, on_delete=models.PROTECT, related_name="inventory_stock")
    quantity = models.PositiveIntegerField(default=0, validators=[MinValueValidator(0)])

    class Meta:
        ordering = ("product__name",)
        constraints = [
            models.CheckConstraint(condition=models.Q(quantity__gte=0), name="inventory_quantity_non_negative"),
        ]

    def __str__(self):
        return f"{self.product.sku}: {self.quantity}"


class InventoryAdjustment(models.Model):
    product = models.ForeignKey(Product, on_delete=models.PROTECT, related_name="inventory_adjustments")
    quantity_delta = models.IntegerField()
    quantity_before = models.PositiveIntegerField()
    quantity_after = models.PositiveIntegerField()
    reason = models.CharField(max_length=500)
    actor = models.ForeignKey(
        settings.AUTH_USER_MODEL,
        on_delete=models.SET_NULL,
        null=True,
        blank=True,
        related_name="inventory_adjustments",
    )
    created_at = models.DateTimeField(auto_now_add=True)

    class Meta:
        ordering = ("-created_at", "-id")
        indexes = [
            models.Index(fields=("product", "-created_at")),
            models.Index(fields=("actor", "-created_at")),
        ]
        constraints = [
            models.CheckConstraint(condition=~models.Q(quantity_delta=0), name="inventory_adjustment_non_zero"),
            models.CheckConstraint(condition=models.Q(quantity_before__gte=0), name="inventory_before_non_negative"),
            models.CheckConstraint(condition=models.Q(quantity_after__gte=0), name="inventory_after_non_negative"),
        ]

    def __str__(self):
        return f"{self.product.sku}: {self.quantity_delta:+d}"

    def save(self, *args, **kwargs):
        if self.pk:
            raise ValidationError("Inventory adjustment records are immutable.")
        return super().save(*args, **kwargs)

    def delete(self, *args, **kwargs):
        raise ValidationError("Inventory adjustment records cannot be deleted.")
