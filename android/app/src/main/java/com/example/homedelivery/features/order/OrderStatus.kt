package com.example.homedelivery.features.order

val normalOrderStatuses = listOf(
    "placed",
    "confirmed",
    "preparing",
    "ready_for_dispatch",
    "out_for_delivery",
    "delivered",
)

val exceptionOrderStatuses = setOf("rejected", "cancelled", "delivery_failed")

fun String.statusLabel(): String = replace('_', ' ').replaceFirstChar { it.uppercase() }
