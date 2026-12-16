package com.mgdevlab.opennutrilens.core.domain.error

/** Root alias for all domain [Error] types. */
typealias RootError = Error

/**
 * Type-safe result wrapper for domain and data operations.
 *
 * @param D Success payload type.
 * @param E Typed [RootError] describing the failure.
 */
sealed interface OperationResult<out D, out E : RootError> {
    /** Represents a successful operation holding [data]. */
    data class Success<out D, out E : RootError>(val data: D) : OperationResult<D, E>

    /** Represents a failed operation holding a typed [error]. */
    data class Error<out D, out E : RootError>(val error: E) : OperationResult<D, E>
}
