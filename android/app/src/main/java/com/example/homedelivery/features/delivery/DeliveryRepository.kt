package com.example.homedelivery.features.delivery

import com.example.homedelivery.core.network.DeliveryApi
import com.example.homedelivery.core.network.NetworkResult
import com.example.homedelivery.core.network.safeApiCall
import kotlinx.serialization.json.Json

interface DeliveryRepository {
    suspend fun loadZones(): NetworkResult<List<DeliveryZoneDto>>
    suspend fun loadSlots(): NetworkResult<List<DeliverySlotDto>>
}

class DeliveryRepositoryImpl(private val api: DeliveryApi, private val json: Json) : DeliveryRepository {
    override suspend fun loadZones() = safeApiCall(json) { api.deliveryZones() }
    override suspend fun loadSlots() = safeApiCall(json) { api.deliverySlots() }
}
