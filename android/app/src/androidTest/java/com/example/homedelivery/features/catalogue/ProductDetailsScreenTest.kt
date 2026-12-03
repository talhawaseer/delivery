package com.example.homedelivery.features.catalogue

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.homedelivery.core.network.NetworkError
import com.example.homedelivery.features.catalogue.data.ProductDto
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ProductDetailsScreenTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun rendersProductDetails() {
        composeRule.setContent {
            ProductDetailsContent(
                ProductDetailsUiState(isLoading = false, product = ProductDto(7, "Apples", "Fresh apples", "250.00", "", 2, "Food", "food", "food")),
                onBack = {},
                onRetry = {},
            )
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Apples").assertIsDisplayed()
        composeRule.onNodeWithText("PKR 250.00").assertIsDisplayed()
        composeRule.onNodeWithText("Fresh apples").assertIsDisplayed()
    }

    @Test
    fun notFoundStateOffersRetry() {
        var retried = false
        composeRule.setContent {
            ProductDetailsContent(
                ProductDetailsUiState(isLoading = false, error = NetworkError.Http(404)),
                onBack = {},
                onRetry = { retried = true },
            )
        }

        composeRule.onNodeWithText("Retry").performClick()
        assertTrue(retried)
    }
}
