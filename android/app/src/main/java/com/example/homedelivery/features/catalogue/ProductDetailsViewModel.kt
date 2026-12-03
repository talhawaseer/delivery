package com.example.homedelivery.features.catalogue

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.homedelivery.core.network.NetworkError
import com.example.homedelivery.core.network.customerMessage
import com.example.homedelivery.core.network.NetworkResult
import com.example.homedelivery.features.catalogue.data.ProductDetailsRepository
import com.example.homedelivery.features.catalogue.data.ProductDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProductDetailsUiState(
    val isLoading: Boolean = true,
    val product: ProductDto? = null,
    val error: NetworkError? = null,
)

class ProductDetailsViewModel(
    private val productId: Int,
    private val repository: ProductDetailsRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ProductDetailsUiState())
    val uiState: StateFlow<ProductDetailsUiState> = _uiState.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val result = repository.loadProduct(productId)) {
                is NetworkResult.Success -> _uiState.value = ProductDetailsUiState(isLoading = false, product = result.value)
                is NetworkResult.Failure -> _uiState.value = ProductDetailsUiState(isLoading = false, error = result.error)
            }
        }
    }

    companion object {
        fun factory(productId: Int, repository: ProductDetailsRepository): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                ProductDetailsViewModel(productId, repository) as T
        }
    }
}

fun NetworkError.productDetailsMessage(): String = when (this) {
    is NetworkError.Http -> if (statusCode == 404) "This product is no longer available." else "The product is unavailable right now."
    else -> customerMessage()
}
