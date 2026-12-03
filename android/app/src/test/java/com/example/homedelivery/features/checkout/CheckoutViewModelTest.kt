package com.example.homedelivery.features.checkout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CheckoutViewModelTest {
    @Test
    fun validatesRequiredGuestFieldsAndPreservesInput() {
        val viewModel = CheckoutViewModel()
        viewModel.updateFullName("Demo Customer")
        viewModel.updatePhone("03001234567")
        viewModel.updateAddress("1 Demo Street")
        viewModel.updateArea("Demo Area")
        viewModel.selectPaymentMethod(PaymentMethod.Cod)

        assertTrue(viewModel.validate())
        assertEquals("Demo Customer", viewModel.uiState.value.fullName)
        assertEquals(PaymentMethod.Cod, viewModel.uiState.value.paymentMethod)
        assertTrue(viewModel.uiState.value.errors.isEmpty())
    }

    @Test
    fun reportsMissingFieldsAndInvalidOptionalEmail() {
        val viewModel = CheckoutViewModel()
        viewModel.updateEmail("not-an-email")

        assertFalse(viewModel.validate())
        assertEquals("Name is required", viewModel.uiState.value.errors[CheckoutField.FullName])
        assertEquals("Enter a valid email address", viewModel.uiState.value.errors[CheckoutField.Email])
        assertEquals("Select a payment method", viewModel.uiState.value.errors[CheckoutField.PaymentMethod])
    }
}
