package com.example.homedelivery.core.network

import com.example.homedelivery.core.config.AppConfig
import java.util.concurrent.TimeUnit
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import okhttp3.MediaType.Companion.toMediaType

data class NetworkTimeouts(
    val connectSeconds: Long = 15,
    val readSeconds: Long = 30,
    val writeSeconds: Long = 30,
    val callSeconds: Long = 45,
)

private class AuthInterceptor(private val tokenProvider: AuthTokenProvider) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): okhttp3.Response {
        val token = tokenProvider.tokenOrNull()
        val request = chain.request().newBuilder().apply {
            if (!token.isNullOrBlank()) addHeader("Authorization", "Bearer $token")
        }.build()
        return chain.proceed(request)
    }
}

private class CsrfInterceptor(private val cookieJar: SessionCookieJar) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): okhttp3.Response {
        val original = chain.request()
        val request = if (original.method in SAFE_METHODS) {
            original
        } else {
            val builder = original.newBuilder()
            cookieJar.csrfToken(original.url)?.let { builder.header("X-CSRFToken", it) }
            if (original.header("Origin") == null) {
                val url = original.url
                val standardPort = (url.scheme == "http" && url.port == 80) || (url.scheme == "https" && url.port == 443)
                val port = if (standardPort) "" else ":${url.port}"
                builder.header("Origin", "${url.scheme}://${url.host}$port")
            }
            builder.build()
        }
        return chain.proceed(request)
    }

    private companion object {
        val SAFE_METHODS = setOf("GET", "HEAD", "OPTIONS", "TRACE")
    }
}

data class NetworkClient(
    val api: DeliveryApi,
    val json: Json,
    val httpClient: OkHttpClient,
    val sessionCookies: SessionCookieJar,
)

@OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
object NetworkModule {
    fun json(): Json = Json {
        ignoreUnknownKeys = true
    }

    /** Compatibility factory for repositories/tests that need the typed Retrofit service. */
    fun createApiService(baseUrl: String, isDebug: Boolean): DeliveryApi =
        create(AppConfig(baseUrl, isDebug)).api

    fun create(
        config: AppConfig,
        authTokenProvider: AuthTokenProvider = AuthTokenProvider { null },
        timeouts: NetworkTimeouts = NetworkTimeouts(),
        sessionCookies: SessionCookieJar = SessionCookieJar(InMemorySessionCookieStorage()),
    ): NetworkClient {
        config.validate()
        val json = json()
        val logging = HttpLoggingInterceptor().apply {
            // BASIC logs method, URL and status only; bodies are never logged.
            level = if (config.isDebug) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
            redactHeader("Authorization")
            redactHeader("Cookie")
            redactHeader("Set-Cookie")
            redactHeader("X-CSRFToken")
        }
        val httpClient = OkHttpClient.Builder()
            .cookieJar(sessionCookies)
            .addInterceptor(AuthInterceptor(authTokenProvider))
            .addInterceptor(CsrfInterceptor(sessionCookies))
            .addInterceptor(logging)
            .retryOnConnectionFailure(false)
            .connectTimeout(timeouts.connectSeconds, TimeUnit.SECONDS)
            .readTimeout(timeouts.readSeconds, TimeUnit.SECONDS)
            .writeTimeout(timeouts.writeSeconds, TimeUnit.SECONDS)
            .callTimeout(timeouts.callSeconds, TimeUnit.SECONDS)
            .build()
        val retrofit = Retrofit.Builder()
            .baseUrl(config.apiBaseUrl)
            .client(httpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        return NetworkClient(retrofit.create(DeliveryApi::class.java), json, httpClient, sessionCookies)
    }
}
