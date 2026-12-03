package com.example.homedelivery.features.order

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.homedelivery.core.network.NetworkError
import com.example.homedelivery.core.network.NetworkResult
import com.example.homedelivery.core.network.customerMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex

data class GuestOrderLookupForm(
    val publicReference: String = "",
    val phone: String = "",
    val error: String? = null,
)

sealed interface GuestOrderLookupState {
    data object Idle : GuestOrderLookupState
    data object Loading : GuestOrderLookupState
    data class Success(val order: OrderResponseDto) : GuestOrderLookupState
    data class RefreshFailure(val order: OrderResponseDto, val message: String) : GuestOrderLookupState
    data class Failure(val message: String, val notFound: Boolean = false) : GuestOrderLookupState
}

class GuestOrderLookupViewModel(private val repository: GuestOrderRepository) : ViewModel() {
    fun receiptRepository(): GuestOrderRepository = repository
    private val _form = MutableStateFlow(GuestOrderLookupForm())
    val form: StateFlow<GuestOrderLookupForm> = _form.asStateFlow()
    private val _state = MutableStateFlow<GuestOrderLookupState>(GuestOrderLookupState.Idle)
    val state: StateFlow<GuestOrderLookupState> = _state.asStateFlow()
    private val lookupMutex = Mutex()
    private var lastRequest: GuestOrderLookupRequestDto? = null

    fun updateReference(value: String) = _form.update { it.copy(publicReference = value, error = null) }
    fun updatePhone(value: String) = _form.update { it.copy(phone = value, error = null) }

    fun lookup() {
        if (!lookupMutex.tryLock()) return
        viewModelScope.launch {
            try {
                val reference = _form.value.publicReference.trim()
                val phone = _form.value.phone.trim()
                if (reference.isBlank() || phone.isBlank()) {
                    _form.update { it.copy(error = "Enter both the order reference and phone number.") }
                    return@launch
                }
                _state.value = GuestOrderLookupState.Loading
                val request = GuestOrderLookupRequestDto(reference, phone)
                lastRequest = request
                when (val result = repository.lookupOrder(request)) {
                    is NetworkResult.Success -> {
                        _state.value = GuestOrderLookupState.Success(result.value)
                        clearSensitiveInputs()
                    }
                    is NetworkResult.Failure -> {
                        _state.value = result.error.toLookupState()
                        clearSensitiveInputs()
                    }
                }
            } finally {
                lookupMutex.unlock()
            }
        }
    }

    fun reset() {
        lastRequest = null
        clearSensitiveInputs()
        _state.value = GuestOrderLookupState.Idle
    }

    fun refresh() {
        if (!lookupMutex.tryLock()) return
        viewModelScope.launch {
            try {
                val request = lastRequest ?: return@launch
                val existingOrder = when (val current = _state.value) {
                    is GuestOrderLookupState.Success -> current.order
                    is GuestOrderLookupState.RefreshFailure -> current.order
                    else -> null
                }
                if (existingOrder == null) return@launch
                _state.value = GuestOrderLookupState.Loading
                when (val result = repository.lookupOrder(request)) {
                    is NetworkResult.Success -> _state.value = GuestOrderLookupState.Success(result.value)
                    is NetworkResult.Failure -> _state.value = GuestOrderLookupState.RefreshFailure(existingOrder, result.error.customerMessage())
                }
            } finally {
                lookupMutex.unlock()
            }
        }
    }

    fun uploadReceipt(file: ReceiptFileInfo, uploader: ReceiptUploadViewModel) {
        val request = lastRequest ?: return
        uploader.upload(request.publicReference, request.phone, file, onRefreshOrder = ::refresh)
    }

    fun acceptPaymentRefresh(order: OrderResponseDto) {
        when (_state.value) {
            is GuestOrderLookupState.Success, is GuestOrderLookupState.RefreshFailure -> {
                _state.value = GuestOrderLookupState.Success(order)
            }
            else -> Unit
        }
    }

    private fun clearSensitiveInputs() { _form.value = GuestOrderLookupForm() }

    companion object {
        fun factory(repository: GuestOrderRepository): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = GuestOrderLookupViewModel(repository) as T
        }
    }
}

private fun NetworkError.toLookupState(): GuestOrderLookupState = when (this) {
    is NetworkError.Http -> if (statusCode == 404 || code == "order_not_found") {
        GuestOrderLookupState.Failure("No order matched that reference and phone number.", notFound = true)
    } else GuestOrderLookupState.Failure(customerMessage())
    else -> GuestOrderLookupState.Failure(customerMessage())
}
