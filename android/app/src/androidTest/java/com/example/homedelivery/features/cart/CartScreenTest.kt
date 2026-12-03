package com.example.homedelivery.features.cart

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CartScreenTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun rendersEmptyCartAndBrowseAction() {
        var browsed = false
        composeRule.setContent {
            CartContent(CartUiState(isLoading = false), { browsed = true }, {}, {}, {})
        }

        composeRule.onNodeWithText("Your cart is empty").assertIsDisplayed()
        composeRule.onNodeWithText("Browse catalogue").performClick()
        assertEquals(true, browsed)
    }

    @Test
    fun cartRestoreErrorIsNotPresentedAsAnEmptyCart() {
        composeRule.setContent {
            CartContent(CartUiState(isLoading = false, storageError = "Saved data is unavailable."), {}, {}, {}, {})
        }

        composeRule.onNodeWithText("Saved cart data could not be restored").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Your cart is empty").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithText("Retry").assertIsDisplayed()
    }

    @Test
    fun rendersItemAndQuantityControls() {
        val item = CartItem(7, "Apples", unitPrice = "2.50", quantity = 2)
        var increased = false
        var decreased = false
        var removed = false
        composeRule.setContent {
            CartContent(
                CartUiState(isLoading = false, items = listOf(item)),
                {},
                { increased = true },
                { decreased = true },
                { removed = true },
            )
        }

        composeRule.onNodeWithText("Apples").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("PKR 5.00").fetchSemanticsNodes().size >= 2)
        composeRule.onNodeWithText("+").performClick()
        composeRule.onNodeWithText("−").performClick()
        composeRule.onNodeWithText("Remove").performClick()
        assertEquals(true, increased)
        assertEquals(true, decreased)
        assertEquals(true, removed)
    }
}
