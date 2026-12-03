package com.example.homedelivery.core.network

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ApiClientTest {
    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun healthResponseIsDeserialized() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(200).setBody("{\"status\":\"ok\"}"))

        val service = NetworkModule.createApiService(server.url("api/v1/").toString(), false)
        val result = safeApiCall(NetworkModule.json()) { service.health() }

        assertEquals(NetworkResult.Success(HealthResponse("ok")), result)
        assertEquals("/api/v1/health/", server.takeRequest().path)
    }

    @Test
    fun backendErrorMapsToMachineReadableHttpError() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(400).setBody("{\"error\":{\"code\":\"request_error\",\"detail\":\"Invalid request\"}}"))

        val service = NetworkModule.createApiService(server.url("api/v1/").toString(), false)
        val result = safeApiCall(NetworkModule.json()) { service.health() }

        assertTrue(result is NetworkResult.Failure)
        val error = (result as NetworkResult.Failure).error as NetworkError.Http
        assertEquals(400, error.statusCode)
        assertEquals("request_error", error.code)
        assertEquals("Invalid request", error.detail)
    }

    @Test
    fun unknownFieldsAreIgnored() = runBlocking {
        server.enqueue(MockResponse().setBody("{\"status\":\"ok\",\"future_field\":true}"))

        val service = NetworkModule.createApiService(server.url("api/v1/").toString(), false)
        val result = safeApiCall(NetworkModule.json()) { service.health() }

        assertEquals(NetworkResult.Success(HealthResponse("ok")), result)
    }
}
