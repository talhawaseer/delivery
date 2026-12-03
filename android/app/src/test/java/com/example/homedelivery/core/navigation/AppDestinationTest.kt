package com.example.homedelivery.core.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class AppDestinationTest {
    @Test
    fun destinationsHaveStableRoutes() {
        assertEquals("home", AppDestination.Home.route)
        assertEquals("about", AppDestination.About.route)
        assertEquals("cart", AppDestination.Cart.route)
        assertEquals("customer-account", AppDestination.CustomerAuth.route)
        assertEquals("product/{productId}", AppDestination.ProductDetails.route)
        assertEquals("product/7", AppDestination.ProductDetails.createRoute(7))
    }
}
