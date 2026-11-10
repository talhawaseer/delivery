from decimal import Decimal

from django.contrib.auth import get_user_model
from django.urls import reverse
from rest_framework import status
from rest_framework.test import APITestCase

from catalog.models import Category, Product
from inventory.models import InventoryStock

from .models import Cart, CartItem


class CartApiTests(APITestCase):
    def setUp(self):
        category = Category.objects.create(name="Groceries", slug="groceries", category_type="grocery")
        self.product = Product.objects.create(
            category=category,
            name="Rice",
            sku="RICE-005",
            price=Decimal("400.00"),
        )
        self.inactive_product = Product.objects.create(
            category=category,
            name="Inactive Rice",
            sku="RICE-006",
            price=Decimal("500.00"),
            is_active=False,
        )
        InventoryStock.objects.create(product=self.product, quantity=5)
        InventoryStock.objects.create(product=self.inactive_product, quantity=5)
        self.customer = get_user_model().objects.create_user(username="customer", password="synthetic-password")
        self.other_customer = get_user_model().objects.create_user(username="other", password="synthetic-password")
        self.client.force_authenticate(self.customer)

    def test_authenticated_customer_gets_only_own_cart(self):
        Cart.objects.create(customer=self.other_customer)

        response = self.client.get(reverse("api-v1:cart-detail"))

        self.assertEqual(response.status_code, status.HTTP_200_OK)
        self.assertEqual(response.data["items"], [])
        self.assertNotEqual(response.data["id"], Cart.objects.get(customer=self.other_customer).id)

    def test_unauthenticated_cart_access_is_rejected(self):
        self.client.force_authenticate(None)

        response = self.client.get(reverse("api-v1:cart-detail"))

        self.assertIn(response.status_code, (status.HTTP_401_UNAUTHORIZED, status.HTTP_403_FORBIDDEN))

    def test_guest_validation_checks_current_product_and_stock_without_creating_cart(self):
        response = self.client.post(
            reverse("api-v1:cart-item-validation"),
            {"product_id": self.product.pk, "quantity": 5},
            format="json",
        )

        self.assertEqual(response.status_code, status.HTTP_200_OK)
        self.assertTrue(response.data["valid"])
        self.assertFalse(Cart.objects.filter(customer=self.customer).exists())

        unavailable = self.client.post(
            reverse("api-v1:cart-item-validation"),
            {"product_id": self.product.pk, "quantity": 6},
            format="json",
        )
        self.assertEqual(unavailable.status_code, status.HTTP_400_BAD_REQUEST)

    def test_add_update_retrieve_remove_and_clear_cart(self):
        add_response = self.client.post(
            reverse("api-v1:cart-item-create"),
            {"product_id": self.product.pk, "quantity": 2},
            format="json",
        )
        self.assertEqual(add_response.status_code, status.HTTP_201_CREATED)
        self.assertEqual(add_response.data["subtotal"], Decimal("800.00"))
        item_id = add_response.data["items"][0]["id"]

        update_response = self.client.patch(
            reverse("api-v1:cart-item-detail", args=[item_id]),
            {"quantity": 3},
            format="json",
        )
        self.assertEqual(update_response.status_code, status.HTTP_200_OK)
        self.assertEqual(update_response.data["items"][0]["quantity"], 3)

        delete_response = self.client.delete(reverse("api-v1:cart-item-detail", args=[item_id]))
        self.assertEqual(delete_response.status_code, status.HTTP_204_NO_CONTENT)

        self.client.post(
            reverse("api-v1:cart-item-create"),
            {"product_id": self.product.pk, "quantity": 1},
            format="json",
        )
        clear_response = self.client.delete(reverse("api-v1:cart-detail"))
        self.assertEqual(clear_response.status_code, status.HTTP_204_NO_CONTENT)
        self.assertEqual(CartItem.objects.filter(cart__customer=self.customer).count(), 0)
    def test_invalid_quantities_and_product_ids_are_rejected(self):
        for quantity in (0, -1):
            response = self.client.post(
                reverse("api-v1:cart-item-create"),
                {"product_id": self.product.pk, "quantity": quantity},
                format="json",
            )
            self.assertEqual(response.status_code, status.HTTP_400_BAD_REQUEST)
        invalid_product = self.client.post(
            reverse("api-v1:cart-item-create"),
            {"product_id": 999999, "quantity": 1},
            format="json",
        )
        self.assertEqual(invalid_product.status_code, status.HTTP_400_BAD_REQUEST)

    def test_inactive_and_insufficient_products_are_rejected(self):
        inactive = self.client.post(
            reverse("api-v1:cart-item-create"),
            {"product_id": self.inactive_product.pk, "quantity": 1},
            format="json",
        )
        self.assertEqual(inactive.status_code, status.HTTP_400_BAD_REQUEST)

        insufficient = self.client.post(
            reverse("api-v1:cart-item-create"),
            {"product_id": self.product.pk, "quantity": 6},
            format="json",
        )
        self.assertEqual(insufficient.status_code, status.HTTP_400_BAD_REQUEST)
        self.assertEqual(InventoryStock.objects.get(product=self.product).quantity, 5)

    def test_cart_uses_current_price_and_reports_price_change(self):
        self.client.post(
            reverse("api-v1:cart-item-create"),
            {"product_id": self.product.pk, "quantity": 2},
            format="json",
        )
        self.product.price = Decimal("450.00")
        self.product.save()

        response = self.client.get(reverse("api-v1:cart-detail"))

        item = response.data["items"][0]
        self.assertEqual(item["unit_price"], "450.00")
        self.assertEqual(item["line_subtotal"], "900.00")
        self.assertTrue(item["price_changed"])
        self.assertEqual(response.data["subtotal"], Decimal("900.00"))

    def test_customer_cannot_access_another_customers_item(self):
        self.client.post(
            reverse("api-v1:cart-item-create"),
            {"product_id": self.product.pk, "quantity": 1},
            format="json",
        )
        item = CartItem.objects.get(cart__customer=self.customer)
        self.client.force_authenticate(self.other_customer)

        response = self.client.delete(reverse("api-v1:cart-item-detail", args=[item.pk]))

        self.assertEqual(response.status_code, status.HTTP_404_NOT_FOUND)
        self.assertTrue(CartItem.objects.filter(pk=item.pk).exists())

    def test_guest_merge_combines_quantities_without_changing_stock(self):
        self.client.post(
            reverse("api-v1:cart-item-create"),
            {"product_id": self.product.pk, "quantity": 2},
            format="json",
        )
        response = self.client.post(
            reverse("api-v1:cart-merge"),
            {"items": [{"product_id": self.product.pk, "quantity": 2}]},
            format="json",
        )

        self.assertEqual(response.status_code, status.HTTP_200_OK)
        self.assertEqual(response.data["items"][0]["quantity"], 4)
        self.assertEqual(InventoryStock.objects.get(product=self.product).quantity, 5)

    def test_guest_merge_conflict_is_atomic_and_explicit(self):
        response = self.client.post(
            reverse("api-v1:cart-merge"),
            {
                "items": [
                    {"product_id": self.product.pk, "quantity": 6},
                    {"product_id": self.inactive_product.pk, "quantity": 1},
                ]
            },
            format="json",
        )

        self.assertEqual(response.status_code, status.HTTP_409_CONFLICT)
        self.assertEqual(response.data["error"]["code"], "cart_merge_conflict")
        self.assertEqual(CartItem.objects.filter(cart__customer=self.customer).count(), 0)

