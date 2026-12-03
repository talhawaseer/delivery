package com.example.homedelivery.features.checkout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class CheckoutFormState(
    val fullName: String = "",
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    val area: String = "",
    val paymentMethod: PaymentMethod? = null,
    val errors: Map<CheckoutField, String> = emptyMap(),
    val message: String? = null,
)

enum class CheckoutField { FullName, Phone, Email, Address, Area, PaymentMethod }

class CheckoutViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(CheckoutFormState())
    val uiState: StateFlow<CheckoutFormState> = _uiState.asStateFlow()

    fun updateFullName(value: String) = update { it.copy(fullName = value, message = null) }
    fun updatePhone(value: String) = update { it.copy(phone = value, message = null) }
    fun updateEmail(value: String) = update { it.copy(email = value, message = null) }
    fun updateAddress(value: String) = update { it.copy(address = value, message = null) }
    fun updateArea(value: String) = update { it.copy(area = value, message = null) }
    fun selectPaymentMethod(value: PaymentMethod) = update { it.copy(paymentMethod = value, message = null) }

    /** Validates only fields required by the actual guest checkout serializer. */
    fun validate(): Boolean {
        val state = _uiState.value
        val errors = buildMap {
            if (state.fullName.isBlank()) put(CheckoutField.FullName, "Name is required")
            if (state.phone.isBlank()) put(CheckoutField.Phone, "Phone number is required")
            if (state.email.isNotBlank() && !EMAIL_PATTERN.matches(state.email.trim())) {
                put(CheckoutField.Email, "Enter a valid email address")
            }
            if (state.address.isBlank()) put(CheckoutField.Address, "Delivery address is required")
            if (state.area.isBlank()) put(CheckoutField.Area, "Delivery area is required")
            if (state.paymentMethod == null) put(CheckoutField.PaymentMethod, "Select a payment method")
        }
        _uiState.update { it.copy(errors = errors, message = if (errors.isEmpty()) "Details are ready for the next checkout step." else null) }
        return errors.isEmpty()
    }

    private fun update(transform: (CheckoutFormState) -> CheckoutFormState) = _uiState.update(transform)

    companion object {
        private val EMAIL_PATTERN = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

        fun factory(): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = CheckoutViewModel() as T
        }
    }
}
