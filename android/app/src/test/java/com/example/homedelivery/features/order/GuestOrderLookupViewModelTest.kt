package com.example.homedelivery.features.order

import com.example.homedelivery.core.network.NetworkError
import com.example.homedelivery.core.network.NetworkResult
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
class GuestOrderLookupViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun successfulLookupClearsSensitiveInputs() = runTest {
        val repository = FakeGuestRepository(NetworkResult.Success(order()))
        val viewModel = GuestOrderLookupViewModel(repository)
        viewModel.updateReference("HD-SYNTHETIC")
        viewModel.updatePhone("03001234567")
        viewModel.lookup()
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.state.value is GuestOrderLookupState.Success)
        assertEquals("", viewModel.form.value.phone)
        assertEquals("HD-SYNTHETIC", repository.request?.publicReference)
    }

    @Test
    fun refreshUsesVerifiedRequestWithoutRestoringInputs() = runTest {
        val repository = FakeGuestRepository(NetworkResult.Success(order()))
        val viewModel = GuestOrderLookupViewModel(repository)
        viewModel.updateReference("HD-SYNTHETIC")
        viewModel.updatePhone("03001234567")
        viewModel.lookup()
        dispatcher.scheduler.advanceUntilIdle()
        viewModel.refresh()
        dispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.state.value is GuestOrderLookupState.Success)
        assertEquals("", viewModel.form.value.phone)
        assertEquals(2, repository.calls)
    }

    @Test
    fun failedRefreshPreservesLastSuccessfulOrderAndShowsSafeMessage() = runTest {
        val repository = FakeGuestRepository(
            listOf(
                NetworkResult.Success(order()),
                NetworkResult.Failure(NetworkError.Http(500, "server_error", "internal database detail")),
            ),
        )
        val viewModel = GuestOrderLookupViewModel(repository)
        viewModel.updateReference("HD-SYNTHETIC")
        viewModel.updatePhone("03001234567")
        viewModel.lookup()
        dispatcher.scheduler.advanceUntilIdle()
        viewModel.refresh()
        dispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.state.value as GuestOrderLookupState.RefreshFailure
        assertEquals("HD-SYNTHETIC", state.order.publicReference)
        assertTrue(state.message.contains("temporarily unavailable"))
        assertTrue(!state.message.contains("internal database detail"))
        assertEquals("", viewModel.form.value.phone)
    }

    @Test
    fun duplicateLookupTapWhileRequestIsQueuedMakesOnlyOneRequest() = runTest {
        val repository = FakeGuestRepository(NetworkResult.Success(order()))
        val viewModel = GuestOrderLookupViewModel(repository)
        viewModel.updateReference("HD-SYNTHETIC")
        viewModel.updatePhone("03001234567")
        viewModel.lookup()
        viewModel.lookup()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, repository.calls)
    }

    @Test
    fun notFoundMapsToNonDisclosureErrorAndClearsInputs() = runTest {
        val viewModel = GuestOrderLookupViewModel(FakeGuestRepository(NetworkResult.Failure(NetworkError.Http(404, "order_not_found"))))
        viewModel.updateReference("HD-UNKNOWN")
        viewModel.updatePhone("03000000000")
        viewModel.lookup()
        dispatcher.scheduler.advanceUntilIdle()
        val state = viewModel.state.value as GuestOrderLookupState.Failure
        assertTrue(state.notFound)
        assertTrue(state.message.contains("No order matched"))
        assertEquals("", viewModel.form.value.publicReference)
    }

    @Test
    fun rejectsBlankInputWithoutNetworkCall() = runTest {
        val repository = FakeGuestRepository(NetworkResult.Success(order()))
        val viewModel = GuestOrderLookupViewModel(repository)
        viewModel.lookup()
        dispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.form.value.error != null)
        assertEquals(null, repository.request)
    }

    private fun order() = OrderResponseDto("HD-SYNTHETIC", "placed", "10.00", "0.00", "100.00", "110.00", "0.00", "PKR", "cod", "pending")

    private class FakeGuestRepository(private val results: List<NetworkResult<OrderResponseDto>>) : GuestOrderRepository {
        constructor(result: NetworkResult<OrderResponseDto>) : this(listOf(result))
        var request: GuestOrderLookupRequestDto? = null
        var calls: Int = 0
        override suspend fun lookupOrder(request: GuestOrderLookupRequestDto): NetworkResult<OrderResponseDto> {
            this.request = request
            val result = results.getOrElse(calls) { results.last() }
            calls++
            return result
        }
        override suspend fun uploadReceipt(reference: String, phone: okhttp3.RequestBody, receipt: okhttp3.MultipartBody.Part): NetworkResult<PaymentReceiptResponseDto> =
            NetworkResult.Success(PaymentReceiptResponseDto(1, "pending"))
    }
}
