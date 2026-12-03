package com.example.homedelivery.features.catalogue

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.homedelivery.core.network.NetworkResult
import com.example.homedelivery.features.catalogue.data.CatalogueRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class CatalogueViewModel(private val repository: CatalogueRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(CatalogueUiState())
    val uiState: StateFlow<CatalogueUiState> = _uiState.asStateFlow()

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    categories = emptyList(),
                    products = emptyList(),
                    totalProducts = 0,
                    nextProductPage = null,
                    error = null,
                    categoryError = null,
                    productsError = null,
                    paginationError = null,
                )
            }
            val categoryResult = async { repository.loadCategories() }
            val productResult = async { repository.loadProducts() }
            val categoryResponse = categoryResult.await()
            val productResponse = productResult.await()
            val categories = (categoryResponse as? NetworkResult.Success)?.value
            val products = (productResponse as? NetworkResult.Success)?.value
            val categoryError = (categoryResponse as? NetworkResult.Failure)?.error
            val productsError = (productResponse as? NetworkResult.Failure)?.error
            val error = listOf(categoryResponse, productResponse).firstNotNullOfOrNull { (it as? NetworkResult.Failure)?.error }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    categories = categories?.results ?: emptyList(),
                    products = products?.results ?: emptyList(),
                    totalProducts = products?.count ?: 0,
                    nextProductPage = products?.next?.let { 2 },
                    error = error,
                    categoryError = categoryError,
                    productsError = productsError,
                )
            }
        }
    }

    fun selectCategory(slug: String?) {
        _uiState.update { it.copy(selectedCategorySlug = slug) }
    }

    fun loadNextProducts() {
        val page = _uiState.value.nextProductPage ?: return
        if (_uiState.value.isLoadingMore) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true, error = null, paginationError = null) }
            when (val result = repository.loadProducts(page)) {
                is NetworkResult.Success -> _uiState.update { state ->
                    state.copy(
                        isLoadingMore = false,
                        products = state.products + result.value.results,
                        nextProductPage = if (result.value.next == null) null else page + 1,
                        totalProducts = result.value.count,
                        error = null,
                        paginationError = null,
                    )
                }
                is NetworkResult.Failure -> _uiState.update { it.copy(isLoadingMore = false, error = result.error, paginationError = result.error) }
            }
        }
    }

    companion object {
        fun factory(repository: CatalogueRepository): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = CatalogueViewModel(repository) as T
        }
    }
}

