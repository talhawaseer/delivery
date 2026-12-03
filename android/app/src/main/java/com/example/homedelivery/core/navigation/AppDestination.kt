package com.example.homedelivery.core.navigation

sealed class AppDestination(val route: String) {
    data object Home : AppDestination("home")
    data object About : AppDestination("about")
    data object Cart : AppDestination("cart")
    data object Checkout : AppDestination("checkout")
    data object OrderConfirmation : AppDestination("order-confirmation")
    data object GuestOrderLookup : AppDestination("guest-order-lookup")
    data object CustomerAuth : AppDestination("customer-account")
    data object ProductDetails : AppDestination("product/{productId}") {
        fun createRoute(productId: Int) = "product/$productId"
    }
}
