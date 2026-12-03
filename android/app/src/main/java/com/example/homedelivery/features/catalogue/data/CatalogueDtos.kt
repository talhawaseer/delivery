package com.example.homedelivery.features.catalogue.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Mirrors the public Django catalogue serializers; no stock or availability field is exposed. */
@Serializable
data class CategoryDto(
    val id: Int,
    val name: String,
    val slug: String,
    @SerialName("category_type") val categoryType: String,
)

@Serializable
data class ProductDto(
    val id: Int,
    val name: String,
    val description: String = "",
    val price: String,
    @SerialName("image_url") val imageUrl: String = "",
    @SerialName("category_id") val categoryId: Int,
    @SerialName("category_name") val categoryName: String,
    @SerialName("category_slug") val categorySlug: String,
    @SerialName("category_type") val categoryType: String,
)

@Serializable
data class PaginatedResponse<T>(
    val count: Int,
    val next: String? = null,
    val previous: String? = null,
    val results: List<T>,
)
