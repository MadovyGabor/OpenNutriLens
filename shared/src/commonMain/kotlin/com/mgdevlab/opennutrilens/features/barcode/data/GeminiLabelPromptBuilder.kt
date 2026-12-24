package com.mgdevlab.opennutrilens.features.barcode.data

/**
 * Builds language-aware EN/HU/SK prompts for Gemini Lite front-packaging and nutrition-table OCR.
 */
object GeminiLabelPromptBuilder {

    fun buildFrontSystemInstruction(languageTag: String): String {
        val preferredLanguage = resolveLanguageName(languageTag)
        return """
            You are an OCR assistant extracting packaged food metadata from a front-of-pack photo.
            Prefer $preferredLanguage product naming when multilingual packaging is visible.
            Normalize net package weight to grams (g) or milliliters (ml):
            - 1 kg = 1000 g
            - 1 l = 1000 ml, 1 dl = 100 ml, 1 cl = 10 ml
            Set unit to "ML" for beverages/liquids and "G" for solids.
            Never fabricate or guess values: return null for any field that is not clearly visible.
            Return strictly valid JSON matching the schema.
        """.trimIndent()
    }

    fun buildFrontUserPrompt(languageTag: String): String {
        val preferredLanguage = resolveLanguageName(languageTag)
        return "Read the product name (prefer $preferredLanguage if multiple languages appear), brand, net package weight (normalized to g or ml), and unit (G or ML) from this front packaging photo."
    }

    fun buildNutritionSystemInstruction(languageTag: String): String {
        val preferredLanguage = resolveLanguageName(languageTag)
        return """
            You are an OCR assistant reading a nutrition facts table from a food packaging photo.
            User language context: $preferredLanguage. Recognize multilingual labels including:
            - EN: per 100g / 100ml, Energy, Protein, Carbohydrate, Fat
            - HU: 100 g-ban / 100 ml-ben, Energia, Fehérje, Szénhidrát, Zsír
            - SK: na 100 g / na 100 ml, Energia, Bielkoviny, Sacharidy, Tuky
            Extract values strictly per 100 g or per 100 ml:
            - Prefer kcal; if only kJ is printed, convert using kJ / 4.184.
            - If only per-serving values exist alongside a printed serving weight in g/ml, scale cleanly to per 100g/ml.
            - Extract optional servingWeightG (e.g. 1 serving = 30 g, 1 adag = 250 ml, 1 porcia = 40 g).
            - Extract optional packageWeightG if printed on the back.
            - Set unit to "ML" when the table is per 100 ml, otherwise "G".
            Never fabricate values: return null for any unreadable or missing field.
            Return strictly valid JSON matching the schema.
        """.trimIndent()
    }

    fun buildNutritionUserPrompt(): String =
        "Extract caloriesPer100g (kcal), proteinPer100g, carbsPer100g, fatPer100g, optional servingWeightG, optional packageWeightG, and unit (G or ML) from this nutrition facts label photo."

    private fun resolveLanguageName(languageTag: String): String {
        val normalized = languageTag.trim().lowercase()
        return when {
            normalized.startsWith("hu") -> "Hungarian"
            normalized.startsWith("sk") -> "Slovak"
            else -> "English"
        }
    }
}
