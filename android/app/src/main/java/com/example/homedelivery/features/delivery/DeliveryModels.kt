package com.example.homedelivery.features.delivery

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class DeliveryFeeRuleDto(
    val id: Int,
    val zone: Int,
    @SerialName("category_type") val categoryType: String,
    val fee: String,
)

@Serializable
data class DeliveryZoneDto(
    val id: Int,
    val code: String,
    val name: String,
    @SerialName("is_active") val isActive: Boolean,
    @SerialName("fee_rules") val feeRules: List<DeliveryFeeRuleDto> = emptyList(),
)

@Serializable
data class DeliverySlotDto(
    val id: Int,
    @SerialName("delivery_date") val deliveryDate: String,
    @SerialName("starts_at") val startsAt: String,
    @SerialName("ends_at") val endsAt: String,
    @SerialName("is_active") val isActive: Boolean,
)

fun DeliverySlotDto.displayLabel(): String = "$deliveryDate, ${startsAt.take(5)}–${endsAt.take(5)}"
