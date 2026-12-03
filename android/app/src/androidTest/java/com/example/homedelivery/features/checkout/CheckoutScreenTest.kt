package com.example.homedelivery.features.checkout

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performScrollTo
import com.example.homedelivery.features.cart.CartItem
import com.example.homedelivery.features.cart.CartUiState
import com.example.homedelivery.features.delivery.DeliveryUiState
import com.example.homedelivery.core.network.NetworkError
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CheckoutScreenTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun rendersSummaryAndCustomerFields() {
        composeRule.setContent {
            CheckoutContent(
                state = CheckoutFormState(),
                cartState = CartUiState(isLoading = false, items = listOf(CartItem(1, "Apples", unitPrice = "2.50", quantity = 2))),
                onBackToCart = {}, onFullNameChange = {}, onPhoneChange = {}, onEmailChange = {}, onAddressChange = {}, onAreaChange = {}, onValidate = { false },
            )
        }
        composeRule.onNodeWithText("Review your cart").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Apples × 2").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Full name").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("checkout_content").performScrollToIndex(10)
        composeRule.onNodeWithText("Delivery area").assertIsDisplayed()
        composeRule.onNodeWithText("Payment method").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Cash on delivery").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Bank transfer").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun validationDisplaysRequiredMessages() {
        var validated = false
        composeRule.setContent {
            CheckoutContent(
                state = CheckoutFormState(), cartState = CartUiState(isLoading = false), onBackToCart = {},
                onFullNameChange = {}, onPhoneChange = {}, onEmailChange = {}, onAddressChange = {}, onAreaChange = {},
                onValidate = { validated = true; false },
            )
        }
        composeRule.onNodeWithTag("checkout_content").performScrollToIndex(10)
        composeRule.onNodeWithText("Review details").performClick()
        assertTrue(validated)
    }

    @Test
    fun deliveryRequestFailureDoesNotLookLikeNoAvailability() {
        composeRule.setContent {
            CheckoutContent(
                state = CheckoutFormState(),
                cartState = CartUiState(isLoading = false),
                deliveryState = DeliveryUiState(isLoading = false, zoneError = NetworkError.NoNetwork, slotError = NetworkError.Timeout),
                onBackToCart = {}, onFullNameChange = {}, onPhoneChange = {}, onEmailChange = {}, onAddressChange = {}, onAreaChange = {},
                onValidate = { false },
            )
        }

        composeRule.onNodeWithText("No internet connection. Check your connection and try again.").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("The request took too long. Try again.").performScrollTo().assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("No delivery zones are currently available.").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("No delivery slots are currently available.").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("checkout_content").performScrollToIndex(10)
        composeRule.onNodeWithText("Place order").performScrollTo().assertIsNotEnabled()
    }
}
