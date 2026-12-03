package com.example.homedelivery.features.catalogue

import com.example.homedelivery.core.network.NetworkModule
import com.example.homedelivery.core.network.NetworkResult
import com.example.homedelivery.features.catalogue.data.CatalogueRepositoryImpl
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class CatalogueApiTest {
    private lateinit var server: MockWebServer

    @Before fun setUp() { server = MockWebServer().also { it.start() } }
    @After fun tearDown() { server.shutdown() }

    @Test
    fun categoriesAndProductsUseVerifiedPaginatedRoutes() = runBlocking {
        server.enqueue(MockResponse().setBody("""
            {"count":1,"next":null,"previous":null,"results":[{"id":2,"name":"Food","slug":"food","category_type":"food"}]}
        """.trimIndent()))
        server.enqueue(MockResponse().setBody("""
            {"count":1,"next":"http://test/api/v1/products/?page=2","previous":null,"results":[{"id":7,"name":"Apples","description":"Fresh","price":"250.00","image_url":"https://example.test/apple.jpg","category_id":2,"category_name":"Food","category_slug":"food","category_type":"food"}]}
        """.trimIndent()))
        val client = NetworkModule.create(com.example.homedelivery.core.config.AppConfig(server.url("api/v1/").toString(), true))
        val repository = CatalogueRepositoryImpl(client.api, client.json, pageSize = 10)

        val categories = repository.loadCategories()
        val products = repository.loadProducts()

        assertEquals("Food", (categories as NetworkResult.Success).value.results.single().name)
        assertEquals("250.00", (products as NetworkResult.Success).value.results.single().price)
        assertEquals("/api/v1/categories/?page=1&page_size=10", server.takeRequest().path)
        assertEquals("/api/v1/products/?page=1&page_size=10", server.takeRequest().path)
    }

    @Test
    fun backendErrorIsReturnedWithoutInventingCatalogueData() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(500).setBody("""{"error":{"code":"server_error","detail":"Unavailable"}}"""))
        val client = NetworkModule.create(com.example.homedelivery.core.config.AppConfig(server.url("api/v1/").toString(), true))
        val result = CatalogueRepositoryImpl(client.api, client.json).loadProducts()

        assertEquals(500, ((result as NetworkResult.Failure).error as com.example.homedelivery.core.network.NetworkError.Http).statusCode)
    }
}
