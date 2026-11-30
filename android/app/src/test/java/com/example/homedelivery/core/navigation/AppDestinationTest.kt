package com.example.homedelivery.core.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class AppDestinationTest {
    @Test
    fun destinationsHaveStableRoutes() {
        assertEquals("home", AppDestination.Home.route)
        assertEquals("about", AppDestination.About.route)
    }
}
