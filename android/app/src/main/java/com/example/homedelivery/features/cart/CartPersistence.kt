package com.example.homedelivery.features.cart

import android.content.Context
import android.content.SharedPreferences
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

sealed interface CartRestoreResult {
    data class Success(val items: List<CartItem>) : CartRestoreResult
    data object Corrupted : CartRestoreResult
    data class Failure(val message: String) : CartRestoreResult
}

sealed interface CartSaveResult {
    data object Success : CartSaveResult
    data class Failure(val message: String) : CartSaveResult
}

interface CartStore {
    fun load(): CartRestoreResult
    fun save(items: List<CartItem>): CartSaveResult
}

class SharedPreferencesCartStore(
    context: Context,
    private val json: Json,
) : CartStore {
    private val preferences: SharedPreferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    override fun load(): CartRestoreResult {
        val encoded = preferences.getString(CART_KEY, null) ?: return CartRestoreResult.Success(emptyList())
        return runCatching {
            val snapshot = json.decodeFromString<CartSnapshot>(encoded)
            require(snapshot.items.all(::isValidCartItem))
            CartRestoreResult.Success(snapshot.items)
        }.getOrElse { CartRestoreResult.Corrupted }
    }

    override fun save(items: List<CartItem>): CartSaveResult {
        return runCatching {
            require(items.all(::isValidCartItem))
            val encoded = json.encodeToString(CartSnapshot(items))
            check(preferences.edit().putString(CART_KEY, encoded).commit())
            CartSaveResult.Success
        }.getOrElse { CartSaveResult.Failure("Cart could not be saved locally.") }
    }

    private fun isValidCartItem(item: CartItem): Boolean =
        item.productId > 0 && item.quantity > 0 && runCatching { item.unitPriceDecimal() }.isSuccess

    private companion object {
        const val PREFERENCES_NAME = "home_delivery_cart"
        const val CART_KEY = "snapshot"
    }
}

interface CartRepository {
    suspend fun restore(): CartRestoreResult
    suspend fun save(items: List<CartItem>): CartSaveResult
}

class LocalCartRepository(private val store: CartStore) : CartRepository {
    override suspend fun restore(): CartRestoreResult = store.load()
    override suspend fun save(items: List<CartItem>): CartSaveResult = store.save(items)
}
