package com.example.homedelivery.features.delivery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.homedelivery.core.network.NetworkError
import com.example.homedelivery.core.network.NetworkResult
import com.example.homedelivery.core.network.customerMessage
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DeliveryUiState(
    val isLoading: Boolean = true,
    val zones: List<DeliveryZoneDto> = emptyList(),
    val slots: List<DeliverySlotDto> = emptyList(),
    val selectedZoneId: Int? = null,
    val selectedSlotId: Int? = null,
    val error: NetworkError? = null,
    val zoneError: NetworkError? = null,
    val slotError: NetworkError? = null,
)

class DeliveryViewModel(private val repository: DeliveryRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(DeliveryUiState())
    val uiState: StateFlow<DeliveryUiState> = _uiState.asStateFlow()

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    zones = emptyList(),
                    slots = emptyList(),
                    selectedZoneId = null,
                    selectedSlotId = null,
                    error = null,
                    zoneError = null,
                    slotError = null,
                )
            }
            val zones = async { repository.loadZones() }
            val slots = async { repository.loadSlots() }
            val zoneResult = zones.await()
            val slotResult = slots.await()
            val zoneValues = (zoneResult as? NetworkResult.Success)?.value.orEmpty().filter { it.isActive }
            val slotValues = (slotResult as? NetworkResult.Success)?.value.orEmpty().filter { it.isActive }
            val zoneError = (zoneResult as? NetworkResult.Failure)?.error
            val slotError = (slotResult as? NetworkResult.Failure)?.error
            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    zones = zoneValues,
                    slots = slotValues,
                    selectedZoneId = state.selectedZoneId?.takeIf { id -> zoneValues.any { it.id == id } },
                    selectedSlotId = state.selectedSlotId?.takeIf { id -> slotValues.any { it.id == id } },
                    error = listOf(zoneResult, slotResult).firstNotNullOfOrNull { (it as? NetworkResult.Failure)?.error },
                    zoneError = zoneError,
                    slotError = slotError,
                )
            }
        }
    }

    fun selectZone(id: Int) = _uiState.update { it.copy(selectedZoneId = id.takeIf { value -> it.zones.any { zone -> zone.id == value } }) }
    fun selectSlot(id: Int) = _uiState.update { it.copy(selectedSlotId = id.takeIf { value -> it.slots.any { slot -> slot.id == value } }) }

    companion object {
        fun factory(repository: DeliveryRepository): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = DeliveryViewModel(repository) as T
        }
    }
}

