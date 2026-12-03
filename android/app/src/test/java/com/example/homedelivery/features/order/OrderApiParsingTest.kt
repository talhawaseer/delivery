package com.example.homedelivery.features.order

import com.example.homedelivery.core.network.NetworkModule
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class OrderApiParsingTest {
    @Test
    fun parsesServerOrderResponse() {
        val response = NetworkModule.json().decodeFromString<OrderResponseDto>(
            """{"public_reference":"HD-ABC123","status":"placed","subtotal":"10.00","discount_amount":"0.00","delivery_fee":"100.00","grand_total":"110.00","tax_amount":"0.00","currency":"PKR","payment_method":"cod","payment_state":"pending","items":[{"product_name_snapshot":"Apples","sku_snapshot":"APL","category_snapshot":"Food","unit_price":"10.00","quantity":1,"line_total":"10.00"}]}""",
        )
        assertEquals("HD-ABC123", response.publicReference)
        assertEquals("PKR", response.currency)
        assertEquals("10.00", response.items.single().lineTotal)
    }
}
