import django.core.validators
import django.db.models.deletion
from django.conf import settings
from django.db import migrations, models


class Migration(migrations.Migration):
    initial = True
    dependencies = [("orders", "0003_order_order_tax_non_negative"), migrations.swappable_dependency(settings.AUTH_USER_MODEL)]
    operations = [migrations.CreateModel(name="PaymentReceipt", fields=[("id", models.BigAutoField(auto_created=True, primary_key=True, serialize=False, verbose_name="ID")), ("receipt", models.FileField(upload_to="payment-receipts/%Y/%m/", validators=[django.core.validators.FileExtensionValidator(allowed_extensions=["jpg", "jpeg", "png", "pdf"]), django.core.validators.MaxValueValidator(5242880)])), ("state", models.CharField(choices=[("pending", "Pending"), ("verified", "Verified"), ("rejected", "Rejected")], default="pending", max_length=20)), ("verified_at", models.DateTimeField(blank=True, null=True)), ("rejection_reason", models.CharField(blank=True, max_length=500)), ("created_at", models.DateTimeField(auto_now_add=True)), ("order", models.OneToOneField(on_delete=django.db.models.deletion.PROTECT, related_name="payment_receipt", to="orders.order")), ("verified_by", models.ForeignKey(blank=True, null=True, on_delete=django.db.models.deletion.SET_NULL, related_name="verified_payment_receipts", to=settings.AUTH_USER_MODEL))])]
