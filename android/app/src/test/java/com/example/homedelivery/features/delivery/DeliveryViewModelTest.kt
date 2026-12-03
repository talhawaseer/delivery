package com.example.homedelivery.features.delivery

import com.example.homedelivery.core.network.NetworkError
import com.example.homedelivery.core.network.NetworkResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DeliveryViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun loadsActiveZonesAndSlotsAndAllowsSelection() = runTest {
        val repository = FakeDeliveryRepository(
            zones = listOf(DeliveryZoneDto(1, "zone-1", "Zone 1", true)),
            slots = listOf(DeliverySlotDto(2, "2030-01-01", "09:00:00", "11:00:00", true)),
        )
        val viewModel = DeliveryViewModel(repository)
        dispatcher.scheduler.advanceUntilIdle()

        viewModel.selectZone(1)
        viewModel.selectSlot(2)
        assertEquals(1, viewModel.uiState.value.selectedZoneId)
        assertEquals(2, viewModel.uiState.value.selectedSlotId)
        assertEquals("2030-01-01, 09:00–11:00", viewModel.uiState.value.slots.single().displayLabel())
    }

    @Test
    fun selectionIsInvalidatedWhenRefreshNoLongerReturnsIt() = runTest {
        val repository = FakeDeliveryRepository(
            zones = listOf(DeliveryZoneDto(1, "zone-1", "Zone 1", true)),
            slots = emptyList(),
        )
        val viewModel = DeliveryViewModel(repository)
        dispatcher.scheduler.advanceUntilIdle()
        viewModel.selectZone(1)
        repository.zones = emptyList()
        viewModel.refresh()
        dispatcher.scheduler.advanceUntilIdle()
        assertNull(viewModel.uiState.value.selectedZoneId)
    }

    @Test
    fun zoneFailureIsNotRepresentedAsSuccessfulEmptyZones() = runTest {
        val repository = FakeDeliveryRepository(emptyList(), emptyList()).apply {
            zoneResult = NetworkResult.Failure(NetworkError.Http(503, "unavailable"))
        }
        val viewModel = DeliveryViewModel(repository)
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.zones.isEmpty())
        assertEquals(NetworkError.Http(503, "unavailable"), viewModel.uiState.value.zoneError)
        assertEquals(null, viewModel.uiState.value.slotError)
    }

    private class FakeDeliveryRepository(
        var zones: List<DeliveryZoneDto>,
        var slots: List<DeliverySlotDto>,
    ) : DeliveryRepository {
        var zoneResult: NetworkResult<List<DeliveryZoneDto>>? = null
        var slotResult: NetworkResult<List<DeliverySlotDto>>? = null
        override suspend fun loadZones(): NetworkResult<List<DeliveryZoneDto>> = zoneResult ?: NetworkResult.Success(zones)
        override suspend fun loadSlots(): NetworkResult<List<DeliverySlotDto>> = slotResult ?: NetworkResult.Success(slots)
    }
}
