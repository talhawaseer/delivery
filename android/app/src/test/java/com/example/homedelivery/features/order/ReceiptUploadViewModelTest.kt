package com.example.homedelivery.features.order

import com.example.homedelivery.core.network.NetworkError
import com.example.homedelivery.core.network.NetworkResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.MultipartBody
import okhttp3.RequestBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReceiptUploadViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun duplicateTapWhileUploadIsQueuedMakesOnlyOneRequest() = runTest {
        val repository = FakeGuestRepository(NetworkResult.Success(PaymentReceiptResponseDto(1, "pending")))
        val viewModel = ReceiptUploadViewModel(repository)
        val file = sampleFile()

        viewModel.upload("HD-SYNTHETIC", "03000000000", file) {}
        viewModel.upload("HD-SYNTHETIC", "03000000000", file) {}
        advanceUntilIdle()

        assertEquals(1, repository.uploadCalls)
        assertTrue(viewModel.state.value is ReceiptUploadState.Success)
    }

    @Test
    fun serverFailureIsUncertainAndDoesNotExposeBackendDetail() = runTest {
        val repository = FakeGuestRepository(NetworkResult.Failure(NetworkError.Http(503, "server_error", "internal file path")))
        val viewModel = ReceiptUploadViewModel(repository)

        viewModel.upload("HD-SYNTHETIC", "03000000000", sampleFile()) {}
        advanceUntilIdle()

        val state = viewModel.state.value as ReceiptUploadState.Failure
        assertTrue(state.uncertain)
        assertTrue(state.message.contains("could not be confirmed"))
        assertFalse(state.message.contains("internal file path"))
        assertEquals(1, repository.uploadCalls)
    }

    private fun sampleFile() = ReceiptFileInfo(
        displayName = "synthetic.png",
        mimeType = "image/png",
        sizeBytes = 4,
        open = { java.io.ByteArrayInputStream(byteArrayOf(1, 2, 3, 4)) },
    )

    private class FakeGuestRepository(
        private val uploadResult: NetworkResult<PaymentReceiptResponseDto>,
    ) : GuestOrderRepository {
        var uploadCalls = 0
        override suspend fun lookupOrder(request: GuestOrderLookupRequestDto): NetworkResult<OrderResponseDto> =
            NetworkResult.Failure(NetworkError.Unexpected("not used"))

        override suspend fun uploadReceipt(
            reference: String,
            phone: RequestBody,
            receipt: MultipartBody.Part,
        ): NetworkResult<PaymentReceiptResponseDto> {
            uploadCalls++
            return uploadResult
        }
    }
}
