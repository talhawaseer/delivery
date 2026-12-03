from dataclasses import dataclass

from django.db import transaction
from common.models import PlatformSettings

from .models import (
    ORDER_STATUS_CONFIRMED,
    ORDER_STATUS_DELIVERED,
    ORDER_STATUS_DELIVERY_FAILED,
    ORDER_STATUS_OUT_FOR_DELIVERY,
    ORDER_STATUS_PLACED,
    ORDER_STATUS_PREPARING,
    ORDER_STATUS_READY_FOR_DISPATCH,
    ORDER_STATUS_REJECTED,
    Order,
    OrderItem,
    OrderStatusHistory,
)

ALLOWED_STATUS_TRANSITIONS = {
    ORDER_STATUS_PLACED: {ORDER_STATUS_CONFIRMED, ORDER_STATUS_REJECTED},
    ORDER_STATUS_CONFIRMED: {ORDER_STATUS_PREPARING},
    ORDER_STATUS_PREPARING: {ORDER_STATUS_READY_FOR_DISPATCH},
    ORDER_STATUS_READY_FOR_DISPATCH: {ORDER_STATUS_OUT_FOR_DELIVERY},
    ORDER_STATUS_OUT_FOR_DELIVERY: {ORDER_STATUS_DELIVERED, ORDER_STATUS_DELIVERY_FAILED},
}


class InvalidOrderStatusTransition(Exception):
    pass


@dataclass(frozen=True)
class OrderCreationResult:
    order: Order
    created: bool


@transaction.atomic
def create_order_record(*, customer, contact_snapshot, address_snapshot, payment_method, subtotal, discount_amount,
                        delivery_fee, grand_total, items, idempotency_key=None, tax_amount=0):
    if idempotency_key:
        existing = Order.objects.filter(idempotency_key=idempotency_key).first()
        if existing:
            return OrderCreationResult(existing, False)

    order = Order.objects.create(
        customer=customer,
        customer_contact_snapshot=contact_snapshot,
        delivery_address_snapshot=address_snapshot,
        payment_method=payment_method,
        subtotal=subtotal,
        discount_amount=discount_amount,
        delivery_fee=delivery_fee,
        tax_amount=tax_amount,
        grand_total=grand_total,
        idempotency_key=idempotency_key,
    )
    for item_data in items:
        item = OrderItem(order=order, **item_data)
        item.full_clean()
        item.save()
    OrderStatusHistory.objects.create(order=order, new_status=order.status)
    return OrderCreationResult(order, True)


@transaction.atomic
def transition_order(*, order_id, new_status, actor, reason=""):
    if not actor or not actor.is_authenticated or not actor.is_staff:
        raise PermissionError("Only authenticated staff can change order status.")
    if not (actor.has_perm("orders.change_order") or actor.has_perm("deliveries.change_delivery_status")):
        raise PermissionError("The actor lacks order status permission.")

    order = Order.objects.select_for_update().get(pk=order_id)
    allowed = set(ALLOWED_STATUS_TRANSITIONS.get(order.status, set()))
    if new_status == "cancelled":
        settings = PlatformSettings.objects.first()
        before_confirmation = order.status == ORDER_STATUS_PLACED
        after_confirmation = order.status != ORDER_STATUS_PLACED
        if not settings or (before_confirmation and settings.cancellation_before_confirmation is not True) or (after_confirmation and settings.cancellation_after_confirmation is not True):
            raise InvalidOrderStatusTransition("Cancellation is not enabled for this order status.")
        if settings.cancellation_reason_required is True and not reason.strip():
            raise InvalidOrderStatusTransition("A cancellation reason is required.")
        allowed.add("cancelled")
    if new_status not in allowed:
        raise InvalidOrderStatusTransition(f"Cannot move an order from {order.status} to {new_status}.")
    previous_status = order.status
    order.status = new_status
    order.save(update_fields=("status", "updated_at"))
    OrderStatusHistory.objects.create(
        order=order,
        previous_status=previous_status,
        new_status=new_status,
        actor=actor,
        reason=reason,
    )
    return order
