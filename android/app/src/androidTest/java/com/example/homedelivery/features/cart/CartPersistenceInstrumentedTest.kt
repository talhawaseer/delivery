package com.example.homedelivery.features.cart

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.homedelivery.core.network.NetworkModule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CartPersistenceInstrumentedTest {
    @Test
    fun sharedPreferencesCartRoundTripsAndReportsCorruption() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val preferences = context.getSharedPreferences("home_delivery_cart", 0)
        preferences.edit().clear().commit()
        val store = SharedPreferencesCartStore(context, NetworkModule.json())
        val item = CartItem(7, "Apples", unitPrice = "2.50", quantity = 2)

        assertEquals(CartSaveResult.Success, store.save(listOf(item)))
        assertEquals(CartRestoreResult.Success(listOf(item)), store.load())

        preferences.edit().putString("snapshot", "not-json").commit()
        assertTrue(store.load() is CartRestoreResult.Corrupted)
        preferences.edit().clear().commit()
    }
}
