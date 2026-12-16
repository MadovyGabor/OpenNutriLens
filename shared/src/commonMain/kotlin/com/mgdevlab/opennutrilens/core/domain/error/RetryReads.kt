package com.mgdevlab.opennutrilens.core.domain.error

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.retryWhen

/** Default backoff delays (in milliseconds) for transient local read retries. */
val READ_RETRY_DELAYS_MILLIS: List<Long> = listOf(100L, 500L, 2_000L)

/**
 * Retries transient read failures on this [Flow] using [delaysMillis] backoff before allowing
 * the error to propagate downstream (e.g., to `.catch`).
 */
fun <T> Flow<T>.retryReads(
    delaysMillis: List<Long> = READ_RETRY_DELAYS_MILLIS,
): Flow<T> = retryWhen { cause, attempt ->
    if (cause is CancellationException) {
        false
    } else {
        val delayMs = delaysMillis.getOrNull(attempt.toInt()) ?: return@retryWhen false
        delay(delayMs)
        true
    }
}

/**
 * Executes [read] and returns its result, or `null` if an [Exception] occurs.
 *
 * Always rethrows [CancellationException] so structured coroutine cancellation is preserved.
 */
suspend fun <T> readOrNull(read: suspend () -> T): T? = try {
    read()
} catch (cancellation: CancellationException) {
    throw cancellation
} catch (_: Exception) {
    null
}
