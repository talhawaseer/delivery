package com.example.homedelivery.features.order

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class OrderRequestItemDto(
    @SerialName("product_id") val productId: Int,
    val quantity: Int,
)

@Serializable
data class OrderRequestDto(
    val items: List<OrderRequestItemDto>,
    @SerialName("full_name") val fullName: String,
    val phone: String,
    val email: String = "",
    val address: String,
    val area: String,
    @SerialName("zone_id") val zoneId: Int,
    @SerialName("slot_id") val slotId: Int,
    @SerialName("payment_method") val paymentMethod: String,
    @SerialName("idempotency_key") val idempotencyKey: String,
)

@Serializable
data class OrderItemDto(
    @SerialName("product_name_snapshot") val productName: String,
    @SerialName("sku_snapshot") val sku: String,
    @SerialName("category_snapshot") val category: String,
    @SerialName("unit_price") val unitPrice: String,
    val quantity: Int,
    @SerialName("line_total") val lineTotal: String,
)

@Serializable
data class GuestOrderLookupRequestDto(
    @SerialName("public_reference") val publicReference: String,
    val phone: String,
)

@Serializable
data class OrderResponseDto(
    @SerialName("public_reference") val publicReference: String,
    val status: String,
    val subtotal: String,
    @SerialName("discount_amount") val discountAmount: String,
    @SerialName("delivery_fee") val deliveryFee: String,
    @SerialName("grand_total") val grandTotal: String,
    @SerialName("tax_amount") val taxAmount: String,
    val currency: String,
    @SerialName("payment_method") val paymentMethod: String,
    @SerialName("payment_state") val paymentState: String,
    val items: List<OrderItemDto> = emptyList(),
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("updated_at") val updatedAt: String = "",
)

@Serializable
data class PaymentReceiptResponseDto(
    val id: Int,
    val state: String,
    val receipt: String = "",
    @SerialName("verified_at") val verifiedAt: String? = null,
    @SerialName("rejection_reason") val rejectionReason: String = "",
    @SerialName("created_at") val createdAt: String = "",
)
