package com.example.homedelivery.features.cart

import com.example.homedelivery.core.network.NetworkError
import com.example.homedelivery.features.catalogue.data.ProductDto
import java.math.BigDecimal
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
class CartViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeCartRepository

    @Before fun setUp() { Dispatchers.setMain(dispatcher); repository = FakeCartRepository() }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun addingSameProductMergesIntoOneEntry() = runTest {
        val viewModel = CartViewModel(repository)
        advanceUntilIdle()
        viewModel.addProduct(product(7, "Apples", "2.50"))
        viewModel.addProduct(product(7, "Apples", "2.50"))
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.items.size)
        assertEquals(2, viewModel.uiState.value.items.single().quantity)
        assertEquals(2, viewModel.uiState.value.itemCount)
    }

    @Test
    fun quantityChangesAndRemovalUpdateBigDecimalSubtotal() = runTest {
        val viewModel = CartViewModel(repository)
        advanceUntilIdle()
        viewModel.addProduct(product(7, "Apples", "2.50"))
        advanceUntilIdle()
        viewModel.increase(7)
        advanceUntilIdle()
        assertEquals(BigDecimal("5.00"), viewModel.uiState.value.subtotal)
        viewModel.decrease(7)
        viewModel.decrease(7)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.items.isEmpty())
    }

    @Test
    fun restoredItemsAndCorruptStorageAreRepresentedSafely() = runTest {
        repository.restoreResult = CartRestoreResult.Success(listOf(CartItem(7, "Apples", unitPrice = "2.50", quantity = 2)))
        val restored = CartViewModel(repository)
        advanceUntilIdle()
        assertEquals(2, restored.uiState.value.itemCount)

        repository.restoreResult = CartRestoreResult.Corrupted
        val corrupt = CartViewModel(repository)
        advanceUntilIdle()
        assertEquals(0, corrupt.uiState.value.itemCount)
        assertTrue(corrupt.uiState.value.storageError != null)
    }

    @Test
    fun persistenceFailureIsExposedAfterImmediateStateUpdate() = runTest {
        repository.saveResult = CartSaveResult.Failure("storage unavailable")
        val viewModel = CartViewModel(repository)
        advanceUntilIdle()
        viewModel.addProduct(product(7, "Apples", "2.50"))
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.itemCount)
        assertEquals("storage unavailable", viewModel.uiState.value.storageError)
    }

    private fun product(id: Int, name: String, price: String) = ProductDto(id, name, "", price, "", 1, "Groceries", "groceries", "grocery")

    private class FakeCartRepository : CartRepository {
        var restoreResult: CartRestoreResult = CartRestoreResult.Success(emptyList())
        var saveResult: CartSaveResult = CartSaveResult.Success
        override suspend fun restore() = restoreResult
        override suspend fun save(items: List<CartItem>) = saveResult
    }
}
