package com.example.homedelivery.core.network

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl

private fun Cookie.isExpired(): Boolean = expiresAt <= System.currentTimeMillis()

interface SessionCookieStorage {
    fun read(): List<Cookie>
    fun write(cookies: List<Cookie>)
    fun clear()
}

/** In-memory cookie storage for tests and callers that do not provide an Android context. */
class InMemorySessionCookieStorage : SessionCookieStorage {
    private var stored = emptyList<Cookie>()
    override fun read(): List<Cookie> = synchronized(this) { stored.toList() }
    override fun write(cookies: List<Cookie>) = synchronized(this) { stored = cookies.toList() }
    override fun clear() = synchronized(this) { stored = emptyList() }
}

/** Persists only Django's session and CSRF cookies, encrypted with a non-exportable Android Keystore key. */
class EncryptedSessionCookieStorage(context: Context) : SessionCookieStorage {
    private val preferences = context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
    private val json = Json

    @Synchronized
    override fun read(): List<Cookie> {
        val encrypted = preferences.getString(CIPHERTEXT, null) ?: return emptyList()
        return runCatching {
            val packed = Base64.decode(encrypted, Base64.NO_WRAP)
            val ivSize = packed[0].toInt()
            require(ivSize > 0 && packed.size > ivSize + 1)
            val iv = packed.copyOfRange(1, ivSize + 1)
            val ciphertext = packed.copyOfRange(ivSize + 1, packed.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
            json.decodeFromString<List<StoredCookie>>(cipher.doFinal(ciphertext).decodeToString())
                .mapNotNull(StoredCookie::toCookie)
                .filterNot { it.isExpired() }
        }.getOrElse {
            preferences.edit().remove(CIPHERTEXT).commit()
            emptyList()
        }
    }

    @Synchronized
    override fun write(cookies: List<Cookie>) {
        if (cookies.isEmpty()) {
            clear()
            return
        }
        val encoded = json.encodeToString(cookies.map(StoredCookie::fromCookie)).encodeToByteArray()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val encrypted = cipher.doFinal(encoded)
        val packed = byteArrayOf(cipher.iv.size.toByte()) + cipher.iv + encrypted
        check(preferences.edit().putString(CIPHERTEXT, Base64.encodeToString(packed, Base64.NO_WRAP)).commit()) {
            "Could not persist the encrypted session cookies."
        }
    }

    @Synchronized
    override fun clear() {
        check(preferences.edit().remove(CIPHERTEXT).commit()) { "Could not clear session cookies." }
    }

    private fun key(): SecretKey {
        val store = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = runCatching { store.getKey(KEY_ALIAS, null) as? SecretKey }.getOrNull()
        existing?.let { return it }
        if (store.containsAlias(KEY_ALIAS)) store.deleteEntry(KEY_ALIAS)
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build(),
        )
        return generator.generateKey()
    }

    @Serializable
    private data class StoredCookie(
        val name: String,
        val value: String,
        val domain: String,
        val hostOnly: Boolean,
        val path: String,
        val expiresAt: Long?,
        val secure: Boolean,
        val httpOnly: Boolean,
    ) {
        fun toCookie(): Cookie? = runCatching {
            Cookie.Builder()
                .name(name)
                .value(value)
                .apply { if (hostOnly) hostOnlyDomain(domain) else domain(domain) }
                .path(path)
                .apply { expiresAt?.let { expiresAt(it) } }
                .apply { if (secure) secure() }
                .apply { if (httpOnly) httpOnly() }
                .build()
        }.getOrNull()

        companion object {
            fun fromCookie(cookie: Cookie) = StoredCookie(
                cookie.name,
                cookie.value,
                cookie.domain,
                cookie.hostOnly,
                cookie.path,
                cookie.expiresAt.takeUnless { it == Long.MAX_VALUE },
                cookie.secure,
                cookie.httpOnly,
            )
        }
    }

    companion object {
        private const val PREFERENCES = "encrypted_session_cookie_storage"
        private const val CIPHERTEXT = "cookies"
        private const val KEY_ALIAS = "customer-session-cookie-key"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}

/** The in-memory jar also acts as the application cookie jar; secure persistence is injected separately. */
class SessionCookieJar(private val storage: SessionCookieStorage) : CookieJar {
    private val cookies = storage.read().toMutableList()

    @Synchronized
    override fun saveFromResponse(url: HttpUrl, responseCookies: List<Cookie>) {
        removeExpired()
        responseCookies
            .filter { it.name == SESSION_COOKIE || it.name == CSRF_COOKIE }
            .forEach { cookie ->
                cookies.removeAll { it.name == cookie.name && it.domain == cookie.domain && it.path == cookie.path }
                if (!cookie.isExpired()) cookies += cookie
            }
        persist()
    }

    @Synchronized
    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        removeExpired()
        return cookies.filter { it.matches(url) }
    }

    @Synchronized
    fun csrfToken(url: HttpUrl): String? = loadForRequest(url).firstOrNull { it.name == CSRF_COOKIE }?.value

    @Synchronized
    fun clear() {
        cookies.clear()
        storage.clear()
    }

    private fun removeExpired() {
        val count = cookies.size
        cookies.removeAll { it.isExpired() }
        if (cookies.size != count) persist()
    }

    private fun persist() = storage.write(cookies.toList())

    companion object {
        private const val SESSION_COOKIE = "sessionid"
        private const val CSRF_COOKIE = "csrftoken"
    }
}
