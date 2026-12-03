import json

from django.contrib.auth import get_user_model
from django.contrib.auth.models import Permission
from django.core.management.base import BaseCommand
from django.contrib.sessions.backends.db import SessionStore
from django.db import connection

from catalog.models import Category, Product
from inventory.models import InventoryStock
from orders.models import Order
from orders.services import create_order_record
from deliveries.models import DeliveryFeeRule, DeliverySlot, DeliveryZone


class Command(BaseCommand):
    help = "Create deterministic synthetic fixtures in an explicitly configured E2E database."

    def handle(self, *args, **options):
        if connection.settings_dict["NAME"] != "homedelivery_e2e":
            raise RuntimeError("Refusing to seed data outside the dedicated homedelivery_e2e database.")
        User = get_user_model()
        customer, _ = User.objects.get_or_create(username="e2e-customer", defaults={"email": "customer@example.invalid"})
        customer.set_password("Synthetic-E2E-Customer-Only-2026")
        customer.is_staff = False
        customer.save()
        staff, _ = User.objects.get_or_create(username="e2e-staff", defaults={"email": "staff@example.invalid"})
        staff.set_password("Synthetic-E2E-Staff-Only-2026")
        staff.is_staff = True
        staff.is_superuser = False
        staff.save()
        staff.user_permissions.add(*Permission.objects.filter(codename__in=("view_order", "change_order", "assign_rider")))

        category, _ = Category.objects.get_or_create(
            slug="e2e-groceries", defaults={"name": "E2E Groceries", "category_type": "grocery", "is_active": True}
        )
        product, _ = Product.objects.get_or_create(
            sku="E2E-RICE-001",
            defaults={"category": category, "name": "E2E Rice", "description": "Synthetic test product", "price": "123.45", "is_active": True},
        )
        InventoryStock.objects.get_or_create(product=product, defaults={"quantity": 10})
        zone, _ = DeliveryZone.objects.get_or_create(code="e2e-zone", defaults={"name": "E2E Zone", "is_active": True})
        DeliveryFeeRule.objects.get_or_create(zone=zone, category_type="grocery", defaults={"fee": "100.00"})
        DeliverySlot.objects.get_or_create(delivery_date="2030-01-01", starts_at="09:00", ends_at="11:00", defaults={"is_active": True})

        Order.objects.filter(idempotency_key="task009-seed-order").delete()
        order = create_order_record(
                customer=customer,
                contact_snapshot={"name": "E2E Customer", "phone": "03000000000"},
                address_snapshot={"line_1": "Synthetic test address", "city": "Test City"},
                payment_method="cod",
                subtotal="123.45",
                discount_amount="0.00",
                delivery_fee="0.00",
                grand_total="123.45",
                idempotency_key="task009-seed-order",
                items=[{"product": product, "product_name_snapshot": product.name, "sku_snapshot": product.sku,
                        "category_snapshot": category.name, "unit_price": product.price, "quantity": 1, "line_total": product.price}],
        ).order

        session = SessionStore()
        session["_auth_user_id"] = str(customer.pk)
        session["_auth_user_backend"] = "django.contrib.auth.backends.ModelBackend"
        session["_auth_user_hash"] = customer.get_session_auth_hash()
        session.save()
        staff_session = SessionStore()
        staff_session["_auth_user_id"] = str(staff.pk)
        staff_session["_auth_user_backend"] = "django.contrib.auth.backends.ModelBackend"
        staff_session["_auth_user_hash"] = staff.get_session_auth_hash()
        staff_session.save()

        self.stdout.write(json.dumps({
            "product_id": product.pk,
            "order_reference": order.public_reference,
            "customer_session": session.session_key,
            "staff_session": staff_session.session_key,
        }))
