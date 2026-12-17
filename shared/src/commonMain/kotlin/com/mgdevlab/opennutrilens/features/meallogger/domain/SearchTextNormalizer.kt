package com.mgdevlab.opennutrilens.features.meallogger.domain

/**
 * Pure Kotlin diacritic-folding and case-folding helper for EN/HU/SK food search.
 */
object SearchTextNormalizer {

    private val whitespaceRegex = Regex("\\s+")

    /**
     * Trims, collapses whitespace, lowercases, and folds Central European diacritics.
     */
    fun normalize(input: String): String {
        val collapsed = input.trim().replace(whitespaceRegex, " ").lowercase()
        if (collapsed.isEmpty()) return ""
        val sb = StringBuilder(collapsed.length)
        for (ch in collapsed) {
            sb.append(foldChar(ch))
        }
        return sb.toString()
    }

    /**
     * Computes a relevance score for [normalizedQuery] against [normalizedCandidates].
     * Returns 0 when no candidate matches.
     */
    fun matchScore(normalizedQuery: String, normalizedCandidates: List<String>): Int {
        if (normalizedQuery.isBlank() || normalizedCandidates.isEmpty()) return 0
        val queryTokens = normalizedQuery.split(' ').filter { it.isNotEmpty() }
        if (queryTokens.isEmpty()) return 0

        var best = 0
        for (candidate in normalizedCandidates) {
            if (candidate.isEmpty()) continue
            val score = when {
                candidate == normalizedQuery -> 100
                candidate.startsWith(normalizedQuery) -> 80
                hasWordBoundaryPrefix(candidate, normalizedQuery) -> 60
                candidate.contains(normalizedQuery) -> 40
                queryTokens.size > 1 && queryTokens.all { token -> candidate.contains(token) } -> 30
                else -> 0
            }
            if (score > best) {
                best = score
                if (best == 100) break
            }
        }
        return best
    }

    private fun hasWordBoundaryPrefix(candidate: String, query: String): Boolean {
        var idx = candidate.indexOf(query)
        while (idx >= 0) {
            if (idx == 0) return true
            val prev = candidate[idx - 1]
            if (!prev.isLetterOrDigit()) return true
            idx = candidate.indexOf(query, idx + 1)
        }
        return false
    }

    private fun foldChar(ch: Char): Char = when (ch) {
        'á', 'à', 'â', 'ä', 'ã', 'å', 'ă', 'ą' -> 'a'
        'é', 'è', 'ê', 'ë', 'ě', 'ę' -> 'e'
        'í', 'ì', 'î', 'ï' -> 'i'
        'ó', 'ò', 'ô', 'ö', 'ő', 'õ', 'ø' -> 'o'
        'ú', 'ù', 'û', 'ü', 'ű', 'ů' -> 'u'
        'ý', 'ÿ' -> 'y'
        'č', 'ć', 'ç' -> 'c'
        'ď', 'đ' -> 'd'
        'ĺ', 'ľ', 'ł' -> 'l'
        'ň', 'ń', 'ñ' -> 'n'
        'ŕ', 'ř' -> 'r'
        'š', 'ś', 'ş' -> 's'
        'ť', 'ţ' -> 't'
        'ž', 'ź', 'ż' -> 'z'
        else -> ch
    }
}
