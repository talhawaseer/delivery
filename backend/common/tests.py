from decimal import Decimal

from django.contrib.auth import get_user_model
from django.contrib.auth.models import Permission
from django.urls import reverse
from rest_framework.test import APITestCase

from deliveries.models import DeliveryFeeRule, DeliverySlot, DeliveryZone
from .models import PlatformSettings


class PlatformSettingsApiTests(APITestCase):
    def setUp(self):
        self.staff = get_user_model().objects.create_user(username="settings-staff", password="synthetic-password", is_staff=True)
        self.permission = Permission.objects.get(codename="manage_platformsettings", content_type__app_label="common")
        self.staff.user_permissions.add(self.permission)

    def test_settings_are_staff_permission_protected(self):
        url = reverse("api-v1:admin-settings")
        self.assertIn(self.client.get(url).status_code, (401, 403))
        self.client.force_authenticate(self.staff)
        response = self.client.get(url)
        self.assertEqual(response.status_code, 200)
        self.assertFalse(response.data["tax_enabled"])

    def test_staff_can_save_checkout_requirements(self):
        self.client.force_authenticate(self.staff)
        response = self.client.patch(reverse("api-v1:admin-settings"), {"minimum_order_amount": "500.00", "tax_enabled": True, "tax_rate_percent": "15.00", "guest_email_required": True}, format="json")
        self.assertEqual(response.status_code, 200)
        settings = PlatformSettings.objects.get(pk=1)
        self.assertEqual(settings.minimum_order_amount, Decimal("500.00"))
        self.assertTrue(settings.tax_enabled)
        self.assertEqual(settings.tax_rate_percent, Decimal("15.00"))
        self.assertFalse(settings.guest_email_required)
        self.assertFalse(response.data["guest_email_required"])

    def test_staff_can_configure_fixed_fees_and_slots(self):
        self.client.force_authenticate(self.staff)
        zone_response = self.client.post(reverse("api-v1:admin-settings-zones"), {"code": "test-zone", "name": "Test Zone", "is_active": True}, format="json")
        self.assertEqual(zone_response.status_code, 201)
        zone_id = zone_response.data["id"]
        fee_response = self.client.post(reverse("api-v1:admin-settings-fees"), {"zone": zone_id, "category_type": "food", "fee": "100.00"}, format="json")
        self.assertEqual(fee_response.status_code, 201)
        slot_response = self.client.post(reverse("api-v1:admin-settings-slots"), {"delivery_date": "2030-01-01", "starts_at": "09:00", "ends_at": "11:00", "is_active": True}, format="json")
        self.assertEqual(slot_response.status_code, 201)
        self.assertTrue(DeliveryZone.objects.filter(code="test-zone").exists())
        self.assertTrue(DeliveryFeeRule.objects.filter(zone_id=zone_id, category_type="food").exists())
        self.assertTrue(DeliverySlot.objects.filter(delivery_date="2030-01-01").exists())
