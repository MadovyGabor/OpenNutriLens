package com.mgdevlab.opennutrilens.features.ailogger.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

@Serializable
data class GeminiGenerateContentRequest(
    val systemInstruction: GeminiContent,
    val contents: List<GeminiContent>,
    val generationConfig: GeminiGenerationConfig,
)

@Serializable
data class GeminiContent(
    val role: String? = null,
    val parts: List<GeminiPart>,
)

@Serializable
data class GeminiPart(
    val text: String? = null,
    val inlineData: GeminiInlineData? = null,
)

@Serializable
data class GeminiInlineData(
    val mimeType: String,
    val data: String,
)

@Serializable
data class GeminiGenerationConfig(
    val temperature: Double = 0.2,
    val responseMimeType: String = "application/json",
    val responseSchema: JsonObject,
)

@Serializable
data class GeminiGenerateContentResponse(
    val candidates: List<GeminiCandidate> = emptyList(),
)

@Serializable
data class GeminiCandidate(
    val content: GeminiContentResponse? = null,
    val finishReason: String? = null,
)

@Serializable
data class GeminiContentResponse(
    val parts: List<GeminiResponsePart> = emptyList(),
)

@Serializable
data class GeminiResponsePart(
    val text: String? = null,
)

@Serializable
data class GeminiMealJsonPayload(
    val mealName: String = "",
    val confidence: String = "medium",
    val assumptions: String? = null,
    val items: List<GeminiMealItemPayload> = emptyList(),
    val hiddenFats: List<GeminiMealItemPayload> = emptyList(),
)

@Serializable
data class GeminiMealItemPayload(
    val name: String = "",
    val grams: Double = 0.0,
    val caloriesKcal: Double = 0.0,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
)

object GeminiMealSchema {

    fun buildResponseSchema(): JsonObject = buildJsonObject {
        put("type", "OBJECT")
        putJsonObject("properties") {
            putJsonObject("mealName") {
                put("type", "STRING")
            }
            putJsonObject("confidence") {
                put("type", "STRING")
                putJsonArray("enum") {
                    add("high")
                    add("medium")
                    add("low")
                }
            }
            putJsonObject("assumptions") {
                put("type", "STRING")
                put("nullable", true)
            }
            put("items", buildItemArraySchema())
            put("hiddenFats", buildItemArraySchema())
        }
        putJsonArray("required") {
            add("mealName")
            add("confidence")
            add("items")
            add("hiddenFats")
        }
    }

    private fun buildItemArraySchema(): JsonObject = buildJsonObject {
        put("type", "ARRAY")
        putJsonObject("items") {
            put("type", "OBJECT")
            putJsonObject("properties") {
                putJsonObject("name") { put("type", "STRING") }
                putJsonObject("grams") { put("type", "NUMBER") }
                putJsonObject("caloriesKcal") { put("type", "NUMBER") }
                putJsonObject("proteinG") { put("type", "NUMBER") }
                putJsonObject("carbsG") { put("type", "NUMBER") }
                putJsonObject("fatG") { put("type", "NUMBER") }
            }
            putJsonArray("required") {
                add("name")
                add("grams")
                add("caloriesKcal")
                add("proteinG")
                add("carbsG")
                add("fatG")
            }
        }
    }
}
