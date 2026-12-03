package com.example.homedelivery.features.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.homedelivery.features.catalogue.data.ProductDto
import java.math.BigDecimal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class CartUiState(
    val isLoading: Boolean = true,
    val items: List<CartItem> = emptyList(),
    val storageError: String? = null,
    val feedback: String? = null,
) {
    val itemCount: Int get() = items.sumOf { it.quantity }
    val subtotal: BigDecimal get() = items.fold(BigDecimal.ZERO) { total, item -> total + item.subtotalDecimal() }
}

class CartViewModel(private val repository: CartRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(CartUiState())
    val uiState: StateFlow<CartUiState> = _uiState.asStateFlow()
    private val mutationMutex = Mutex()

    init { restore() }

    fun restore() {
        viewModelScope.launch {
            when (val result = repository.restore()) {
                is CartRestoreResult.Success -> _uiState.value = CartUiState(isLoading = false, items = result.items)
                CartRestoreResult.Corrupted -> _uiState.value = CartUiState(isLoading = false, storageError = "Saved cart data could not be restored.")
                is CartRestoreResult.Failure -> _uiState.value = CartUiState(isLoading = false, storageError = result.message)
            }
        }
    }

    fun addProduct(product: ProductDto) {
        mutate("Added ${product.name} to cart") { items ->
            val snapshot = product.toCartItem()
            val existing = items.firstOrNull { it.productId == product.id }
            if (existing == null) items + snapshot
            else items.map { if (it.productId == product.id) it.copy(quantity = it.quantity + 1) else it }
        }
    }

    fun increase(productId: Int) = mutate(null) { items -> items.map { if (it.productId == productId) it.copy(quantity = it.quantity + 1) else it } }

    fun decrease(productId: Int) = mutate(null) { items ->
        items.flatMap { item ->
            if (item.productId != productId) listOf(item)
            else if (item.quantity <= 1) emptyList() else listOf(item.copy(quantity = item.quantity - 1))
        }
    }

    fun remove(productId: Int) = mutate(null) { items -> items.filterNot { it.productId == productId } }
    fun clear() = mutate(null) { emptyList() }

    fun clearFeedback() { _uiState.update { it.copy(feedback = null) } }

    private fun mutate(feedback: String?, transform: (List<CartItem>) -> List<CartItem>) {
        viewModelScope.launch {
            mutationMutex.withLock {
                val updated = transform(_uiState.value.items)
                _uiState.update { it.copy(items = updated, feedback = feedback, storageError = null) }
                when (val result = repository.save(updated)) {
                    CartSaveResult.Success -> Unit
                    is CartSaveResult.Failure -> _uiState.update { it.copy(storageError = result.message) }
                }
            }
        }
    }

    companion object {
        fun factory(repository: CartRepository): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = CartViewModel(repository) as T
        }
    }
}
