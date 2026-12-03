package com.example.homedelivery.features.auth

import com.example.homedelivery.core.network.CustomerCredentialsRequestDto
import com.example.homedelivery.core.network.CustomerIdentityDto
import com.example.homedelivery.core.network.CustomerSessionResponseDto
import com.example.homedelivery.core.network.DeliveryApi
import com.example.homedelivery.core.network.NetworkResult
import com.example.homedelivery.core.network.SessionCookieJar
import com.example.homedelivery.core.network.safeApiCall
import kotlinx.serialization.json.Json

interface CustomerAuthRepository {
    suspend fun restoreSession(): NetworkResult<CustomerSessionResponseDto>
    suspend fun register(email: String, password: String): NetworkResult<CustomerIdentityDto>
    suspend fun login(email: String, password: String): NetworkResult<CustomerIdentityDto>
    suspend fun logout(): NetworkResult<Unit>
}

class CustomerAuthRepositoryImpl(
    private val api: DeliveryApi,
    private val json: Json,
    private val sessionCookies: SessionCookieJar,
) : CustomerAuthRepository {
    override suspend fun restoreSession(): NetworkResult<CustomerSessionResponseDto> = safeApiCall(json) {
        api.customerSession().also { session ->
            if (!session.authenticated) sessionCookies.clear()
        }
    }

    override suspend fun register(email: String, password: String): NetworkResult<CustomerIdentityDto> = safeApiCall(json) {
        api.customerCsrf()
        api.registerCustomer(CustomerCredentialsRequestDto(email.trim(), password))
    }

    override suspend fun login(email: String, password: String): NetworkResult<CustomerIdentityDto> = safeApiCall(json) {
        api.customerCsrf()
        api.loginCustomer(CustomerCredentialsRequestDto(email.trim(), password))
    }

    override suspend fun logout(): NetworkResult<Unit> = safeApiCall(json) {
        api.customerCsrf()
        api.logoutCustomer()
        sessionCookies.clear()
    }
}
