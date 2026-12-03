package com.example.homedelivery.features.catalogue

import com.example.homedelivery.core.network.NetworkError
import com.example.homedelivery.core.network.NetworkResult
import com.example.homedelivery.features.catalogue.data.CategoryDto
import com.example.homedelivery.features.catalogue.data.CatalogueRepository
import com.example.homedelivery.features.catalogue.data.PaginatedResponse
import com.example.homedelivery.features.catalogue.data.ProductDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class CatalogueViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeCatalogueRepository

    @Before fun setUp() { Dispatchers.setMain(dispatcher); repository = FakeCatalogueRepository() }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun successfulLoadAndCategorySelectionFilterLoadedProducts() = runTest {
        repository.categoriesResult = NetworkResult.Success(categoryPage(listOf(CategoryDto(1, "Groceries", "groceries", "grocery"))))
        repository.productsResult = NetworkResult.Success(productPage(listOf(product(1, "Rice", "groceries"), product(2, "Cake", "food"))))
        val viewModel = CatalogueViewModel(repository)
        advanceUntilIdle()

        viewModel.selectCategory("food")

        assertEquals(listOf("Cake"), viewModel.uiState.value.visibleProducts.map { it.name })
    }

    @Test
    fun failedLoadExposesErrorAndRetryReloads() = runTest {
        repository.categoriesResult = NetworkResult.Failure(NetworkError.ConnectionFailure)
        repository.productsResult = NetworkResult.Failure(NetworkError.ConnectionFailure)
        val viewModel = CatalogueViewModel(repository)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.error is NetworkError.ConnectionFailure)

        repository.categoriesResult = NetworkResult.Success(categoryPage())
        repository.productsResult = NetworkResult.Success(productPage(listOf(product(1, "Rice", "groceries"))))
        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.products.size)
        assertEquals(null, viewModel.uiState.value.error)
    }

    @Test
    fun successfulEmptyProductsDifferFromFailedProductRequest() = runTest {
        repository.categoriesResult = NetworkResult.Success(categoryPage())
        repository.productsResult = NetworkResult.Failure(NetworkError.Http(503, "offline", "internal detail"))
        val viewModel = CatalogueViewModel(repository)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.products.isEmpty())
        assertTrue(viewModel.uiState.value.productsError is NetworkError.Http)
        assertEquals(null, viewModel.uiState.value.categoryError)
        assertEquals("offline", (viewModel.uiState.value.productsError as NetworkError.Http).code)
    }

    @Test
    fun successfulEmptyCatalogueHasNoError() = runTest {
        repository.categoriesResult = NetworkResult.Success(categoryPage())
        repository.productsResult = NetworkResult.Success(productPage())
        val viewModel = CatalogueViewModel(repository)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.products.isEmpty())
        assertEquals(null, viewModel.uiState.value.error)
        assertEquals(null, viewModel.uiState.value.productsError)
    }

    @Test
    fun nextPageAppendsProductsAndStopsWhenBackendHasNoNextPage() = runTest {
        repository.categoriesResult = NetworkResult.Success(categoryPage())
        repository.productsResult = NetworkResult.Success(productPage(listOf(product(1, "Rice", "groceries")), next = "next"))
        repository.nextProductsResult = NetworkResult.Success(productPage(listOf(product(2, "Flour", "groceries"))))
        val viewModel = CatalogueViewModel(repository)
        advanceUntilIdle()

        viewModel.loadNextProducts()
        advanceUntilIdle()

        assertEquals(listOf("Rice", "Flour"), viewModel.uiState.value.products.map { it.name })
        assertEquals(null, viewModel.uiState.value.nextProductPage)
    }

    private fun categoryPage(categories: List<CategoryDto> = emptyList()) =
        PaginatedResponse(count = categories.size, results = categories)

    private fun productPage(products: List<ProductDto> = emptyList(), next: String? = null) =
        PaginatedResponse(count = products.size, next = next, results = products)

    private fun product(id: Int, name: String, categorySlug: String) = ProductDto(id, name, "", "10.00", "", 1, categorySlug, categorySlug, "grocery")

    private class FakeCatalogueRepository : CatalogueRepository {
        var categoriesResult: NetworkResult<PaginatedResponse<CategoryDto>> = NetworkResult.Success(PaginatedResponse(0, results = emptyList()))
        var productsResult: NetworkResult<PaginatedResponse<ProductDto>> = NetworkResult.Success(PaginatedResponse(0, results = emptyList()))
        var nextProductsResult: NetworkResult<PaginatedResponse<ProductDto>> = NetworkResult.Success(PaginatedResponse(0, results = emptyList()))
        override suspend fun loadCategories(page: Int) = categoriesResult
        override suspend fun loadProducts(page: Int) = if (page == 1) productsResult else nextProductsResult
    }
}
