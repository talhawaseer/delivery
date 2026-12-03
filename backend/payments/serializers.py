from rest_framework import serializers

from .models import PaymentReceipt


class PaymentReceiptSerializer(serializers.ModelSerializer):
    class Meta:
        model = PaymentReceipt
        fields = ("id", "state", "receipt", "verified_at", "rejection_reason", "created_at")
        read_only_fields = ("state", "verified_at", "rejection_reason", "created_at")


class PaymentVerificationSerializer(serializers.Serializer):
    state = serializers.ChoiceField(choices=("verified", "rejected"))
    rejection_reason = serializers.CharField(required=False, allow_blank=True, max_length=500)
