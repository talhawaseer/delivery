package com.example.homedelivery.features.delivery

import com.example.homedelivery.core.network.NetworkModule
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeliveryApiParsingTest {
    private val json: Json = NetworkModule.json()

    @Test
    fun parsesBackendZoneAndSlotPayloads() {
        val zones = json.decodeFromString<List<DeliveryZoneDto>>(
            """[{"id":1,"code":"zone-1","name":"Zone 1","is_active":true,"fee_rules":[{"id":4,"zone":1,"category_type":"food","fee":"100.00"}]}]""",
        )
        val slots = json.decodeFromString<List<DeliverySlotDto>>(
            """[{"id":2,"delivery_date":"2030-01-01","starts_at":"09:00:00","ends_at":"11:00:00","is_active":true}]""",
        )
        assertEquals("Zone 1", zones.single().name)
        assertEquals("100.00", zones.single().feeRules.single().fee)
        assertEquals("2030-01-01", slots.single().deliveryDate)
        assertTrue(slots.single().isActive)
    }
}
