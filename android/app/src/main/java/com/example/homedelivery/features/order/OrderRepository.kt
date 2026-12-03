package com.example.homedelivery.features.order

import com.example.homedelivery.core.network.DeliveryApi
import com.example.homedelivery.core.network.NetworkResult
import com.example.homedelivery.core.network.safeApiCall
import kotlinx.serialization.json.Json
import okhttp3.MultipartBody
import okhttp3.RequestBody

interface OrderRepository {
    suspend fun createOrder(request: OrderRequestDto): NetworkResult<OrderResponseDto>
}

interface GuestOrderRepository {
    suspend fun lookupOrder(request: GuestOrderLookupRequestDto): NetworkResult<OrderResponseDto>
    suspend fun uploadReceipt(reference: String, phone: RequestBody, receipt: MultipartBody.Part): NetworkResult<PaymentReceiptResponseDto>
}

class OrderRepositoryImpl(private val api: DeliveryApi, private val json: Json) : OrderRepository, GuestOrderRepository {
    override suspend fun createOrder(request: OrderRequestDto): NetworkResult<OrderResponseDto> =
        safeApiCall(json) { api.checkout(request) }

    override suspend fun lookupOrder(request: GuestOrderLookupRequestDto): NetworkResult<OrderResponseDto> =
        safeApiCall(json) { api.guestOrderLookup(request) }

    override suspend fun uploadReceipt(reference: String, phone: RequestBody, receipt: MultipartBody.Part): NetworkResult<PaymentReceiptResponseDto> =
        safeApiCall(json) { api.uploadPaymentReceipt(reference, phone, receipt) }
}
