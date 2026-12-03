package com.example.homedelivery.features.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.homedelivery.core.network.CustomerIdentityDto
import com.example.homedelivery.core.network.NetworkError
import com.example.homedelivery.core.network.NetworkResult
import com.example.homedelivery.core.network.customerMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface CustomerSessionState {
    data object Checking : CustomerSessionState
    data object SignedOut : CustomerSessionState
    data object SessionExpired : CustomerSessionState
    data class SignedIn(val customer: CustomerIdentityDto) : CustomerSessionState
    data class Unavailable(val message: String) : CustomerSessionState
}

data class CustomerAuthUiState(
    val session: CustomerSessionState = CustomerSessionState.Checking,
    val isWorking: Boolean = false,
    val message: String? = null,
    val error: String? = null,
)

class CustomerAuthViewModel(private val repository: CustomerAuthRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(CustomerAuthUiState())
    val uiState: StateFlow<CustomerAuthUiState> = _uiState.asStateFlow()

    init { refreshSession() }

    fun refreshSession() {
        if (_uiState.value.isWorking) return
        viewModelScope.launch {
            val previous = _uiState.value.session
            _uiState.update { it.copy(session = CustomerSessionState.Checking, isWorking = true, error = null) }
            when (val result = repository.restoreSession()) {
                is NetworkResult.Success -> {
                    val session = result.value
                    _uiState.update {
                        it.copy(
                            session = if (session.authenticated && session.user != null) {
                                CustomerSessionState.SignedIn(session.user)
                            } else if (previous is CustomerSessionState.SignedIn) {
                                CustomerSessionState.SessionExpired
                            } else {
                                CustomerSessionState.SignedOut
                            },
                            isWorking = false,
                        )
                    }
                }
                is NetworkResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            session = if (previous is CustomerSessionState.SignedIn) previous
                            else CustomerSessionState.Unavailable(result.error.customerMessage()),
                            isWorking = false,
                            error = result.error.customerMessage(),
                        )
                    }
                }
            }
        }
    }

    fun onForeground() {
        val session = _uiState.value.session
        if ((session is CustomerSessionState.SignedIn || session is CustomerSessionState.Unavailable) && !_uiState.value.isWorking) {
            refreshSession()
        }
    }

    fun register(email: String, password: String) {
        if (_uiState.value.isWorking) return
        viewModelScope.launch {
            _uiState.update { it.copy(isWorking = true, error = null, message = null) }
            when (val result = repository.register(email, password)) {
                is NetworkResult.Success -> _uiState.update {
                    it.copy(
                        session = CustomerSessionState.SignedOut,
                        isWorking = false,
                        message = "Your account is ready. Sign in to continue.",
                    )
                }
                is NetworkResult.Failure -> _uiState.update {
                    it.copy(isWorking = false, error = failureMessage(result.error, registration = true))
                }
            }
        }
    }

    fun login(email: String, password: String) {
        if (_uiState.value.isWorking) return
        viewModelScope.launch {
            _uiState.update { it.copy(isWorking = true, error = null, message = null) }
            when (val result = repository.login(email, password)) {
                is NetworkResult.Success -> _uiState.update {
                    it.copy(session = CustomerSessionState.SignedIn(result.value), isWorking = false)
                }
                is NetworkResult.Failure -> _uiState.update {
                    it.copy(session = CustomerSessionState.SignedOut, isWorking = false, error = failureMessage(result.error))
                }
            }
        }
    }

    fun logout() {
        if (_uiState.value.isWorking || _uiState.value.session !is CustomerSessionState.SignedIn) return
        viewModelScope.launch {
            _uiState.update { it.copy(isWorking = true, error = null, message = null) }
            when (val result = repository.logout()) {
                is NetworkResult.Success -> _uiState.update {
                    it.copy(session = CustomerSessionState.SignedOut, isWorking = false, message = "You are signed out.")
                }
                is NetworkResult.Failure -> _uiState.update {
                    it.copy(isWorking = false, error = result.error.customerMessage())
                }
            }
        }
    }

    private fun failureMessage(error: NetworkError, registration: Boolean = false): String = when {
        error is NetworkError.Http && error.code == "invalid_credentials" -> "Email or password is incorrect."
        error is NetworkError.Http && error.code == "csrf_failed" -> "Your security token expired. Try again."
        error is NetworkError.Http && error.statusCode == 400 && registration ->
            "Check the email and password. The email may already be registered or the password needs to be stronger."
        error is NetworkError.Http && error.statusCode == 429 -> "Too many attempts. Wait a moment and try again."
        else -> error.customerMessage()
    }

    class Factory(private val repository: CustomerAuthRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(CustomerAuthViewModel::class.java))
            return CustomerAuthViewModel(repository) as T
        }
    }
}
