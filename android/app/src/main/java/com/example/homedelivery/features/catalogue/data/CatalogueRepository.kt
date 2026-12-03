package com.example.homedelivery.features.catalogue.data

import com.example.homedelivery.core.network.DeliveryApi
import com.example.homedelivery.core.network.NetworkResult
import com.example.homedelivery.core.network.safeApiCall
import kotlinx.serialization.json.Json

interface CatalogueRepository {
    suspend fun loadCategories(page: Int = 1): NetworkResult<PaginatedResponse<CategoryDto>>
    suspend fun loadProducts(page: Int = 1): NetworkResult<PaginatedResponse<ProductDto>>
}

interface ProductDetailsRepository {
    suspend fun loadProduct(id: Int): NetworkResult<ProductDto>
}

class CatalogueRepositoryImpl(
    private val api: DeliveryApi,
    private val json: Json,
    private val pageSize: Int = 25,
) : CatalogueRepository, ProductDetailsRepository {
    override suspend fun loadCategories(page: Int): NetworkResult<PaginatedResponse<CategoryDto>> =
        safeApiCall(json) { api.categories(page, pageSize) }

    override suspend fun loadProducts(page: Int): NetworkResult<PaginatedResponse<ProductDto>> =
        safeApiCall(json) { api.products(page, pageSize) }

    override suspend fun loadProduct(id: Int): NetworkResult<ProductDto> =
        safeApiCall(json) { api.product(id) }
}

class ProductDetailsRepositoryImpl(
    private val api: DeliveryApi,
    private val json: Json,
) : ProductDetailsRepository {
    override suspend fun loadProduct(id: Int): NetworkResult<ProductDto> =
        safeApiCall(json) { api.product(id) }
}
