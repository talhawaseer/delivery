package com.example.homedelivery.core.network

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class HealthResponse(val status: String)

@Serializable
data class CustomerCredentialsRequestDto(val email: String, val password: String)

@Serializable
data class CustomerIdentityDto(val id: Long, val email: String)

@Serializable
data class CustomerSessionResponseDto(
    val authenticated: Boolean,
    val user: CustomerIdentityDto? = null,
)

@Serializable
data class CsrfBootstrapResponseDto(val csrf_ready: Boolean)

@Serializable
data class CustomerLogoutResponseDto(val logged_out: Boolean)

@Serializable
data class ApiErrorEnvelope(val error: ApiErrorPayload? = null)

@Serializable
data class ApiErrorPayload(val code: String? = null, val detail: JsonElement? = null)
