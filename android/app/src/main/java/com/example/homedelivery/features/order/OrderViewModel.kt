package com.example.homedelivery.features.order

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.homedelivery.core.network.NetworkError
import com.example.homedelivery.core.network.NetworkResult
import com.example.homedelivery.core.network.customerMessage
import com.example.homedelivery.features.cart.CartItem
import com.example.homedelivery.features.checkout.CheckoutFormState
import com.example.homedelivery.features.delivery.DeliveryUiState
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex

sealed interface OrderSubmissionState {
    data object Ready : OrderSubmissionState
    data object Submitting : OrderSubmissionState
    data class Success(val order: OrderResponseDto) : OrderSubmissionState
    data class Failure(val message: String) : OrderSubmissionState
    data class Uncertain(val message: String) : OrderSubmissionState
}

class OrderViewModel(private val repository: OrderRepository) : ViewModel() {
    private val _state = MutableStateFlow<OrderSubmissionState>(OrderSubmissionState.Ready)
    val state: StateFlow<OrderSubmissionState> = _state.asStateFlow()
    private val submitMutex = Mutex()
    private val idempotencyKey = UUID.randomUUID().toString()

    fun submit(
        form: CheckoutFormState,
        delivery: DeliveryUiState,
        items: List<CartItem>,
        onConfirmed: () -> Unit,
    ) {
        if (!submitMutex.tryLock()) return
        viewModelScope.launch {
            try {
                if (_state.value is OrderSubmissionState.Success) return@launch
                val payment = form.paymentMethod
                val zoneId = delivery.selectedZoneId
                val slotId = delivery.selectedSlotId
                if (items.isEmpty() || payment == null || zoneId == null || slotId == null) {
                    _state.value = OrderSubmissionState.Failure("Complete the cart, delivery selection and payment method before submitting.")
                    return@launch
                }
                _state.value = OrderSubmissionState.Submitting
                val request = OrderRequestDto(
                    items = items.map { OrderRequestItemDto(it.productId, it.quantity) },
                    fullName = form.fullName,
                    phone = form.phone,
                    email = form.email,
                    address = form.address,
                    area = form.area,
                    zoneId = zoneId,
                    slotId = slotId,
                    paymentMethod = payment.wireValue,
                    idempotencyKey = idempotencyKey,
                )
                when (val result = repository.createOrder(request)) {
                    is NetworkResult.Success -> {
                        _state.value = OrderSubmissionState.Success(result.value)
                        onConfirmed()
                    }
                    is NetworkResult.Failure -> _state.value = result.error.toSubmissionState()
                }
            } finally {
                submitMutex.unlock()
            }
        }
    }

    fun resetForNewCheckout() { _state.update { if (it is OrderSubmissionState.Success) OrderSubmissionState.Ready else it } }

    companion object {
        fun factory(repository: OrderRepository): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = OrderViewModel(repository) as T
        }
    }
}

private fun NetworkError.toSubmissionState(): OrderSubmissionState = when (this) {
    NetworkError.NoNetwork, NetworkError.ConnectionFailure, NetworkError.Timeout ->
        OrderSubmissionState.Uncertain("We could not confirm whether the order was submitted. It will not be retried automatically.")
    is NetworkError.Http -> if (statusCode == 408 || statusCode == 409 || statusCode >= 500) {
        OrderSubmissionState.Uncertain("We could not confirm whether the order was submitted. It will not be retried automatically.")
    } else OrderSubmissionState.Failure(customerMessage())
    is NetworkError.Serialization, is NetworkError.Unexpected ->
        OrderSubmissionState.Uncertain("We could not confirm the server response. The order will not be retried automatically.")
}
