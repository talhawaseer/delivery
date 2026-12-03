from decimal import Decimal

from django.contrib.auth import get_user_model
from django.contrib.auth.models import Permission
from django.urls import reverse
from rest_framework import status
from rest_framework.test import APITestCase

from .models import Category, Product


class CatalogueApiTests(APITestCase):
    def setUp(self):
        self.active_category = Category.objects.create(
            name="Fresh Groceries",
            slug="fresh-groceries",
            category_type=Category.CategoryType.GROCERY,
        )
        self.inactive_category = Category.objects.create(
            name="Archived Food",
            slug="archived-food",
            category_type=Category.CategoryType.FOOD,
            is_active=False,
        )
        self.active_product = Product.objects.create(
            category=self.active_category,
            name="Apples",
            sku="APL-001",
            description="Fresh apples",
            price=Decimal("250.00"),
        )
        Product.objects.create(
            category=self.active_category,
            name="Hidden Product",
            sku="HID-001",
            price=Decimal("100.00"),
            is_active=False,
        )
        Product.objects.create(
            category=self.inactive_category,
            name="Archived Product",
            sku="ARC-001",
            price=Decimal("100.00"),
            is_active=False,
        )
        Product.objects.create(
            category=self.active_category,
            name="Bananas",
            sku="BAN-001",
            description="Ripe fruit",
            price=Decimal("180.00"),
        )

    def test_public_categories_include_only_active_categories(self):
        response = self.client.get(reverse("api-v1:category-list"))

        self.assertEqual(response.status_code, status.HTTP_200_OK)
        self.assertEqual(response.data["count"], 1)
        self.assertEqual(response.data["results"][0]["slug"], "fresh-groceries")

    def test_public_products_include_only_active_products_in_active_categories(self):
        response = self.client.get(reverse("api-v1:product-list"))

        self.assertEqual(response.status_code, status.HTTP_200_OK)
        self.assertEqual(response.data["count"], 2)
        product = response.data["results"][0]
        self.assertEqual(product["id"], self.active_product.id)
        self.assertEqual(product["price"], "250.00")
        self.assertNotIn("sku", product)
        self.assertNotIn("is_active", product)

    def test_public_product_detail_hides_product_from_inactive_category(self):
        archived = Product.objects.get(sku="ARC-001")

        response = self.client.get(reverse("api-v1:product-detail", args=[archived.pk]))

        self.assertEqual(response.status_code, status.HTTP_404_NOT_FOUND)

    def test_public_products_support_search_and_category_filters(self):
        response = self.client.get(reverse("api-v1:product-list"), {"search": "apl", "category": "FRESH-GROCERIES"})

        self.assertEqual(response.status_code, status.HTTP_200_OK)
        self.assertEqual(response.data["count"], 1)
        self.assertEqual(response.data["results"][0]["name"], "Apples")

    def test_public_product_search_matches_description_and_rejects_long_queries(self):
        response = self.client.get(reverse("api-v1:product-list"), {"search": "ripe fruit"})
        self.assertEqual(response.status_code, status.HTTP_200_OK)
        self.assertEqual(response.data["results"][0]["name"], "Bananas")

        response = self.client.get(reverse("api-v1:product-list"), {"search": "x" * 101})
        self.assertEqual(response.status_code, status.HTTP_400_BAD_REQUEST)

    def test_admin_write_requires_catalogue_permission(self):
        payload = {
            "name": "New Category",
            "slug": "new-category",
            "category_type": "food",
        }

        response = self.client.post(reverse("api-v1:admin-category-list"), payload, format="json")

        self.assertIn(response.status_code, (status.HTTP_401_UNAUTHORIZED, status.HTTP_403_FORBIDDEN))

    def test_staff_can_create_category_with_permission(self):
        user = self._staff_user("catalog-manager", "add_category")
        self.client.force_authenticate(user)

        response = self.client.post(
            reverse("api-v1:admin-category-list"),
            {"name": "Bakery", "slug": "bakery", "category_type": "food"},
            format="json",
        )

        self.assertEqual(response.status_code, status.HTTP_201_CREATED)
        self.assertEqual(response.data["category_type"], "food")

    def test_negative_price_is_rejected(self):
        user = self._staff_user("catalog-pricer", "add_product")
        self.client.force_authenticate(user)

        response = self.client.post(
            reverse("api-v1:admin-product-list"),
            {
                "category": self.active_category.pk,
                "name": "Invalid Price",
                "sku": "BAD-001",
                "price": "-1.00",
            },
            format="json",
        )

        self.assertEqual(response.status_code, status.HTTP_400_BAD_REQUEST)
        self.assertIn("price", response.data["error"]["detail"])

    def test_active_product_cannot_use_inactive_category(self):
        user = self._staff_user("catalog-editor", "add_product")
        self.client.force_authenticate(user)

        response = self.client.post(
            reverse("api-v1:admin-product-list"),
            {
                "category": self.inactive_category.pk,
                "name": "Invalid Category Product",
                "sku": "BAD-002",
                "price": "10.00",
                "is_active": True,
            },
            format="json",
        )

        self.assertEqual(response.status_code, status.HTTP_400_BAD_REQUEST)
        self.assertIn("category", response.data["error"]["detail"])

    def test_invalid_category_type_is_rejected(self):
        user = self._staff_user("category-editor", "add_category")
        self.client.force_authenticate(user)

        response = self.client.post(
            reverse("api-v1:admin-category-list"),
            {"name": "Medicine", "slug": "medicine", "category_type": "medicine"},
            format="json",
        )

        self.assertEqual(response.status_code, status.HTTP_400_BAD_REQUEST)

    def _staff_user(self, username, permission_codename):
        user = get_user_model().objects.create_user(username=username, password="synthetic-password")
        user.is_staff = True
        user.save(update_fields=["is_staff"])
        permission = Permission.objects.get(codename=permission_codename)
        user.user_permissions.add(permission)
        return user
