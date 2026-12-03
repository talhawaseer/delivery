package com.example.homedelivery.features.order

import com.example.homedelivery.core.network.NetworkError
import com.example.homedelivery.core.network.NetworkResult
import com.example.homedelivery.features.cart.CartItem
import com.example.homedelivery.features.checkout.CheckoutFormState
import com.example.homedelivery.features.checkout.PaymentMethod
import com.example.homedelivery.features.delivery.DeliverySlotDto
import com.example.homedelivery.features.delivery.DeliveryUiState
import com.example.homedelivery.features.delivery.DeliveryZoneDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OrderViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun successUsesServerResponseAndConfirmsOnce() = runTest {
        val repository = FakeOrderRepository(NetworkResult.Success(serverOrder()))
        val viewModel = OrderViewModel(repository)
        var confirmed = 0
        viewModel.submit(form(), delivery(), listOf(CartItem(7, "Apples", unitPrice = "1.00", quantity = 2))) { confirmed++ }
        viewModel.submit(form(), delivery(), listOf(CartItem(7, "Apples", unitPrice = "1.00", quantity = 2))) { confirmed++ }
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.state.value is OrderSubmissionState.Success)
        assertEquals(1, confirmed)
        assertEquals("HD-SYNTHETIC", (viewModel.state.value as OrderSubmissionState.Success).order.publicReference)
        assertEquals(1, repository.requests.size)
        assertEquals("cod", repository.requests.single().paymentMethod)
    }

    @Test
    fun networkFailureIsUncertainAndDoesNotInvokeConfirmation() = runTest {
        val repository = FakeOrderRepository(NetworkResult.Failure(NetworkError.Timeout))
        val viewModel = OrderViewModel(repository)
        var confirmed = false
        val items = listOf(CartItem(7, "Apples", unitPrice = "1.00", quantity = 1))
        viewModel.submit(form(), delivery(), items) { confirmed = true }
        viewModel.submit(form(), delivery(), items) { confirmed = true }
        dispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.state.value is OrderSubmissionState.Uncertain)
        assertEquals(false, confirmed)
        assertEquals(1, repository.requests.size)
    }

    @Test
    fun backendDetailsAreNotShownInOrderFailureMessage() = runTest {
        val viewModel = OrderViewModel(FakeOrderRepository(NetworkResult.Failure(NetworkError.Http(400, "invalid", "internal stack trace"))))
        viewModel.submit(form(), delivery(), listOf(CartItem(7, "Apples", unitPrice = "1.00", quantity = 1))) {}
        dispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.state.value as OrderSubmissionState.Failure
        assertTrue(state.message.contains("Some information"))
        assertTrue(!state.message.contains("internal stack trace"))
    }

    private fun form() = CheckoutFormState("Customer", "03001234567", "", "Street", "Area", paymentMethod = PaymentMethod.Cod)
    private fun delivery() = DeliveryUiState(
        isLoading = false,
        zones = listOf(DeliveryZoneDto(1, "zone-1", "Zone 1", true)),
        slots = listOf(DeliverySlotDto(2, "2030-01-01", "09:00:00", "11:00:00", true)),
        selectedZoneId = 1,
        selectedSlotId = 2,
    )
    private fun serverOrder() = OrderResponseDto("HD-SYNTHETIC", "placed", "2.00", "0.00", "100.00", "102.00", "0.00", "PKR", "cod", "pending", emptyList())

    private class FakeOrderRepository(private val result: NetworkResult<OrderResponseDto>) : OrderRepository {
        val requests = mutableListOf<OrderRequestDto>()
        override suspend fun createOrder(request: OrderRequestDto): NetworkResult<OrderResponseDto> {
            requests += request
            return result
        }
    }
}
