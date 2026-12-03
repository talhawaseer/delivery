# 05 — User Workflows

## Customer purchase
1. Visit storefront.
2. Browse groceries or food categories.
3. Open product details and add quantity to cart.
4. Review cart.
5. Continue as a guest or sign in/register; provide full name, phone, delivery address and delivery area/zone. Guest email requirement remains TBD.
6. Select an owner-configured delivery date and fixed time slot. Initial slots have no automatic capacity limits; schedule values remain TBD.
7. Select COD or bank transfer.
8. Review server-calculated item subtotal, applicable tax, delivery fee and total. Mixed grocery/food orders add both category fees. Fee amounts, minimum amount and tax calculation remain TBD and must be approved before checkout can calculate a final total.
9. Submit order.
10. Receive order reference and status. Guest status access requires the order reference and order phone number.
11. If bank transfer: upload receipt; wait for admin verification.
12. View status updates.

## Admin order processing
1. Staff signs in.
2. Opens new orders queue.
3. Reviews order, address, slot, item availability and payment method.
4. Confirms or rejects order.
5. Coordinates supplier sourcing internally.
6. Marks preparing and ready for dispatch.
7. Records rider name/contact and dispatch details.
8. Marks out for delivery.
9. Marks delivered or delivery failed, with reason where applicable.

## Bank transfer verification
1. Customer selects bank transfer and submits order.
2. Customer uploads receipt.
3. Order payment state becomes `pending_verification`.
4. Authorized staff inspects receipt and verifies or rejects it.
5. System records staff actor, time and decision.
6. Customer sees the payment state and any required next action.

## Unavailable item
1. Staff identifies unavailable item during fulfilment.
2. Staff contacts customer using approved support channel.
3. Customer chooses replacement or cancellation of affected item.
4. Staff records decision.
5. Backend recalculates totals and any refund/adjustment.
6. Customer is informed of revised order.

## Workflow edge cases to test
- Guest checkout with missing contact details.
- Customer tries to read another customer's order.
- Product becomes inactive or out of stock after being added to cart.
- Two customers attempt to buy the last unit.
- Duplicate checkout submission.
- Receipt upload is rejected or is not an image/PDF of permitted size.
- Admin attempts invalid status transition.
- Mixed-category order has ambiguous delivery fee.
- Slot becomes unavailable before checkout completes.
- Customer changes saved address after order placement.
