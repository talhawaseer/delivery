package com.example.homedelivery.features.order

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderStatusTest {
    @Test
    fun normalStatusesFollowDocumentedSequence() {
        assertEquals("placed", normalOrderStatuses.first())
        assertEquals("delivered", normalOrderStatuses.last())
        assertTrue(normalOrderStatuses.indexOf("preparing") < normalOrderStatuses.indexOf("delivered"))
    }

    @Test
    fun exceptionStatusesAreNotNormalProgressSteps() {
        assertTrue(exceptionOrderStatuses.contains("rejected"))
        assertTrue("rejected" !in normalOrderStatuses)
        assertEquals("Ready for dispatch", "ready_for_dispatch".statusLabel())
    }
}
