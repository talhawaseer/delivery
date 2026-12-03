package com.example.homedelivery.core.network

import androidx.test.platform.app.InstrumentationRegistry
import okhttp3.Cookie
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EncryptedSessionCookieStorageTest {
    @Test
    fun cookieSurvivesStorageRecreationEncryptedAndCanBeCleared() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val url = "https://api.example.test/api/v1/auth/session/".toHttpUrl()
        val secret = "synthetic-session-cookie-value"
        val storage = EncryptedSessionCookieStorage(context)
        storage.clear()
        val firstJar = SessionCookieJar(storage)
        val cookie = Cookie.Builder()
            .name("sessionid")
            .value(secret)
            .hostOnlyDomain(url.host)
            .path("/")
            .secure()
            .httpOnly()
            .expiresAt(System.currentTimeMillis() + 60_000)
            .build()
        firstJar.saveFromResponse(url, listOf(cookie))

        val preferences = context.getSharedPreferences("encrypted_session_cookie_storage", 0)
        val ciphertext = preferences.getString("cookies", "").orEmpty()
        assertTrue(ciphertext.isNotEmpty())
        assertFalse(ciphertext.contains(secret))

        val restoredJar = SessionCookieJar(EncryptedSessionCookieStorage(context))
        assertEquals(secret, restoredJar.loadForRequest(url).single().value)
        restoredJar.clear()
        assertTrue(SessionCookieJar(EncryptedSessionCookieStorage(context)).loadForRequest(url).isEmpty())
    }
}
