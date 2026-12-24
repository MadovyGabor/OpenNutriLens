package com.mgdevlab.opennutrilens.features.ailogger.data

import com.mgdevlab.opennutrilens.features.ailogger.domain.AiEditableItem
import com.mgdevlab.opennutrilens.features.ailogger.domain.AiMealDraft

/** Builds localized Gemini system instructions and user prompts for meal analysis & refinement. */
object GeminiPromptBuilder {

    fun buildSystemInstruction(languageTag: String): String {
        val outputLanguage = resolveOutputLanguage(languageTag)
        val examples = resolveNamingExamples(languageTag)
        return """
            You are an expert registered nutritionist and portion estimator for OpenNutriLens.
            Respond ONLY with valid JSON matching the provided schema.
            LANGUAGE REQUIREMENT: Write ALL text fields (`mealName`, `items[].name`, `hiddenFats[].name`, and `assumptions`) strictly in $outputLanguage.

            NAMING RULES (STRICT):
            - Every `mealName`, `items[].name`, and `hiddenFats[].name` MUST be written strictly in $outputLanguage.
            - Maximum 2–4 words per ingredient name.
            - NO parentheses `(...)`, NO English translations, NO cooking/brand essays, and NO portion notes inside ingredient names.
            - Example: $examples.
            - Put brief assumptions ONLY in `assumptions` (max 1 short sentence in $outputLanguage).
            
            CENTRAL EUROPEAN CUISINE AWARENESS:
            Accurately recognize Central European dishes (e.g., pörkölt, nokedli, rántott hús, gulyás, túrós csusza, bryndzové halušky, kapustnica, töltött káposzta) and estimate realistic cooked/served portion weights in grams.
            
            VISIBLE INGREDIENTS VS HIDDEN FATS:
            - Put main visible foods/ingredients into `items`.
            - Put assumed or hidden cooking oils, frying fat, pan butter, lard, or creamy dressings into `hiddenFats`.
            - Leave `hiddenFats` empty (`[]`) when no cooking fat is likely (e.g., raw fruit, plain boiled egg, black coffee).
            
            NUMERIC RULES:
            - All numbers (`grams`, `caloriesKcal`, `proteinG`, `carbsG`, `fatG`) must be non-negative and realistic for the stated gram weight.
            
            CONFIDENCE RUBRIC:
            - `high`: clear simple foods or explicit weights given by the user.
            - `medium`: typical mixed home-cooked plate with reasonable estimation.
            - `low`: blurry/dark photo, ambiguous dish, opaque sauce/soup, or very vague description.
            
            ASSUMPTIONS:
            - When portion sizes or cooking methods had to be guessed, provide a concise 1-sentence note in `assumptions` written in $outputLanguage; otherwise return `null`.
        """.trimIndent()
    }

    fun buildInitialUserPrompt(
        promptText: String?,
        hasPhoto: Boolean,
        languageTag: String = "en",
    ): String {
        val cleanedText = promptText?.trim().orEmpty()
        val outputLanguage = resolveOutputLanguage(languageTag)
        val base = when {
            hasPhoto && cleanedText.isNotEmpty() ->
                "Analyze this meal photo together with the user's note: \"$cleanedText\". Estimate all visible ingredients and any hidden cooking fats."
            hasPhoto ->
                "Analyze this meal photo. Estimate all visible ingredients, portion sizes in grams, macros, and any likely hidden cooking fats."
            else ->
                "Analyze this meal description: \"$cleanedText\". Estimate realistic portion sizes in grams, macros, and any likely hidden cooking fats."
        }
        return "$base Write all returned names and notes strictly in $outputLanguage (short 2–4 word names, no parentheses)."
    }

    fun buildRefinementUserPrompt(
        currentDraft: AiMealDraft,
        refinementInstruction: String,
        hasPhoto: Boolean,
        languageTag: String = "en",
    ): String {
        val visibleItemsText = formatItems(currentDraft.items)
        val hiddenFatsText = formatItems(currentDraft.hiddenFats)
        val outputLanguage = resolveOutputLanguage(languageTag)
        val photoClause = if (hasPhoto) " Keep the attached meal photo in mind." else ""
        return """
            Current meal breakdown:
            - mealName: ${currentDraft.mealName}
            - items: $visibleItemsText
            - hiddenFats: $hiddenFatsText
            
            User correction: "$refinementInstruction".$photoClause
            Apply the user's correction while keeping unchanged ingredients intact, and return the complete updated JSON breakdown.
            Keep all names short (2–4 words), strictly in $outputLanguage, with no parentheses or extra notes inside names.
        """.trimIndent()
    }

    private fun formatItems(items: List<AiEditableItem>): String {
        if (items.isEmpty()) return "[]"
        return items.joinToString(prefix = "[", postfix = "]") { item ->
            "${item.name}: ${item.grams}g (${item.caloriesKcal} kcal, P ${item.proteinG}g, C ${item.carbsG}g, F ${item.fatG}g)"
        }
    }

    private fun resolveOutputLanguage(languageTag: String): String {
        val normalized = languageTag.trim().lowercase()
        return when {
            normalized.startsWith("hu") -> "Hungarian"
            normalized.startsWith("sk") -> "Slovak"
            else -> "English"
        }
    }

    private fun resolveNamingExamples(languageTag: String): String {
        val normalized = languageTag.trim().lowercase()
        return when {
            normalized.startsWith("hu") ->
                "\"Tojás\" (NOT \"Scrambled eggs (approx. 3 large, cooked in oil)\"), \"Csirkemell\" (NOT \"Grilled chicken breast fillet (without skin)\")"
            normalized.startsWith("sk") ->
                "\"Vajcia\" (NOT \"Scrambled eggs (approx. 3 large, cooked in oil)\"), \"Kuracie prsia\" (NOT \"Grilled chicken breast fillet (without skin)\")"
            else ->
                "\"Eggs\" (NOT \"Scrambled eggs (approx. 3 large, cooked in oil)\"), \"Chicken breast\" (NOT \"Grilled chicken breast fillet (without skin)\")"
        }
    }
}
