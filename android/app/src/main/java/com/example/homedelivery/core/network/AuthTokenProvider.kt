package com.example.homedelivery.core.network

/** Optional future token source; Task 002 does not implement customer authentication. */
fun interface AuthTokenProvider {
    fun tokenOrNull(): String?
}
