package com.example.homedelivery.core.network

import com.example.homedelivery.features.catalogue.data.CategoryDto
import com.example.homedelivery.features.catalogue.data.PaginatedResponse
import com.example.homedelivery.features.catalogue.data.ProductDto
import com.example.homedelivery.features.delivery.DeliverySlotDto
import com.example.homedelivery.features.delivery.DeliveryZoneDto
import com.example.homedelivery.features.order.OrderRequestDto
import com.example.homedelivery.features.order.OrderResponseDto
import com.example.homedelivery.features.order.GuestOrderLookupRequestDto
import com.example.homedelivery.features.order.PaymentReceiptResponseDto
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Multipart
import retrofit2.http.Part
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/** Endpoints verified against the Django API. Add feature endpoints only after backend contract review. */
interface DeliveryApi {
    @GET("health/")
    suspend fun health(): HealthResponse

    @GET("auth/csrf/")
    suspend fun customerCsrf(): CsrfBootstrapResponseDto

    @POST("auth/register/")
    suspend fun registerCustomer(@Body request: CustomerCredentialsRequestDto): CustomerIdentityDto

    @POST("auth/login/")
    suspend fun loginCustomer(@Body request: CustomerCredentialsRequestDto): CustomerIdentityDto

    @GET("auth/session/")
    suspend fun customerSession(): CustomerSessionResponseDto

    @POST("auth/logout/")
    suspend fun logoutCustomer(): CustomerLogoutResponseDto

    @GET("categories/")
    suspend fun categories(
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = DEFAULT_PAGE_SIZE,
    ): PaginatedResponse<CategoryDto>

    @GET("products/")
    suspend fun products(
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = DEFAULT_PAGE_SIZE,
    ): PaginatedResponse<ProductDto>

    @GET("products/{id}/")
    suspend fun product(@Path("id") id: Int): ProductDto

    @GET("settings/zones/")
    suspend fun deliveryZones(): List<DeliveryZoneDto>

    @GET("settings/slots/")
    suspend fun deliverySlots(): List<DeliverySlotDto>

    @POST("orders/checkout/")
    suspend fun checkout(@Body request: OrderRequestDto): OrderResponseDto

    @POST("orders/guest-lookup/")
    suspend fun guestOrderLookup(@Body request: GuestOrderLookupRequestDto): OrderResponseDto

    @Multipart
    @POST("orders/{reference}/payment-receipt/")
    suspend fun uploadPaymentReceipt(
        @Path("reference") reference: String,
        @Part("phone") phone: RequestBody,
        @Part receipt: MultipartBody.Part,
    ): PaymentReceiptResponseDto

    private companion object { const val DEFAULT_PAGE_SIZE = 25 }
}
