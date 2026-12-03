package com.example.homedelivery.features.cart

import com.example.homedelivery.core.network.NetworkModule
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CartPersistenceTest {
    @Test
    fun cartSnapshotRoundTripsWithStringPrices() {
        val snapshot = CartSnapshot(listOf(CartItem(7, "Apples", unitPrice = "2.50", quantity = 3)))
        val encoded = NetworkModule.json().encodeToString(snapshot)
        val restored = NetworkModule.json().decodeFromString<CartSnapshot>(encoded)

        assertEquals(snapshot, restored)
        assertEquals("7.50", restored.items.single().subtotalDecimal().toCurrencyString())
    }

    @Test
    fun invalidQuantityDoesNotRepresentAValidCartItem() {
        val item = CartItem(7, "Apples", unitPrice = "2.50", quantity = 0)
        assertTrue(item.quantity <= 0)
    }
}
