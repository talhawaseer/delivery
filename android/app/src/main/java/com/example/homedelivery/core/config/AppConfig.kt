package com.example.homedelivery.core.config

import com.example.homedelivery.BuildConfig

data class AppConfig(val apiBaseUrl: String, val isDebug: Boolean)

fun defaultAppConfig() = AppConfig(BuildConfig.API_BASE_URL, BuildConfig.DEBUG)
