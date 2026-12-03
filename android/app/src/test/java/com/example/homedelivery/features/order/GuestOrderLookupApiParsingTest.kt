package com.example.homedelivery.features.order

import com.example.homedelivery.core.network.NetworkModule
import org.junit.Assert.assertEquals
import org.junit.Test

class GuestOrderLookupApiParsingTest {
    @Test
    fun parsesLookupResponseFieldsPermittedByBackend() {
        val response = NetworkModule.json().decodeFromString<OrderResponseDto>(
            """{"public_reference":"HD-ABC123","status":"confirmed","subtotal":"10.00","discount_amount":"0.00","delivery_fee":"100.00","grand_total":"110.00","tax_amount":"0.00","currency":"PKR","payment_method":"cod","payment_state":"pending","created_at":"2026-12-01T10:00:00Z","updated_at":"2026-12-01T10:00:00Z","items":[]}""",
        )
        assertEquals("HD-ABC123", response.publicReference)
        assertEquals("confirmed", response.status)
        assertEquals("2026-12-01T10:00:00Z", response.createdAt)
    }
}
