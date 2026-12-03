package com.example.homedelivery.features.catalogue

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.homedelivery.core.network.NetworkError
import com.example.homedelivery.features.catalogue.data.CategoryDto
import com.example.homedelivery.features.catalogue.data.ProductDto
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CatalogueScreenTest {
    @get:Rule val composeRule = createComposeRule()

    private val state = CatalogueUiState(
        isLoading = false,
        categories = listOf(CategoryDto(1, "Groceries", "groceries", "grocery"), CategoryDto(2, "Food", "food", "food")),
        products = listOf(ProductDto(1, "Rice", "", "250.00", "", 1, "Groceries", "groceries", "grocery")),
    )

    @Test
    fun rendersCategoryAndProduct() {
        composeRule.setContent { CatalogueContent(state, {}, {}, {}) }
        composeRule.onNodeWithText("Groceries").assertIsDisplayed()
        composeRule.onNodeWithText("Rice").assertIsDisplayed()
        composeRule.onNodeWithText("PKR 250.00").assertIsDisplayed()
    }

    @Test
    fun categorySelectionCallsBack() {
        var selected: String? = null
        composeRule.setContent { CatalogueContent(state, {}, { selected = it }, {}) }

        composeRule.onNodeWithText("Food").performClick()

        assertTrue(selected == "food")
    }

    @Test
    fun errorStateOffersRetry() {
        var retried = false
        composeRule.setContent {
            CatalogueContent(state.copy(categories = emptyList(), products = emptyList(), error = NetworkError.Timeout), { retried = true }, {}, {})
        }

        composeRule.onNodeWithText("Retry").performClick()

        assertTrue(retried)
    }

    @Test
    fun failedProductRequestDoesNotRenderAProductEmptyState() {
        composeRule.setContent {
            CatalogueContent(
                state.copy(products = emptyList(), error = NetworkError.Timeout, productsError = NetworkError.Timeout),
                {}, {}, {},
            )
        }

        assertTrue(composeRule.onAllNodesWithText("No products are available in this category.").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithText("The request took too long. Try again.").assertIsDisplayed()
    }
}
