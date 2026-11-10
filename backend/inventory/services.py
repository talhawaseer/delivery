from dataclasses import dataclass

from django.db import transaction

from catalog.models import Product

from .models import InventoryAdjustment, InventoryStock


class InventoryAdjustmentError(Exception):
    """Base error for rejected manual inventory adjustments."""


class InsufficientStockError(InventoryAdjustmentError):
    """Raised when an adjustment would make the balance negative."""


@dataclass(frozen=True)
class AdjustmentResult:
    stock: InventoryStock
    adjustment: InventoryAdjustment


@transaction.atomic
def adjust_stock(*, product_id, quantity_delta, reason, actor):
    """Apply one manual adjustment while serializing changes per product.

    This service deliberately has no order or checkout integration. Inventory
    lifecycle decisions remain owner-controlled until explicitly specified.
    """

    if quantity_delta == 0:
        raise InventoryAdjustmentError("Adjustment quantity must not be zero.")

    product = Product.objects.select_for_update().get(pk=product_id)
    stock, _ = InventoryStock.objects.get_or_create(product=product, defaults={"quantity": 0})
    stock = InventoryStock.objects.select_for_update().get(pk=stock.pk)

    quantity_before = stock.quantity
    quantity_after = quantity_before + quantity_delta
    if quantity_after < 0:
        raise InsufficientStockError("Adjustment would make stock negative.")

    stock.quantity = quantity_after
    stock.save(update_fields=("quantity", "updated_at"))
    adjustment = InventoryAdjustment.objects.create(
        product=product,
        quantity_delta=quantity_delta,
        quantity_before=quantity_before,
        quantity_after=quantity_after,
        reason=reason,
        actor=actor,
    )
    return AdjustmentResult(stock=stock, adjustment=adjustment)
