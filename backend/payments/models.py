from django.conf import settings
from django.core.exceptions import ValidationError
from django.db import models


def validate_receipt_size(value):
    if value.size > 5 * 1024 * 1024:
        raise ValidationError("Receipt must be 5 MB or smaller.")


class PaymentReceipt(models.Model):
    order = models.OneToOneField("orders.Order", on_delete=models.PROTECT, related_name="payment_receipt")
    receipt = models.FileField(upload_to="payment-receipts/%Y/%m/", validators=[validate_receipt_size])
    state = models.CharField(max_length=20, choices=(("pending", "Pending"), ("verified", "Verified"), ("rejected", "Rejected")), default="pending")
    verified_by = models.ForeignKey(settings.AUTH_USER_MODEL, null=True, blank=True, on_delete=models.SET_NULL, related_name="verified_payment_receipts")
    verified_at = models.DateTimeField(null=True, blank=True)
    rejection_reason = models.CharField(max_length=500, blank=True)
    created_at = models.DateTimeField(auto_now_add=True)

    def clean(self):
        super().clean()
        if self.order_id and self.order.payment_method != "bank_transfer":
            raise ValidationError("Only bank-transfer orders can have a receipt.")
