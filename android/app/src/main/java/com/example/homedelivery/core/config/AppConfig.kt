package com.example.homedelivery.core.config

import com.example.homedelivery.BuildConfig

data class AppConfig(val apiBaseUrl: String, val isDebug: Boolean) {
    fun validate() {
        require(apiBaseUrl.endsWith('/')) { "API base URL must end with '/' for Retrofit." }
        val scheme = apiBaseUrl.substringBefore("://", missingDelimiterValue = "")
        require(scheme == "http" || scheme == "https") { "API base URL must use HTTP or HTTPS." }
        val localTestUrl = apiBaseUrl.startsWith("http://localhost") || apiBaseUrl.startsWith("http://127.0.0.1")
        require(isDebug || scheme == "https" || localTestUrl) { "Release API base URL must use HTTPS." }
    }
}

fun defaultAppConfig() = AppConfig(BuildConfig.API_BASE_URL, BuildConfig.DEBUG)
