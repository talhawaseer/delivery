package com.example.homedelivery.features.catalogue

import com.example.homedelivery.core.config.AppConfig
import com.example.homedelivery.core.network.NetworkError
import com.example.homedelivery.core.network.NetworkModule
import com.example.homedelivery.core.network.NetworkResult
import com.example.homedelivery.features.catalogue.data.ProductDetailsRepositoryImpl
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class ProductDetailsApiTest {
    private lateinit var server: MockWebServer

    @Before fun setUp() { server = MockWebServer().also { it.start() } }
    @After fun tearDown() { server.shutdown() }

    @Test
    fun detailUsesPublicProductIdentifierRoute() = runBlocking {
        server.enqueue(MockResponse().setBody("""{"id":7,"name":"Apples","description":"Fresh","price":"250.00","image_url":"","category_id":2,"category_name":"Food","category_slug":"food","category_type":"food"}"""))
        val client = NetworkModule.create(AppConfig(server.url("api/v1/").toString(), true))

        val result = ProductDetailsRepositoryImpl(client.api, client.json).loadProduct(7)

        assertEquals("Apples", (result as NetworkResult.Success).value.name)
        assertEquals("/api/v1/products/7/", server.takeRequest().path)
    }

    @Test
    fun notFoundRemainsAnHttpError() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(404).setBody("""{"error":{"code":"not_found","detail":"Not found"}}"""))
        val client = NetworkModule.create(AppConfig(server.url("api/v1/").toString(), true))

        val result = ProductDetailsRepositoryImpl(client.api, client.json).loadProduct(999)

        assertEquals(404, ((result as NetworkResult.Failure).error as NetworkError.Http).statusCode)
    }
}
