from dataclasses import dataclass

from django.db import transaction

from catalog.models import Product
from inventory.models import InventoryStock

from .models import Cart, CartItem


class CartError(Exception):
    """Base error for cart business validation failures."""


class ProductUnavailableError(CartError):
    """Raised when a product is inactive or its category is inactive."""


class InsufficientCartStockError(CartError):
    """Raised when requested cart quantity exceeds current stock."""


class CartMergeConflictError(CartError):
    def __init__(self, conflicts):
        self.conflicts = conflicts
        super().__init__("The guest cart needs review before it can be merged.")


@dataclass(frozen=True)
class CartMutationResult:
    cart: Cart
    item: CartItem


def _stock_quantity(product_id):
    stock = InventoryStock.objects.filter(product_id=product_id).only("quantity").first()
    return stock.quantity if stock else 0


def _validate_product(product, quantity):
    if not product.is_active or not product.category.is_active:
        raise ProductUnavailableError("Product is no longer available.")
    if quantity < 1:
        raise CartError("Quantity must be at least 1.")
    available = _stock_quantity(product.pk)
    if quantity > available:
        raise InsufficientCartStockError(f"Only {available} units are currently available.")


@transaction.atomic
def validate_cart_item(*, product_id, quantity):
    product = Product.objects.select_for_update().select_related("category").filter(pk=product_id).first()
    if product is None:
        raise ProductUnavailableError("Product does not exist.")
    _validate_product(product, quantity)
    return product


@transaction.atomic
def set_cart_item(*, customer, product_id, quantity):
    product = Product.objects.select_for_update().select_related("category").filter(pk=product_id).first()
    if product is None:
        raise ProductUnavailableError("Product does not exist.")
    _validate_product(product, quantity)
    cart, _ = Cart.objects.get_or_create(customer=customer)
    item, created = CartItem.objects.select_for_update().get_or_create(
        cart=cart,
        product=product,
        defaults={"quantity": quantity, "price_at_addition": product.price},
    )
    if not created:
        item.quantity = quantity
        item.save(update_fields=("quantity", "updated_at"))
    return CartMutationResult(cart=cart, item=item)


@transaction.atomic
def remove_cart_item(*, customer, item_id):
    item = CartItem.objects.filter(cart__customer=customer, pk=item_id).first()
    if item is None:
        return False
    item.delete()
    return True


@transaction.atomic
def clear_cart(*, customer):
    cart, _ = Cart.objects.get_or_create(customer=customer)
    cart.items.all().delete()
    return cart


@transaction.atomic
def merge_guest_items(*, customer, guest_items):
    """Merge guest items atomically, or return all conflicts without changes."""

    requested = {}
    for item in guest_items:
        requested[item["product_id"]] = requested.get(item["product_id"], 0) + item["quantity"]

    cart, _ = Cart.objects.get_or_create(customer=customer)
    existing = {
        item.product_id: item
        for item in cart.items.select_for_update().filter(product_id__in=requested)
    }
    products = {
        product.pk: product
        for product in Product.objects.select_for_update()
        .select_related("category")
        .filter(pk__in=sorted(requested))
    }
    conflicts = []
    for product_id, guest_quantity in requested.items():
        product = products.get(product_id)
        if product is None or not product.is_active or not product.category.is_active:
            conflicts.append({"product_id": product_id, "code": "unavailable", "message": "Product is no longer available."})
            continue
        desired_quantity = guest_quantity + (existing[product_id].quantity if product_id in existing else 0)
        available = _stock_quantity(product_id)
        if desired_quantity > available:
            conflicts.append(
                {
                    "product_id": product_id,
                    "code": "insufficient_stock",
                    "message": f"Only {available} units are currently available for the merged quantity.",
                    "requested_quantity": desired_quantity,
                    "available_quantity": available,
                }
            )
    if conflicts:
        raise CartMergeConflictError(conflicts)

    for product_id, guest_quantity in requested.items():
        product = products[product_id]
        if product_id in existing:
            item = existing[product_id]
            item.quantity += guest_quantity
            item.save(update_fields=("quantity", "updated_at"))
        else:
            CartItem.objects.create(cart=cart, product=product, quantity=guest_quantity, price_at_addition=product.price)
    return cart
