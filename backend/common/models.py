from decimal import Decimal

from django.core.validators import MinValueValidator
from django.db import models


class TimeStampedModel(models.Model):
    """Optional base for future domain records that need audit timestamps."""

    created_at = models.DateTimeField(auto_now_add=True)
    updated_at = models.DateTimeField(auto_now=True)

    class Meta:
        abstract = True


class PlatformSettings(TimeStampedModel):
    minimum_order_amount = models.DecimalField(max_digits=12, decimal_places=2, null=True, blank=True, validators=[MinValueValidator(Decimal("0.00"))])
    tax_enabled = models.BooleanField(null=True, blank=True)
    tax_rate_percent = models.DecimalField(max_digits=5, decimal_places=2, null=True, blank=True, validators=[MinValueValidator(Decimal("0.00"))])
    guest_email_required = models.BooleanField(null=True, blank=True)
    cancellation_before_confirmation = models.BooleanField(null=True, blank=True)
    cancellation_after_confirmation = models.BooleanField(null=True, blank=True)
    cancellation_reason_required = models.BooleanField(null=True, blank=True)
    refund_approval_authority = models.CharField(max_length=160, blank=True)
    bank_transfer_refund_method = models.CharField(max_length=160, blank=True)
    cod_cancellation_handling = models.CharField(max_length=160, blank=True)
    refund_audit_required = models.BooleanField(null=True, blank=True)
    mixed_category_fee_strategy = models.CharField(max_length=20, default="sum", editable=False)
    promotions_enabled = models.BooleanField(default=False, editable=False)

    class Meta:
        permissions = (("manage_platformsettings", "Can manage platform settings"),)

    def save(self, *args, **kwargs):
        self.pk = 1
        # Guest email collection is deferred to the next version.
        self.guest_email_required = False
        self.mixed_category_fee_strategy = "sum"
        self.promotions_enabled = False
        return super().save(*args, **kwargs)
