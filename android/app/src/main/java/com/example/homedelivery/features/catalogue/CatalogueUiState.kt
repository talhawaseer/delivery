package com.example.homedelivery.features.catalogue

import com.example.homedelivery.core.network.NetworkError
import com.example.homedelivery.features.catalogue.data.CategoryDto
import com.example.homedelivery.features.catalogue.data.ProductDto

data class CatalogueUiState(
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val categories: List<CategoryDto> = emptyList(),
    val products: List<ProductDto> = emptyList(),
    val selectedCategorySlug: String? = null,
    val totalProducts: Int = 0,
    val nextProductPage: Int? = null,
    val error: NetworkError? = null,
    val categoryError: NetworkError? = null,
    val productsError: NetworkError? = null,
    val paginationError: NetworkError? = null,
) {
    val visibleProducts: List<ProductDto>
        get() = selectedCategorySlug?.let { slug -> products.filter { it.categorySlug == slug } } ?: products
}
