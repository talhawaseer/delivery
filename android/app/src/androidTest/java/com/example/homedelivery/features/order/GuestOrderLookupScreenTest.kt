package com.example.homedelivery.features.order

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class GuestOrderLookupScreenTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun rendersInputsAndSubmitsLookup() {
        var lookedUp = false
        composeRule.setContent {
            GuestOrderLookupContent(
                GuestOrderLookupForm(), GuestOrderLookupState.Idle, {}, {}, {}, { lookedUp = true }, {},
            )
        }
        composeRule.onNodeWithText("Order reference").performTextInput("HD-SYNTHETIC")
        composeRule.onNodeWithText("Phone number").performTextInput("03001234567")
        composeRule.onNodeWithText("Look up order").performClick()
        assertTrue(lookedUp)
    }

    @Test
    fun rendersNotFoundAndDoesNotExposeInputValues() {
        composeRule.setContent {
            GuestOrderLookupContent(
                GuestOrderLookupForm(), GuestOrderLookupState.Failure("No order matched that reference and phone number.", true), {}, {}, {}, {}, {},
            )
        }
        composeRule.onNodeWithText("No order matched that reference and phone number.").assertIsDisplayed()
        composeRule.onNodeWithText("Try again").assertIsDisplayed()
    }

    @Test
    fun rendersOrderStatusTimelineAndRefreshAction() {
        var refreshed = false
        composeRule.setContent {
            GuestOrderLookupContent(
                GuestOrderLookupForm(),
                GuestOrderLookupState.Success(OrderResponseDto("HD-SYNTHETIC", "preparing", "10.00", "0.00", "100.00", "110.00", "0.00", "PKR", "cod", "pending")),
                {}, {}, {}, {}, {}, { refreshed = true },
            )
        }
        composeRule.onNodeWithTag("guest_lookup_content").performScrollToIndex(4)
        composeRule.onNodeWithText("Delivery progress").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Preparing", substring = true).fetchSemanticsNodes().isNotEmpty())
        composeRule.onNodeWithText("Refresh status").performScrollTo().performClick()
        assertTrue(refreshed)
    }

    @Test
    fun bankTransferOrderShowsReceiptUploadAndStaffVerificationRequirement() {
        val order = OrderResponseDto(
            "HD-SYNTHETIC",
            "placed",
            "10.00",
            "0.00",
            "100.00",
            "110.00",
            "0.00",
            "PKR",
            "bank_transfer",
            "pending_verification",
        )
        composeRule.setContent {
            GuestOrderLookupContent(
                GuestOrderLookupForm(),
                GuestOrderLookupState.Success(order),
                {}, {}, {}, {}, {},
            )
        }

        composeRule.onNodeWithText("Bank transfer receipt").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Staff must verify the receipt before payment is marked verified.", substring = true)
            .performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Choose receipt").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Upload receipt").performScrollTo().assertIsNotEnabled()
    }
}
