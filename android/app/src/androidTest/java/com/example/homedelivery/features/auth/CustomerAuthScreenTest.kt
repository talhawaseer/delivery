package com.example.homedelivery.features.auth

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class CustomerAuthScreenTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun customerCanSwitchBetweenLoginAndRegistrationForms() {
        val viewModel = CustomerAuthViewModel(FakeCustomerAuthRepository())
        composeRule.setContent { CustomerAuthScreen(viewModel, onBack = {}) }

        composeRule.onNodeWithText("Need an account?").assertIsDisplayed()
        composeRule.onNodeWithText("Register").performClick()
        composeRule.onNodeWithText("Already registered?").assertIsDisplayed()
    }

    private class FakeCustomerAuthRepository : CustomerAuthRepository {
        override suspend fun restoreSession() = com.example.homedelivery.core.network.NetworkResult.Success(
            com.example.homedelivery.core.network.CustomerSessionResponseDto(false),
        )
        override suspend fun register(email: String, password: String) = com.example.homedelivery.core.network.NetworkResult.Success(
            com.example.homedelivery.core.network.CustomerIdentityDto(1, email),
        )
        override suspend fun login(email: String, password: String) = register(email, password)
        override suspend fun logout() = com.example.homedelivery.core.network.NetworkResult.Success(Unit)
    }
}
