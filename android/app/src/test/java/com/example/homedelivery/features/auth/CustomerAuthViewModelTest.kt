package com.example.homedelivery.features.auth

import com.example.homedelivery.core.network.CustomerIdentityDto
import com.example.homedelivery.core.network.CustomerSessionResponseDto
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
class CustomerAuthViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun restoresAnExistingSession() = runTest {
        val customer = CustomerIdentityDto(7, "customer@example.test")
        val viewModel = CustomerAuthViewModel(FakeAuthRepository(restore = NetworkResult.Success(CustomerSessionResponseDto(true, customer))))
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(CustomerSessionState.SignedIn(customer), viewModel.uiState.value.session)
    }

    @Test
    fun expiredSessionMovesToSignedOutAndClearsStatus() = runTest {
        val repository = FakeAuthRepository(restore = NetworkResult.Success(CustomerSessionResponseDto(false)))
        val viewModel = CustomerAuthViewModel(repository)
        dispatcher.scheduler.advanceUntilIdle()
        viewModel.login("customer@example.test", "wrong")
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(CustomerSessionState.SignedOut, viewModel.uiState.value.session)
        assertEquals("Email or password is incorrect.", viewModel.uiState.value.error)
    }

    @Test
    fun failedLogoutDoesNotClaimTheCustomerIsSignedOut() = runTest {
        val customer = CustomerIdentityDto(7, "customer@example.test")
        val repository = FakeAuthRepository(
            restore = NetworkResult.Success(CustomerSessionResponseDto(true, customer)),
            logout = NetworkResult.Failure(NetworkError.ConnectionFailure),
        )
        val viewModel = CustomerAuthViewModel(repository)
        dispatcher.scheduler.advanceUntilIdle()
        viewModel.logout()
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(CustomerSessionState.SignedIn(customer), viewModel.uiState.value.session)
        assertTrue(viewModel.uiState.value.error.orEmpty().contains("connect"))
    }

    @Test
    fun successfulRegistrationLeavesUserSignedOutUntilLogin() = runTest {
        val repository = FakeAuthRepository(register = NetworkResult.Success(CustomerIdentityDto(8, "new@example.test")))
        val viewModel = CustomerAuthViewModel(repository)
        dispatcher.scheduler.advanceUntilIdle()
        viewModel.register("new@example.test", "synthetic-password")
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(CustomerSessionState.SignedOut, viewModel.uiState.value.session)
        assertTrue(viewModel.uiState.value.message.orEmpty().contains("Sign in"))
    }

    @Test
    fun foregroundRefreshDetectsExpiredSession() = runTest {
        val customer = CustomerIdentityDto(7, "customer@example.test")
        val repository = FakeAuthRepository(
            restore = NetworkResult.Success(CustomerSessionResponseDto(true, customer)),
            refresh = NetworkResult.Success(CustomerSessionResponseDto(false)),
        )
        val viewModel = CustomerAuthViewModel(repository)
        dispatcher.scheduler.advanceUntilIdle()
        viewModel.onForeground()
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(CustomerSessionState.SessionExpired, viewModel.uiState.value.session)
    }

    @Test
    fun foregroundRetriesSessionRestoreAfterTemporaryNetworkFailure() = runTest {
        val customer = CustomerIdentityDto(7, "customer@example.test")
        val repository = FakeAuthRepository(
            restore = NetworkResult.Failure(NetworkError.ConnectionFailure),
            refresh = NetworkResult.Success(CustomerSessionResponseDto(true, customer)),
        )
        val viewModel = CustomerAuthViewModel(repository)
        dispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.session is CustomerSessionState.Unavailable)

        viewModel.onForeground()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(CustomerSessionState.SignedIn(customer), viewModel.uiState.value.session)
    }

    private class FakeAuthRepository(
        private val restore: NetworkResult<CustomerSessionResponseDto> = NetworkResult.Success(CustomerSessionResponseDto(false)),
        private val register: NetworkResult<CustomerIdentityDto> = NetworkResult.Success(CustomerIdentityDto(8, "new@example.test")),
        private val login: NetworkResult<CustomerIdentityDto> = NetworkResult.Failure(NetworkError.Http(401, "invalid_credentials")),
        private val logout: NetworkResult<Unit> = NetworkResult.Success(Unit),
        private val refresh: NetworkResult<CustomerSessionResponseDto> = restore,
    ) : CustomerAuthRepository {
        private var restoreCalls = 0
        override suspend fun restoreSession(): NetworkResult<CustomerSessionResponseDto> =
            if (restoreCalls++ == 0) restore else refresh
        override suspend fun register(email: String, password: String) = register
        override suspend fun login(email: String, password: String) = login
        override suspend fun logout() = logout
    }
}
