package com.example.homedelivery.features.order

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.homedelivery.core.network.NetworkError
import com.example.homedelivery.core.network.NetworkResult
import com.example.homedelivery.core.network.customerMessage
import java.io.InputStream
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink

data class ReceiptFileInfo(val displayName: String, val mimeType: String, val sizeBytes: Long, val open: () -> InputStream?)
sealed interface ReceiptUploadState {
    data object Ready : ReceiptUploadState
    data object Uploading : ReceiptUploadState
    data class Success(val receiptState: String, val paymentState: String? = null) : ReceiptUploadState
    data class Failure(val message: String, val uncertain: Boolean = false) : ReceiptUploadState
}

class ReceiptUploadViewModel(private val repository: GuestOrderRepository) : ViewModel() {
    private val _state = MutableStateFlow<ReceiptUploadState>(ReceiptUploadState.Ready)
    val state: StateFlow<ReceiptUploadState> = _state.asStateFlow()
    private val mutex = Mutex()

    fun upload(reference: String, phone: String, file: ReceiptFileInfo, onRefreshOrder: () -> Unit) {
        if (!mutex.tryLock()) return
        viewModelScope.launch {
            try {
                if (_state.value is ReceiptUploadState.Uploading) return@launch
                val ext = file.displayName.substringAfterLast('.', "").lowercase()
                if (ext !in setOf("jpg", "jpeg", "png", "pdf") || file.sizeBytes <= 0 || file.sizeBytes > MAX_BYTES) {
                    _state.value = ReceiptUploadState.Failure("Choose a JPG, JPEG, PNG or PDF receipt smaller than 5 MB.")
                    return@launch
                }
                _state.value = ReceiptUploadState.Uploading
                val requestBody = StreamingUriRequestBody(file.mimeType, file.sizeBytes, file.open)
                val part = MultipartBody.Part.createFormData("receipt", file.displayName, requestBody)
                when (val result = repository.uploadReceipt(reference, phone.toRequestBody("text/plain".toMediaType()), part)) {
                    is NetworkResult.Success -> {
                        onRefreshOrder()
                        _state.value = ReceiptUploadState.Success(result.value.state)
                    }
                    is NetworkResult.Failure -> _state.value = result.error.toReceiptFailure()
                }
            } finally {
                mutex.unlock()
            }
        }
    }

    fun updatePaymentState(value: String) {
        val current = _state.value
        if (current is ReceiptUploadState.Success) _state.value = current.copy(paymentState = value)
    }

    companion object {
        const val MAX_BYTES = 5L * 1024 * 1024
        fun factory(repository: GuestOrderRepository): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = ReceiptUploadViewModel(repository) as T
        }
    }
}

private class StreamingUriRequestBody(
    private val type: String,
    private val length: Long,
    private val openStream: () -> InputStream?,
) : RequestBody() {
    override fun contentType() = type.toMediaType()
    override fun contentLength() = length
    override fun writeTo(sink: BufferedSink) {
        val input = openStream() ?: throw java.io.IOException("Selected receipt is no longer accessible")
        input.use { stream ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            var copied = 0L
            while (true) {
                val read = stream.read(buffer)
                if (read < 0) break
                copied += read
                if (copied > ReceiptUploadViewModel.MAX_BYTES) throw java.io.IOException("Receipt exceeds 5 MB")
                sink.write(buffer, 0, read)
            }
            if (copied != length) throw java.io.IOException("Selected receipt changed while uploading")
        }
    }
}

private fun NetworkError.toReceiptFailure() = when (this) {
    NetworkError.NoNetwork, NetworkError.ConnectionFailure, NetworkError.Timeout -> ReceiptUploadState.Failure("We could not confirm whether the receipt upload completed. It will not be retried automatically. Refresh the order before trying again.", uncertain = true)
    is NetworkError.Http -> ReceiptUploadState.Failure(when (statusCode) {
        400, 422 -> customerMessage()
        403 -> "You are not authorized to upload a receipt for this order."
        404 -> "Order not found or the phone number did not match."
        408, 409 -> "We could not confirm whether the receipt upload completed. It will not be retried automatically. Refresh the order before trying again."
        in 500..599 -> "The receipt upload outcome could not be confirmed. It will not be retried automatically. Refresh the order before trying again."
        else -> customerMessage()
    }, uncertain = statusCode == 408 || statusCode == 409 || statusCode >= 500)
    is NetworkError.Serialization, is NetworkError.Unexpected -> ReceiptUploadState.Failure("We could not confirm the upload response. It will not be retried automatically. Refresh the order before trying again.", uncertain = true)
}
