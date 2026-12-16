package com.mgdevlab.opennutrilens.core.presentation.utils

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/**
 * Presentation-layer text abstraction supporting both raw dynamic strings and localized Compose
 * string resources.
 */
sealed class UiText {

    /** Plain runtime string that does not require resource lookup. */
    data class DynamicString(val value: String) : UiText()

    /**
     * Localized string resource with optional formatting [args].
     *
     * Implements structural [equals] and [hashCode] using [contentEquals] / [contentHashCode]
     * so Compose recomposition and snackbar deduplication treat identical arguments as equal.
     */
    class StringRes(
        val res: StringResource,
        val args: Array<Any> = arrayOf(),
    ) : UiText() {

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is StringRes) return false
            if (res != other.res) return false
            return args.contentEquals(other.args)
        }

        override fun hashCode(): Int {
            var result = res.hashCode()
            result = 31 * result + args.contentHashCode()
            return result
        }

        override fun toString(): String = "StringRes(res=$res, args=${args.contentToString()})"
    }

    /** Resolves this [UiText] inside a Composable context. */
    @Composable
    fun asString(): String = when (this) {
        is DynamicString -> value
        is StringRes -> stringResource(res, *args).trim('"')
    }

    /** Resolves this [UiText] from a suspending non-Composable context (e.g. Snackbars, ViewModels). */
    suspend fun asStringSuspend(): String = when (this) {
        is DynamicString -> value
        is StringRes -> getString(res, *args).trim('"')
    }
}
