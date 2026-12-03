package com.example.homedelivery.core.network

import java.net.ConnectException
import java.net.UnknownHostException
import java.util.concurrent.TimeoutException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.ResponseBody
import retrofit2.HttpException
import retrofit2.Response

object NetworkErrorMapper {
    fun fromThrowable(throwable: Throwable, json: Json): NetworkError = when (throwable) {
        is HttpException -> throwable.response()?.let { fromResponse(it, json) }
            ?: NetworkError.Unexpected(throwable.message)
        is UnknownHostException -> NetworkError.NoNetwork
        is java.net.SocketTimeoutException, is TimeoutException -> NetworkError.Timeout
        is ConnectException -> NetworkError.ConnectionFailure
        is SerializationException -> NetworkError.Serialization(throwable.message)
        is java.io.IOException -> NetworkError.ConnectionFailure
        else -> NetworkError.Unexpected(throwable.message)
    }

    fun fromResponse(response: Response<*>?, json: Json): NetworkError {
        if (response == null) return NetworkError.Unexpected("Missing HTTP response")
        val payload = response.errorBody()?.parseApiError(json)
        return NetworkError.Http(response.code(), payload?.code, payload?.detail?.asDetail())
    }

    private fun ResponseBody.parseApiError(json: Json): ApiErrorPayload? = runCatching {
        json.decodeFromString<ApiErrorEnvelope>(string()).error
    }.getOrNull()

    private fun kotlinx.serialization.json.JsonElement.asDetail(): String =
        if (this is JsonPrimitive && isString) content else toString()
}

suspend fun <T> safeApiCall(json: Json, block: suspend () -> T): NetworkResult<T> = try {
    NetworkResult.Success(block())
} catch (exception: Exception) {
    if (exception is CancellationException) throw exception
    NetworkResult.Failure(NetworkErrorMapper.fromThrowable(exception, json))
}
