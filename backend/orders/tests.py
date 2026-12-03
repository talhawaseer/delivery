from decimal import Decimal

from django.contrib.auth import get_user_model
from django.contrib.auth.models import Permission
from django.core.exceptions import ValidationError
from django.db import IntegrityError
from django.db.models.deletion import ProtectedError
from django.urls import reverse
from django.test import TestCase
from rest_framework import status
from rest_framework.test import APITestCase

from catalog.models import Category, Product

from .models import Order, OrderItem, OrderStatusHistory
from .services import InvalidOrderStatusTransition, create_order_record, transition_order


class OrderFoundationTests(TestCase):
    def setUp(self):
        self.user = get_user_model().objects.create_user(username="customer", password="synthetic-password")
        self.category = Category.objects.create(name="Groceries", slug="groceries", category_type="grocery")
        self.product = Product.objects.create(
            category=self.category, name="Rice", sku="RICE-001", price=Decimal("400.00")
        )

    def _create(self, **overrides):
        values = {
            "customer": self.user,
            "contact_snapshot": {"name": "Customer", "phone": "03000000000"},
            "address_snapshot": {"line_1": "Synthetic address", "city": "Test City"},
            "payment_method": "cod",
            "subtotal": Decimal("400.00"),
            "discount_amount": Decimal("0.00"),
            "delivery_fee": Decimal("0.00"),
            "grand_total": Decimal("400.00"),
            "items": [{
                "product": self.product,
                "product_name_snapshot": "Rice",
                "sku_snapshot": "RICE-001",
                "category_snapshot": "Groceries",
                "unit_price": Decimal("400.00"),
                "quantity": 1,
                "line_total": Decimal("400.00"),
            }],
        }
        values.update(overrides)
        return create_order_record(**values)

    def test_public_references_are_unique_and_not_database_ids(self):
        first = self._create().order
        second = self._create().order

        self.assertNotEqual(first.public_reference, second.public_reference)
        self.assertNotIn(str(first.id), first.public_reference)
        self.assertTrue(first.public_reference.startswith("HD-"))

    def test_snapshots_survive_source_changes(self):
        result = self._create()
        self.product.name = "Renamed Rice"
        self.product.save()
        self.user.first_name = "Changed"
        self.user.save()

        item = result.order.items.get()
        self.assertEqual(item.product_name_snapshot, "Rice")
        self.assertEqual(result.order.customer_contact_snapshot["name"], "Customer")

    def test_negative_money_is_rejected(self):
        order = Order(customer=self.user, subtotal=Decimal("-1.00"), grand_total=Decimal("0.00"))
        with self.assertRaises(ValidationError):
            order.full_clean()

    def test_database_rejects_negative_money(self):
        with self.assertRaises(IntegrityError):
            Order.objects.create(customer=self.user, subtotal=Decimal("-1.00"), grand_total=Decimal("0.00"))

    def test_invalid_item_rolls_back_entire_order(self):
        with self.assertRaises(ValidationError):
            self._create(items=[{"product": self.product, "product_name_snapshot": "Rice", "sku_snapshot": "RICE-001",
                                 "category_snapshot": "Groceries", "unit_price": Decimal("400.00"),
                                 "quantity": 0, "line_total": Decimal("0.00")}])
        self.assertEqual(Order.objects.count(), 0)
        self.assertEqual(OrderItem.objects.count(), 0)

    def test_idempotency_key_returns_existing_order(self):
        first = self._create(idempotency_key="checkout-request-1")
        second = self._create(idempotency_key="checkout-request-1")

        self.assertTrue(first.created)
        self.assertFalse(second.created)
        self.assertEqual(first.order.pk, second.order.pk)
        self.assertEqual(Order.objects.count(), 1)

    def test_status_transition_creates_attributed_history(self):
        staff = self._staff_user("operator", "change_order")
        order = self._create().order
        transition_order(order_id=order.pk, new_status="confirmed", actor=staff, reason="Reviewed")

        history = OrderStatusHistory.objects.get(order=order, new_status="confirmed")
        self.assertEqual(history.previous_status, "placed")
        self.assertEqual(history.new_status, "confirmed")
        self.assertEqual(history.actor, staff)

    def test_undocumented_status_transition_is_rejected(self):
        staff = self._staff_user("operator", "change_order")
        order = self._create().order
        with self.assertRaises(InvalidOrderStatusTransition):
            transition_order(order_id=order.pk, new_status="delivered", actor=staff)

    def test_product_and_customer_deletion_are_protected(self):
        order = self._create().order
        with self.assertRaises(ProtectedError):
            self.user.delete()
        with self.assertRaises(ProtectedError):
            self.product.delete()
        self.assertTrue(Order.objects.filter(pk=order.pk).exists())

    def _staff_user(self, username, *permissions):
        user = get_user_model().objects.create_user(username=username, password="synthetic-password", is_staff=True)
        user.user_permissions.add(*Permission.objects.filter(codename__in=permissions))
        return user


class OrderApiTests(APITestCase):
    def setUp(self):
        self.owner = get_user_model().objects.create_user(username="owner", password="synthetic-password")
        self.other = get_user_model().objects.create_user(username="other", password="synthetic-password")
        category = Category.objects.create(name="Food", slug="food", category_type="food")
        product = Product.objects.create(category=category, name="Bread", sku="BREAD-001", price=Decimal("100.00"))
        self.order = create_order_record(
            customer=self.owner, contact_snapshot={}, address_snapshot={}, payment_method="cod",
            subtotal=Decimal("100.00"), discount_amount=Decimal("0.00"), delivery_fee=Decimal("0.00"),
            grand_total=Decimal("100.00"), items=[{"product": product, "product_name_snapshot": "Bread",
            "sku_snapshot": "BREAD-001", "category_snapshot": "Food", "unit_price": Decimal("100.00"),
            "quantity": 1, "line_total": Decimal("100.00")}],
        ).order

    def test_customer_can_read_own_order(self):
        self.client.force_authenticate(self.owner)
        response = self.client.get(reverse("api-v1:order-detail", args=[self.order.public_reference]))
        self.assertEqual(response.status_code, status.HTTP_200_OK)
        self.assertEqual(response.data["public_reference"], self.order.public_reference)

    def test_customer_cannot_read_another_customers_order(self):
        self.client.force_authenticate(self.other)
        response = self.client.get(reverse("api-v1:order-detail", args=[self.order.public_reference]))
        self.assertEqual(response.status_code, status.HTTP_404_NOT_FOUND)

    def test_staff_requires_view_permission(self):
        staff = get_user_model().objects.create_user(username="staff", password="synthetic-password", is_staff=True)
        self.client.force_authenticate(staff)
        response = self.client.get(reverse("api-v1:order-list"))
        self.assertEqual(response.status_code, status.HTTP_403_FORBIDDEN)

    def test_staff_with_view_permission_can_read_orders(self):
        staff = get_user_model().objects.create_user(username="staff", password="synthetic-password", is_staff=True)
        staff.user_permissions.add(Permission.objects.get(codename="view_order"))
        self.client.force_authenticate(staff)
        response = self.client.get(reverse("api-v1:order-list"))
        self.assertEqual(response.status_code, status.HTTP_200_OK)
        self.assertEqual(response.data["count"], 1)

    def test_order_creation_endpoint_is_not_exposed(self):
        self.client.force_authenticate(self.owner)
        response = self.client.post(reverse("api-v1:order-list"), {}, format="json")
        self.assertEqual(response.status_code, status.HTTP_405_METHOD_NOT_ALLOWED)
