from decimal import Decimal

from django.urls import reverse
from rest_framework.test import APITestCase

from catalog.models import Category, Product
from common.models import PlatformSettings
from deliveries.models import DeliverySlot, DeliveryZone, DeliveryFeeRule
from inventory.models import InventoryStock


class CheckoutApiTests(APITestCase):
    def setUp(self):
        category = Category.objects.create(name="Food", slug="food", category_type="food")
        self.product = Product.objects.create(category=category, name="Bread", sku="BRD-001", price=Decimal("120.00"))
        InventoryStock.objects.create(product=self.product, quantity=5)
        self.zone = DeliveryZone.objects.create(code="checkout-zone", name="Checkout Zone")
        DeliveryFeeRule.objects.create(zone=self.zone, category_type="food", fee=Decimal("100.00"))
        self.slot = DeliverySlot.objects.create(delivery_date="2030-01-01", starts_at="09:00", ends_at="11:00")
        PlatformSettings.objects.create(pk=1)

    def payload(self, **overrides):
        data = {"items": [{"product_id": self.product.pk, "quantity": 2}], "full_name": "Synthetic Guest", "phone": "03001234567", "email": "", "address": "1 Demo Street", "area": "Demo Area", "zone_id": self.zone.pk, "slot_id": self.slot.pk, "payment_method": "cod", "idempotency_key": "checkout-test-1"}
        data.update(overrides)
        return data

    def test_guest_checkout_calculates_server_totals_and_lookup(self):
        response = self.client.post(reverse("api-v1:order-checkout"), self.payload(), format="json")
        self.assertEqual(response.status_code, 201)
        self.assertEqual(response.data["subtotal"], "240.00")
        self.assertEqual(response.data["delivery_fee"], "100.00")
        self.assertEqual(response.data["grand_total"], "340.00")
        lookup = self.client.post(reverse("api-v1:order-guest-lookup"), {"public_reference": response.data["public_reference"], "phone": "03001234567"}, format="json")
        self.assertEqual(lookup.status_code, 200)

    def test_checkout_rejects_insufficient_stock_and_duplicate_key_returns_existing_order(self):
        response = self.client.post(reverse("api-v1:order-checkout"), self.payload(items=[{"product_id": self.product.pk, "quantity": 9}]), format="json")
        self.assertEqual(response.status_code, 400)
        response = self.client.post(reverse("api-v1:order-checkout"), self.payload(), format="json")
        duplicate = self.client.post(reverse("api-v1:order-checkout"), self.payload(), format="json")
        self.assertEqual(response.status_code, 201)
        self.assertEqual(duplicate.status_code, 200)
        self.assertEqual(duplicate.data["public_reference"], response.data["public_reference"])
