package com.example.homedelivery.core.network

import com.example.homedelivery.core.config.AppConfig
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class NetworkFoundationTest {
    private val json = NetworkModule.json()
    private lateinit var server: MockWebServer

    @Before
    fun setUp() { server = MockWebServer().also { it.start() } }

    @After
    fun tearDown() { server.shutdown() }

    @Test
    fun jsonIgnoresUnknownFieldsAndParsesHealth() {
        val response = json.decodeFromString<HealthResponse>("{\"status\":\"ok\",\"future\":true}")
        assertEquals("ok", response.status)
    }

    @Test
    fun configurationRequiresRetrofitTrailingSlashAndHttpsInRelease() {
        assertTrue(runCatching { AppConfig("https://api.example.com/api/v1/", false).validate() }.isSuccess)
        assertTrue(runCatching { AppConfig("http://api.example.com/api/v1/", false).validate() }.isFailure)
        assertTrue(runCatching { AppConfig("https://api.example.com/api/v1", false).validate() }.isFailure)
    }

    @Test
    fun successfulHealthResponseIsTyped() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(200).setBody("{\"status\":\"ok\"}"))
        val client = NetworkModule.create(AppConfig(server.url("/api/v1/").toString(), true))

        val result = safeApiCall(client.json) { client.api.health() }

        assertEquals(NetworkResult.Success(HealthResponse("ok")), result)
        assertEquals("/api/v1/health/", server.takeRequest().path)
        assertFalse(client.httpClient.retryOnConnectionFailure)
    }

    @Test
    fun apiErrorPreservesBackendCodeAndDetail() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(404).setBody("{\"error\":{\"code\":\"missing\",\"detail\":\"Not found\"}}"))
        val client = NetworkModule.create(AppConfig(server.url("/api/v1/").toString(), true))

        val result = safeApiCall(client.json) { client.api.health() }

        assertEquals(
            NetworkResult.Failure(NetworkError.Http(404, "missing", "Not found")),
            result,
        )
    }

    @Test
    fun timeoutIsMappedWithoutExposingStackTrace() {
        assertEquals(NetworkError.Timeout, NetworkErrorMapper.fromThrowable(SocketTimeoutException("secret detail"), json))
    }

    @Test
    fun statusMessagesAreCustomerSafeAndRetainMachineCode() {
        val statuses = mapOf(
            400 to "Some information was not accepted. Check it and try again.",
            401 to "This request could not be authorized. Try again.",
            403 to "You do not have permission to complete this request.",
            404 to "The requested information is not available.",
            429 to "Too many requests. Wait a moment and try again.",
            503 to "The service is temporarily unavailable. Try again later.",
        )
        statuses.forEach { (status, expected) ->
            val error = NetworkError.Http(status, "internal_code", "secret database detail")
            assertEquals("internal_code", error.code)
            assertEquals("secret database detail", error.detail)
            assertEquals(expected, error.customerMessage())
            assertFalse(error.customerMessage().contains("secret"))
        }
    }

    @Test
    fun malformedErrorPayloadKeepsHttpFailureWithoutLeakingBody() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(500).setBody("{\"traceback\":\"private server detail\"}"))
        val client = NetworkModule.create(AppConfig(server.url("/api/v1/").toString(), true))

        val result = safeApiCall(client.json) { client.api.health() }

        val error = (result as NetworkResult.Failure).error as NetworkError.Http
        assertEquals(500, error.statusCode)
        assertEquals(null, error.code)
        assertEquals(null, error.detail)
        assertFalse(error.customerMessage().contains("private server detail"))
    }

    @Test
    fun malformedSuccessfulPayloadIsSerializationFailure() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(200).setBody("not-json"))
        val client = NetworkModule.create(AppConfig(server.url("/api/v1/").toString(), true))

        val result = safeApiCall(client.json) { client.api.health() }

        val error = (result as NetworkResult.Failure).error
        assertTrue(error is NetworkError.Serialization)
        assertEquals(
            "The service returned an unexpected response. Try again later.",
            error.customerMessage(),
        )
    }

    @Test
    fun safeApiCallPropagatesCancellation() = runBlocking {
        val cancellation = CancellationException("cancelled")
        val caught = runCatching {
            safeApiCall(json) { throw cancellation }
        }.exceptionOrNull()
        assertTrue(caught === cancellation)
    }

    @Test
    fun dnsFailureIsClassifiedAsNoNetwork() {
        assertEquals(NetworkError.NoNetwork, NetworkErrorMapper.fromThrowable(UnknownHostException("offline"), json))
    }
}
