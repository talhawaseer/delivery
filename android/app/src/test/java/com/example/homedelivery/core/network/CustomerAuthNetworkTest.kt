package com.example.homedelivery.core.network

import com.example.homedelivery.core.config.AppConfig
import com.example.homedelivery.features.auth.CustomerAuthRepositoryImpl
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomerAuthNetworkTest {
    @Test
    fun registrationAndLogoutUseCsrfAndClearLocalSessionAfterServerConfirmation() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(
                MockResponse()
                    .addHeader("Set-Cookie", "csrftoken=synthetic-csrf; Path=/; SameSite=Lax")
                    .setBody("""{"csrf_ready":true}"""),
            )
            server.enqueue(MockResponse().setResponseCode(201).setBody("""{"id":9,"email":"new@example.test"}"""))
            server.enqueue(
                MockResponse()
                    .addHeader("Set-Cookie", "csrftoken=synthetic-csrf; Path=/; SameSite=Lax")
                    .setBody("""{"csrf_ready":true}"""),
            )
            server.enqueue(
                MockResponse()
                    .addHeader("Set-Cookie", "sessionid=; Path=/; Max-Age=0; HttpOnly")
                    .setBody("""{"logged_out":true}"""),
            )
            server.start()
            val storage = InMemorySessionCookieStorage()
            val jar = SessionCookieJar(storage)
            val url = server.url("/api/v1/")
            jar.saveFromResponse(
                url,
                listOf(
                    okhttp3.Cookie.Builder().name("sessionid").value("synthetic-session")
                        .hostOnlyDomain(url.host).path("/").httpOnly().build(),
                ),
            )
            val client = NetworkModule.create(AppConfig(url.toString(), isDebug = true), sessionCookies = jar)
            val repository = CustomerAuthRepositoryImpl(client.api, client.json, jar)

            val registered = repository.register("new@example.test", "synthetic-password")
            assertTrue(registered is NetworkResult.Success)
            server.takeRequest()
            val registration = server.takeRequest()
            assertEquals("/api/v1/auth/register/", registration.path)
            assertEquals("synthetic-csrf", registration.getHeader("X-CSRFToken"))
            assertTrue(registration.body.readUtf8().contains("\"email\":\"new@example.test\""))

            val loggedOut = repository.logout()
            assertTrue(loggedOut is NetworkResult.Success)
            server.takeRequest()
            val logout = server.takeRequest()
            assertEquals("/api/v1/auth/logout/", logout.path)
            assertEquals("synthetic-csrf", logout.getHeader("X-CSRFToken"))
            assertTrue(logout.getHeader("Cookie").orEmpty().contains("sessionid=synthetic-session"))
            assertTrue(jar.loadForRequest(url).isEmpty())
        }
    }

    @Test
    fun csrfAndSessionCookiesPersistAcrossRepositoryRecreation() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(
                MockResponse()
                    .addHeader("Set-Cookie", "csrftoken=synthetic-csrf; Path=/; SameSite=Lax")
                    .setBody("""{"csrf_ready":true}"""),
            )
            server.enqueue(
                MockResponse()
                    .addHeader("Set-Cookie", "sessionid=synthetic-session; Path=/; HttpOnly; Max-Age=3600; SameSite=Lax")
                    .addHeader("Set-Cookie", "csrftoken=rotated-csrf; Path=/; SameSite=Lax")
                    .setBody("""{"id":7,"email":"customer@example.test"}"""),
            )
            server.enqueue(
                MockResponse().setBody("""{"authenticated":true,"user":{"id":7,"email":"customer@example.test"}}"""),
            )
            server.start()
            val storage = InMemorySessionCookieStorage()
            val config = AppConfig(server.url("/api/v1/").toString(), isDebug = true)
            val firstJar = SessionCookieJar(storage)
            val firstClient = NetworkModule.create(config, sessionCookies = firstJar)
            val firstRepository = CustomerAuthRepositoryImpl(firstClient.api, firstClient.json, firstJar)

            val login = firstRepository.login("customer@example.test", "synthetic-password")

            assertTrue(login is NetworkResult.Success)
            val csrfRequest = server.takeRequest()
            assertEquals("GET", csrfRequest.method)
            val loginRequest = server.takeRequest()
            assertEquals("POST", loginRequest.method)
            assertEquals("synthetic-csrf", loginRequest.getHeader("X-CSRFToken"))
            assertEquals("${server.url("/").scheme}://${server.url("/").host}:${server.port}", loginRequest.getHeader("Origin"))
            assertTrue(loginRequest.getHeader("Cookie").orEmpty().contains("csrftoken=synthetic-csrf"))
            assertTrue(loginRequest.body.readUtf8().contains("\"password\":\"synthetic-password\""))

            val restoredJar = SessionCookieJar(storage)
            val restoredClient = NetworkModule.create(config, sessionCookies = restoredJar)
            val restoredRepository = CustomerAuthRepositoryImpl(restoredClient.api, restoredClient.json, restoredJar)
            val session = restoredRepository.restoreSession()

            assertTrue(session is NetworkResult.Success)
            assertEquals(true, (session as NetworkResult.Success).value.authenticated)
            val sessionRequest = server.takeRequest()
            assertTrue(sessionRequest.getHeader("Cookie").orEmpty().contains("sessionid=synthetic-session"))
            assertNotNull(sessionRequest.getHeader("Cookie"))
        }
    }
}
