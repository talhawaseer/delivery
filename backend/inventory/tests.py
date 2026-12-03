from decimal import Decimal

from django.contrib.auth import get_user_model
from django.contrib.auth.models import Permission
from django.core.exceptions import ValidationError
from django.db import IntegrityError
from django.urls import reverse
from rest_framework import status
from rest_framework.test import APITestCase

from catalog.models import Category, Product

from .models import InventoryAdjustment, InventoryStock
from .services import InsufficientStockError, adjust_stock


class InventoryApiTests(APITestCase):
    def setUp(self):
        category = Category.objects.create(name="Groceries", slug="groceries", category_type="grocery")
        self.product = Product.objects.create(
            category=category,
            name="Rice",
            sku="RICE-001",
            price=Decimal("400.00"),
        )

    def test_inventory_read_requires_view_permission(self):
        response = self.client.get(reverse("api-v1:admin-inventory-list"))
        self.assertIn(response.status_code, (status.HTTP_401_UNAUTHORIZED, status.HTTP_403_FORBIDDEN))

    def test_inventory_adjustment_requires_manage_permissions(self):
        user = self._staff_user("viewer", "view_inventorystock", "view_inventoryadjustment")
        self.client.force_authenticate(user)

        response = self.client.post(
            reverse("api-v1:admin-inventory-adjust"),
            {"product": self.product.pk, "quantity_delta": 10, "reason": "Initial count"},
            format="json",
        )

        self.assertEqual(response.status_code, status.HTTP_403_FORBIDDEN)

    def test_authorized_staff_adjustment_updates_balance_and_audit(self):
        user = self._staff_user(
            "inventory-manager",
            "view_inventorystock",
            "view_inventoryadjustment",
            "change_inventorystock",
            "add_inventoryadjustment",
        )
        self.client.force_authenticate(user)

        response = self.client.post(
            reverse("api-v1:admin-inventory-adjust"),
            {"product": self.product.pk, "quantity_delta": 10, "reason": "Initial count"},
            format="json",
        )

        self.assertEqual(response.status_code, status.HTTP_201_CREATED)
        self.assertEqual(response.data["quantity_before"], 0)
        self.assertEqual(response.data["quantity_after"], 10)
        self.assertEqual(response.data["actor_username"], "inventory-manager")
        stock = InventoryStock.objects.get(product=self.product)
        self.assertEqual(stock.quantity, 10)
        self.assertEqual(InventoryAdjustment.objects.count(), 1)

    def test_adjustments_record_each_before_after_balance(self):
        user = self._staff_user(
            "inventory-auditor",
            "change_inventorystock",
            "add_inventoryadjustment",
        )

        adjust_stock(product_id=self.product.pk, quantity_delta=10, reason="Counted stock", actor=user)
        result = adjust_stock(product_id=self.product.pk, quantity_delta=-3, reason="Damaged units", actor=user)

        self.assertEqual(result.adjustment.quantity_before, 10)
        self.assertEqual(result.adjustment.quantity_after, 7)
        self.assertEqual(result.stock.quantity, 7)
        self.assertEqual(InventoryAdjustment.objects.count(), 2)

    def test_adjustment_cannot_make_stock_negative(self):
        user = self._staff_user("inventory-manager", "change_inventorystock", "add_inventoryadjustment")
        adjust_stock(product_id=self.product.pk, quantity_delta=2, reason="Counted stock", actor=user)

        with self.assertRaises(InsufficientStockError):
            adjust_stock(product_id=self.product.pk, quantity_delta=-3, reason="Invalid deduction", actor=user)

        self.assertEqual(InventoryStock.objects.get(product=self.product).quantity, 2)
        self.assertEqual(InventoryAdjustment.objects.count(), 1)

    def test_zero_adjustment_is_rejected(self):
        user = self._staff_user("inventory-manager", "change_inventorystock", "add_inventoryadjustment")
        self.client.force_authenticate(user)

        response = self.client.post(
            reverse("api-v1:admin-inventory-adjust"),
            {"product": self.product.pk, "quantity_delta": 0, "reason": "No change"},
            format="json",
        )

        self.assertEqual(response.status_code, status.HTTP_400_BAD_REQUEST)
        self.assertEqual(InventoryAdjustment.objects.count(), 0)

    def test_adjustment_audit_records_are_immutable(self):
        user = self._staff_user("inventory-manager", "change_inventorystock", "add_inventoryadjustment")
        result = adjust_stock(product_id=self.product.pk, quantity_delta=1, reason="Counted stock", actor=user)

        result.adjustment.reason = "Changed history"
        with self.assertRaises(ValidationError):
            result.adjustment.save()
        with self.assertRaises(ValidationError):
            result.adjustment.delete()

    def test_negative_stock_database_constraint(self):
        with self.assertRaises(IntegrityError):
            InventoryStock.objects.create(product=self.product, quantity=-1)

    def _staff_user(self, username, *permission_codenames):
        user = get_user_model().objects.create_user(username=username, password="synthetic-password")
        user.is_staff = True
        user.save(update_fields=["is_staff"])
        permissions = Permission.objects.filter(codename__in=permission_codenames)
        user.user_permissions.add(*permissions)
        return user
