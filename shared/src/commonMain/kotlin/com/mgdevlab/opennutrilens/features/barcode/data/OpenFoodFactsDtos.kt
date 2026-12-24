package com.mgdevlab.opennutrilens.features.barcode.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
data class OffBarcodeResponse(
    val status: Int = 0,
    val code: String? = null,
    val product: OffProductDto? = null,
)

@Serializable
data class OffSearchResponse(
    val count: Int = 0,
    val products: List<OffProductDto> = emptyList(),
    val hits: List<OffProductDto> = emptyList(),
)

@Serializable
data class OffProductDto(
    val code: String? = null,
    @SerialName("product_name") val productName: String? = null,
    @SerialName("product_name_hu") val productNameHu: String? = null,
    @SerialName("product_name_sk") val productNameSk: String? = null,
    @SerialName("product_name_en") val productNameEn: String? = null,
    val brands: JsonElement? = null,
    val nutriments: JsonObject? = null,
    @SerialName("serving_quantity") val servingQuantity: JsonElement? = null,
    @SerialName("serving_quantity_unit") val servingQuantityUnit: String? = null,
    @SerialName("serving_size") val servingSize: String? = null,
    @SerialName("product_quantity") val productQuantity: JsonElement? = null,
    @SerialName("product_quantity_unit") val productQuantityUnit: String? = null,
    val quantity: String? = null,
    @SerialName("image_front_small_url") val imageFrontSmallUrl: String? = null,
    @SerialName("image_small_url") val imageSmallUrl: String? = null,
    @SerialName("image_front_url") val imageFrontUrl: String? = null,
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("countries_tags") val countriesTags: List<String> = emptyList(),
)
