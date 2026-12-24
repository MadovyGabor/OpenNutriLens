package com.mgdevlab.opennutrilens.features.barcode.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

@Serializable
data class GeminiFrontPhotoPayload(
    val productName: String? = null,
    val brand: String? = null,
    val packageWeightG: Double? = null,
    val unit: String? = null,
)

@Serializable
data class GeminiNutritionLabelPayload(
    val caloriesPer100g: Double? = null,
    val proteinPer100g: Double? = null,
    val carbsPer100g: Double? = null,
    val fatPer100g: Double? = null,
    val servingWeightG: Double? = null,
    val packageWeightG: Double? = null,
    val unit: String? = null,
)

object GeminiLabelSchema {

    fun buildFrontSchema(): JsonObject = buildJsonObject {
        put("type", "OBJECT")
        putJsonObject("properties") {
            putJsonObject("productName") {
                put("type", "STRING")
                put("nullable", true)
            }
            putJsonObject("brand") {
                put("type", "STRING")
                put("nullable", true)
            }
            putJsonObject("packageWeightG") {
                put("type", "NUMBER")
                put("nullable", true)
            }
            putJsonObject("unit") {
                put("type", "STRING")
                put("nullable", true)
                putJsonArray("enum") {
                    add("G")
                    add("ML")
                }
            }
        }
    }

    fun buildNutritionSchema(): JsonObject = buildJsonObject {
        put("type", "OBJECT")
        putJsonObject("properties") {
            putJsonObject("caloriesPer100g") {
                put("type", "NUMBER")
                put("nullable", true)
            }
            putJsonObject("proteinPer100g") {
                put("type", "NUMBER")
                put("nullable", true)
            }
            putJsonObject("carbsPer100g") {
                put("type", "NUMBER")
                put("nullable", true)
            }
            putJsonObject("fatPer100g") {
                put("type", "NUMBER")
                put("nullable", true)
            }
            putJsonObject("servingWeightG") {
                put("type", "NUMBER")
                put("nullable", true)
            }
            putJsonObject("packageWeightG") {
                put("type", "NUMBER")
                put("nullable", true)
            }
            putJsonObject("unit") {
                put("type", "STRING")
                put("nullable", true)
                putJsonArray("enum") {
                    add("G")
                    add("ML")
                }
            }
        }
    }
}
