from decimal import Decimal

from django.contrib.auth import get_user_model
from django.contrib.auth.models import Permission
from django.urls import reverse
from rest_framework import status
from rest_framework.test import APITestCase

from catalog.models import Category, Product
from deliveries.models import RiderAssignment, RiderAssignmentHistory

from .models import Order
from .services import create_order_record


class AdminOrderApiTests(APITestCase):
    def setUp(self):
        self.customer = get_user_model().objects.create_user(username="customer", password="synthetic-password")
        self.staff = self._staff("operator", "view_order", "change_order", "assign_rider")
        category = Category.objects.create(name="Groceries", slug="groceries", category_type="grocery")
        product = Product.objects.create(category=category, name="Rice", sku="RICE-007", price=Decimal("400.00"))
        self.orders = []
        for index, status_value in enumerate(("placed", "confirmed", "preparing"), start=1):
            order = create_order_record(
                customer=self.customer,
                contact_snapshot={"name": "Customer", "phone": "03000000000"},
                address_snapshot={"line_1": f"Address {index}"},
                payment_method="cod" if index < 3 else "bank_transfer",
                subtotal=Decimal("400.00"), discount_amount=Decimal("0.00"), delivery_fee=Decimal("0.00"),
                grand_total=Decimal("400.00"),
                items=[{"product": product, "product_name_snapshot": "Rice", "sku_snapshot": "RICE-007",
                        "category_snapshot": "Groceries", "unit_price": Decimal("400.00"), "quantity": 1,
                        "line_total": Decimal("400.00")}],
            ).order
            if status_value != "placed":
                Order.objects.filter(pk=order.pk).update(status=status_value)
            self.orders.append(order)

    def test_unauthorized_users_cannot_access_admin_orders(self):
        response = self.client.get(reverse("api-v1:admin-order-list"))
        self.assertIn(response.status_code, (status.HTTP_401_UNAUTHORIZED, status.HTTP_403_FORBIDDEN))

        self.client.force_authenticate(self.customer)
        response = self.client.get(reverse("api-v1:admin-order-list"))
        self.assertEqual(response.status_code, status.HTTP_403_FORBIDDEN)

    def test_staff_can_list_filter_search_and_view_details(self):
        self.client.force_authenticate(self.staff)
        response = self.client.get(reverse("api-v1:admin-order-list"), {"status": "confirmed", "payment_method": "cod"})
        self.assertEqual(response.status_code, status.HTTP_200_OK)
        self.assertEqual(response.data["count"], 1)
        self.assertEqual(response.data["results"][0]["status"], "confirmed")

        search = self.client.get(reverse("api-v1:admin-order-list"), {"search": self.orders[0].public_reference[-8:]})
        self.assertEqual(search.data["count"], 1)

        detail = self.client.get(reverse("api-v1:admin-order-detail", args=[self.orders[0].public_reference]))
        self.assertEqual(detail.status_code, status.HTTP_200_OK)
        self.assertEqual(detail.data["items"][0]["product_name_snapshot"], "Rice")
        self.assertEqual(detail.data["delivery_address_snapshot"]["line_1"], "Address 1")

    def test_staff_can_filter_orders_by_creation_date(self):
        self.client.force_authenticate(self.staff)
        response = self.client.get(
            reverse("api-v1:admin-order-list"),
            {"created_after": "2020-01-01", "created_before": "2020-01-01"},
        )
        self.assertEqual(response.status_code, status.HTTP_200_OK)
        self.assertEqual(response.data["count"], 0)

    def test_invalid_date_filter_returns_validation_error(self):
        self.client.force_authenticate(self.staff)
        response = self.client.get(reverse("api-v1:admin-order-list"), {"created_after": "not-a-date"})
        self.assertEqual(response.status_code, status.HTTP_400_BAD_REQUEST)

    def test_valid_transition_records_staff_history(self):
        self.client.force_authenticate(self.staff)
        response = self.client.post(
            reverse("api-v1:admin-order-transition", args=[self.orders[0].public_reference]),
            {"new_status": "confirmed", "reason": "Stock reviewed"}, format="json",
        )
        self.assertEqual(response.status_code, status.HTTP_200_OK)
        self.assertEqual(response.data["status"], "confirmed")
        self.assertEqual(response.data["status_history"][-1]["actor_username"], "operator")

    def test_staff_can_reject_placed_order_with_attributed_history(self):
        self.client.force_authenticate(self.staff)
        response = self.client.post(
            reverse("api-v1:admin-order-transition", args=[self.orders[0].public_reference]),
            {"new_status": "rejected", "reason": "Synthetic test rejection"}, format="json",
        )
        self.assertEqual(response.status_code, status.HTTP_200_OK)
        self.assertEqual(response.data["status"], "rejected")
        rejection = response.data["status_history"][-1]
        self.assertEqual(rejection["previous_status"], "placed")
        self.assertEqual(rejection["actor_username"], "operator")
        self.assertEqual(rejection["reason"], "Synthetic test rejection")

    def test_invalid_transition_is_rejected(self):
        self.client.force_authenticate(self.staff)
        response = self.client.post(
            reverse("api-v1:admin-order-transition", args=[self.orders[0].public_reference]),
            {"new_status": "delivered"}, format="json",
        )
        self.assertEqual(response.status_code, status.HTTP_400_BAD_REQUEST)
        self.orders[0].refresh_from_db()
        self.assertEqual(self.orders[0].status, "placed")

    def test_authorized_staff_can_assign_and_update_rider(self):
        self.client.force_authenticate(self.staff)
        url = reverse("api-v1:admin-order-assign-rider", args=[self.orders[0].public_reference])
        first = self.client.post(url, {"rider_name": "Ali Rider", "rider_phone": "+92 300 0000000"}, format="json")
        self.assertEqual(first.status_code, status.HTTP_200_OK)
        self.assertEqual(RiderAssignment.objects.count(), 1)
        self.assertEqual(RiderAssignmentHistory.objects.count(), 1)

        second = self.client.post(url, {"rider_name": "Sara Rider", "rider_phone": "03001234567"}, format="json")
        self.assertEqual(second.status_code, status.HTTP_200_OK)
        self.assertEqual(RiderAssignmentHistory.objects.count(), 2)
        self.assertEqual(second.data["rider_name"], "Sara Rider")

    def test_rider_assignment_requires_permission(self):
        viewer = self._staff("viewer", "view_order")
        self.client.force_authenticate(viewer)
        response = self.client.post(
            reverse("api-v1:admin-order-assign-rider", args=[self.orders[0].public_reference]),
            {"rider_name": "Unauthorized", "rider_phone": "03001234567"}, format="json",
        )
        self.assertEqual(response.status_code, status.HTTP_403_FORBIDDEN)

    def test_invalid_rider_phone_is_rejected_without_assignment_or_audit(self):
        self.client.force_authenticate(self.staff)
        response = self.client.post(
            reverse("api-v1:admin-order-assign-rider", args=[self.orders[0].public_reference]),
            {"rider_name": "Synthetic Rider", "rider_phone": "call-me"}, format="json",
        )
        self.assertEqual(response.status_code, status.HTTP_400_BAD_REQUEST)
        self.assertFalse(RiderAssignment.objects.filter(order=self.orders[0]).exists())
        self.assertFalse(RiderAssignmentHistory.objects.filter(order=self.orders[0]).exists())

    def test_customer_cannot_transition_or_assign_rider(self):
        self.client.force_authenticate(self.customer)
        reference = self.orders[0].public_reference
        transition = self.client.post(
            reverse("api-v1:admin-order-transition", args=[reference]), {"new_status": "confirmed"}, format="json",
        )
        rider = self.client.post(
            reverse("api-v1:admin-order-assign-rider", args=[reference]),
            {"rider_name": "Synthetic Rider", "rider_phone": "03001234567"}, format="json",
        )
        self.assertEqual(transition.status_code, status.HTTP_403_FORBIDDEN)
        self.assertEqual(rider.status_code, status.HTTP_403_FORBIDDEN)
        self.orders[0].refresh_from_db()
        self.assertEqual(self.orders[0].status, "placed")
        self.assertFalse(RiderAssignment.objects.filter(order=self.orders[0]).exists())

    def _staff(self, username, *permissions):
        user = get_user_model().objects.create_user(username=username, password="synthetic-password", is_staff=True)
        user.user_permissions.add(*Permission.objects.filter(codename__in=permissions))
        return user
