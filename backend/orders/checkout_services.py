from decimal import Decimal, ROUND_HALF_UP

from django.db import transaction

from catalog.models import Product
from common.models import PlatformSettings
from deliveries.models import DeliveryFeeRule, DeliverySlot, DeliveryZone
from inventory.models import InventoryStock

from .services import create_order_record


class CheckoutError(Exception):
    pass


def calculate_checkout(*, items, zone_id, slot_id, payment_method):
    settings = PlatformSettings.objects.first() or PlatformSettings.objects.create(pk=1)
    zone = DeliveryZone.objects.filter(pk=zone_id, is_active=True).prefetch_related("fee_rules").first()
    if not zone:
        raise CheckoutError("The selected delivery zone is not configured.")
    slot = DeliverySlot.objects.filter(pk=slot_id, is_active=True).first()
    if not slot:
        raise CheckoutError("The selected delivery slot is not available.")

    products = {product.pk: product for product in Product.objects.filter(pk__in=[item["product_id"] for item in items], is_active=True, category__is_active=True).select_related("category")}
    if len(products) != len(items):
        raise CheckoutError("One or more products are no longer available.")
    stock = {stock.product_id: stock.quantity for stock in InventoryStock.objects.filter(product_id__in=products)}
    lines = []
    category_types = set()
    subtotal = Decimal("0.00")
    for requested in items:
        product = products[requested["product_id"]]
        if stock.get(product.pk, 0) < requested["quantity"]:
            raise CheckoutError(f"Insufficient stock for {product.name}.")
        line_total = (product.price * requested["quantity"]).quantize(Decimal("0.01"))
        subtotal += line_total
        category_types.add(product.category.category_type)
        lines.append({"product": product, "product_name_snapshot": product.name, "sku_snapshot": product.sku, "category_snapshot": product.category.name, "unit_price": product.price, "quantity": requested["quantity"], "line_total": line_total})
    fee_rules = {rule.category_type: rule.fee for rule in zone.fee_rules.all()}
    if not category_types.issubset(fee_rules):
        raise CheckoutError("Delivery fees are not configured for every category in this order.")
    delivery_fee = sum((fee_rules[category] for category in category_types), Decimal("0.00"))
    if settings.minimum_order_amount is not None and subtotal < settings.minimum_order_amount:
        raise CheckoutError(f"The minimum order amount is PKR {settings.minimum_order_amount}.")
    tax_amount = Decimal("0.00")
    if settings.tax_enabled:
        if settings.tax_rate_percent is None:
            raise CheckoutError("Tax is enabled but its rate is not configured.")
        tax_amount = (subtotal * settings.tax_rate_percent / Decimal("100")).quantize(Decimal("0.01"), rounding=ROUND_HALF_UP)
    return lines, subtotal, delivery_fee, tax_amount, subtotal + delivery_fee + tax_amount, zone, slot


@transaction.atomic
def create_checkout_order(*, customer, data):
    key = data.get("idempotency_key")
    if key:
        from .models import Order
        existing = Order.objects.filter(idempotency_key=key).first()
        if existing:
            return existing, False
    lines, subtotal, delivery_fee, tax_amount, grand_total, zone, slot = calculate_checkout(items=data["items"], zone_id=data["zone_id"], slot_id=data["slot_id"], payment_method=data["payment_method"])
    contact = {"full_name": data["full_name"], "phone": data["phone"], "email": data.get("email", "")}
    address = {"address": data["address"], "area": data["area"], "zone": zone.name, "slot": f"{slot.delivery_date} {slot.starts_at}-{slot.ends_at}"}
    result = create_order_record(customer=customer, contact_snapshot=contact, address_snapshot=address, payment_method=data["payment_method"], subtotal=subtotal, discount_amount=Decimal("0.00"), delivery_fee=delivery_fee, tax_amount=tax_amount, grand_total=grand_total, items=lines, idempotency_key=key)
    return result.order, result.created
