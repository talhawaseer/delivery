package com.example.homedelivery.features.cart

import com.example.homedelivery.features.catalogue.data.ProductDto
import java.math.BigDecimal
import java.math.RoundingMode
import kotlinx.serialization.Serializable

@Serializable
data class CartItem(
    val productId: Int,
    val name: String,
    val imageUrl: String = "",
    val unitPrice: String,
    val categoryName: String = "",
    val quantity: Int,
)

@Serializable
data class CartSnapshot(val items: List<CartItem>)

fun ProductDto.toCartItem() = CartItem(
    productId = id,
    name = name,
    imageUrl = imageUrl,
    unitPrice = price,
    categoryName = categoryName,
    quantity = 1,
)

fun CartItem.unitPriceDecimal(): BigDecimal = unitPrice.toBigDecimal()

fun CartItem.subtotalDecimal(): BigDecimal = unitPriceDecimal().multiply(quantity.toBigDecimal())

fun BigDecimal.toCurrencyString(): String = setScale(2, RoundingMode.UNNECESSARY).toPlainString()
