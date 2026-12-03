package com.example.homedelivery.features.catalogue

import com.example.homedelivery.core.network.NetworkError
import com.example.homedelivery.core.network.NetworkResult
import com.example.homedelivery.features.catalogue.data.ProductDetailsRepository
import com.example.homedelivery.features.catalogue.data.ProductDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

@OptIn(ExperimentalCoroutinesApi::class)
class ProductDetailsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeProductRepository

    @Before fun setUp() { Dispatchers.setMain(dispatcher); repository = FakeProductRepository() }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun productLoadsIntoState() = runTest {
        repository.result = NetworkResult.Success(product())
        val viewModel = ProductDetailsViewModel(7, repository)
        advanceUntilIdle()
        assertEquals("Apples", viewModel.uiState.value.product?.name)
        assertEquals(false, viewModel.uiState.value.isLoading)
    }

    @Test
    fun notFoundCanBeRetried() = runTest {
        repository.result = NetworkResult.Failure(NetworkError.Http(404, "not_found", "Not found"))
        val viewModel = ProductDetailsViewModel(7, repository)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.error is NetworkError.Http)

        repository.result = NetworkResult.Success(product())
        viewModel.load()
        advanceUntilIdle()
        assertEquals("Apples", viewModel.uiState.value.product?.name)
        assertEquals(null, viewModel.uiState.value.error)
    }

    private fun product() = ProductDto(7, "Apples", "Fresh", "250.00", "", 2, "Food", "food", "food")

    private class FakeProductRepository : ProductDetailsRepository {
        var result: NetworkResult<ProductDto> = NetworkResult.Failure(NetworkError.Unexpected("unset"))
        override suspend fun loadProduct(id: Int) = result
    }
}
