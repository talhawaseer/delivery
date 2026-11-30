from io import BytesIO
from decimal import Decimal

from django.contrib.auth import get_user_model
from django.contrib.auth.models import Permission
from django.core.files.uploadedfile import SimpleUploadedFile
from django.urls import reverse
from rest_framework.test import APITestCase

from catalog.models import Category, Product
from orders.services import create_order_record
from .models import PaymentReceipt


class PaymentReceiptApiTests(APITestCase):
    def setUp(self):
        self.customer = get_user_model().objects.create_user(username="receipt-customer", password="synthetic-password")
        self.staff = get_user_model().objects.create_user(username="receipt-staff", password="synthetic-password", is_staff=True)
        permission = Permission.objects.get(codename="verify_payment", content_type__app_label="orders")
        self.staff.user_permissions.add(permission)
        category = Category.objects.create(name="Food", slug="receipt-food", category_type="food")
        product = Product.objects.create(category=category, name="Receipt Product", sku="RCP-001", price=Decimal("10.00"))
        self.order = create_order_record(customer=self.customer, contact_snapshot={"full_name": "Synthetic", "phone": "03000000000"}, address_snapshot={}, payment_method="bank_transfer", subtotal=Decimal("10.00"), discount_amount=Decimal("0.00"), delivery_fee=Decimal("0.00"), grand_total=Decimal("10.00"), items=[{"product": product, "product_name_snapshot": product.name, "sku_snapshot": product.sku, "category_snapshot": category.name, "unit_price": product.price, "quantity": 1, "line_total": product.price}]).order

    def test_guest_receipt_upload_stays_pending_until_staff_verifies(self):
        upload = SimpleUploadedFile("receipt.pdf", b"synthetic receipt", content_type="application/pdf")
        response = self.client.post(reverse("api-v1:payment-receipt-upload", args=[self.order.public_reference]), {"phone": "03000000000", "receipt": upload}, format="multipart")
        self.assertEqual(response.status_code, 201)
        self.assertEqual(PaymentReceipt.objects.get(order=self.order).state, "pending")
        self.client.force_authenticate(self.staff)
        verification = self.client.post(reverse("api-v1:payment-verify", args=[response.data["id"]]), {"state": "verified"}, format="json")
        self.assertEqual(verification.status_code, 200)
        self.order.refresh_from_db()
        self.assertEqual(self.order.payment_state, "verified")
