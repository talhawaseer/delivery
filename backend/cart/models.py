from decimal import Decimal

from django.conf import settings
from django.core.validators import MinValueValidator
from django.db import models

from catalog.models import Product
from common.models import TimeStampedModel


class Cart(TimeStampedModel):
    customer = models.OneToOneField(settings.AUTH_USER_MODEL, on_delete=models.CASCADE, related_name="cart")

    class Meta:
        ordering = ("-updated_at",)

    @property
    def subtotal(self):
        return sum((item.current_line_subtotal for item in self.items.select_related("product")), Decimal("0.00"))


class CartItem(TimeStampedModel):
    cart = models.ForeignKey(Cart, on_delete=models.CASCADE, related_name="items")
    product = models.ForeignKey(Product, on_delete=models.PROTECT, related_name="cart_items")
    quantity = models.PositiveIntegerField(validators=[MinValueValidator(1)])
    price_at_addition = models.DecimalField(max_digits=12, decimal_places=2)

    class Meta:
        constraints = [
            models.UniqueConstraint(fields=("cart", "product"), name="cart_item_unique_product"),
            models.CheckConstraint(condition=models.Q(quantity__gte=1), name="cart_item_quantity_positive"),
            models.CheckConstraint(condition=models.Q(price_at_addition__gte=0), name="cart_item_price_non_negative"),
        ]
        ordering = ("created_at", "id")

    @property
    def current_unit_price(self):
        return self.product.price

    @property
    def current_line_subtotal(self):
        return self.current_unit_price * self.quantity

    @property
    def price_changed(self):
        return self.price_at_addition != self.current_unit_price
