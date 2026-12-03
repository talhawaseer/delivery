package com.example.homedelivery.core.network

sealed interface NetworkResult<out T> {
    data class Success<T>(val value: T) : NetworkResult<T>
    data class Failure(val error: NetworkError) : NetworkResult<Nothing>
}

sealed interface NetworkError {
    data object NoNetwork : NetworkError
    data object ConnectionFailure : NetworkError
    data object Timeout : NetworkError
    data class Http(val statusCode: Int, val code: String? = null, val detail: String? = null) : NetworkError
    data class Serialization(val detail: String?) : NetworkError
    data class Unexpected(val detail: String?) : NetworkError
}

/** Stable, customer-safe copy. Backend details remain on NetworkError for technical handling. */
fun NetworkError.customerMessage(): String = when (this) {
    NetworkError.NoNetwork -> "No internet connection. Check your connection and try again."
    NetworkError.ConnectionFailure -> "We could not connect to the service. Try again."
    NetworkError.Timeout -> "The request took too long. Try again."
    is NetworkError.Http -> when (statusCode) {
        400, 422 -> "Some information was not accepted. Check it and try again."
        401 -> "This request could not be authorized. Try again."
        403 -> "You do not have permission to complete this request."
        404 -> "The requested information is not available."
        408 -> "The request timed out. Refresh the information before trying again."
        409 -> "The information has changed. Refresh and try again."
        429 -> "Too many requests. Wait a moment and try again."
        in 500..599 -> "The service is temporarily unavailable. Try again later."
        else -> "The request could not be completed. Try again."
    }
    is NetworkError.Serialization -> "The service returned an unexpected response. Try again later."
    is NetworkError.Unexpected -> "Something went wrong. Try again later."
}
