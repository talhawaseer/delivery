from django.utils import timezone
from rest_framework import permissions, status
from rest_framework.response import Response
from rest_framework.views import APIView

from orders.models import Order
from .models import PaymentReceipt
from .serializers import PaymentReceiptSerializer, PaymentVerificationSerializer


class ReceiptUploadView(APIView):
    permission_classes = [permissions.AllowAny]

    def post(self, request, reference):
        order = Order.objects.filter(public_reference=reference).first()
        if not order or order.payment_method != "bank_transfer":
            return Response({"error": {"code": "receipt_not_allowed", "detail": "Receipt upload is not available for this order."}}, status=400)
        if not request.user.is_authenticated and (request.data.get("phone", "") != order.customer_contact_snapshot.get("phone")):
            return Response({"error": {"code": "order_not_found", "detail": "Order reference or phone number is incorrect."}}, status=404)
        if request.user.is_authenticated and order.customer_id not in (None, request.user.id) and not request.user.is_staff:
            return Response(status=403)
        receipt = request.FILES.get("receipt")
        if not receipt or not receipt.name.lower().endswith((".jpg", ".jpeg", ".png", ".pdf")):
            return Response({"error": {"code": "invalid_receipt", "detail": "Upload a JPG, PNG or PDF receipt."}}, status=400)
        instance, _ = PaymentReceipt.objects.update_or_create(order=order, defaults={"receipt": receipt, "state": "pending", "verified_by": None, "verified_at": None, "rejection_reason": ""})
        return Response(PaymentReceiptSerializer(instance).data, status=status.HTTP_201_CREATED)


class PaymentVerificationView(APIView):
    permission_classes = [permissions.IsAdminUser]

    def post(self, request, receipt_id):
        if not request.user.has_perm("orders.verify_payment"):
            return Response(status=403)
        receipt = PaymentReceipt.objects.filter(pk=receipt_id).first()
        if not receipt:
            return Response(status=404)
        serializer = PaymentVerificationSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        receipt.state = serializer.validated_data["state"]
        receipt.rejection_reason = serializer.validated_data.get("rejection_reason", "")
        receipt.verified_by = request.user
        receipt.verified_at = timezone.now()
        receipt.save(update_fields=("state", "rejection_reason", "verified_by", "verified_at"))
        receipt.order.payment_state = "verified" if receipt.state == "verified" else "rejected"
        receipt.order.save(update_fields=("payment_state", "updated_at"))
        return Response(PaymentReceiptSerializer(receipt).data)
