package com.example.homedelivery.core.network

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.homedelivery.BuildConfig
import com.example.homedelivery.core.config.AppConfig
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** Requires a running local backend and adb reverse tcp:8000 tcp:8000. */
@RunWith(AndroidJUnit4::class)
class HealthApiInstrumentedTest {
    @Test
    fun backendHealthEndpointIsReachable() = runBlocking {
        val client = NetworkModule.create(AppConfig(BuildConfig.API_BASE_URL, BuildConfig.DEBUG))
        val result = safeApiCall(client.json) { client.api.health() }

        assertEquals(NetworkResult.Success(HealthResponse("ok")), result)
    }
}
