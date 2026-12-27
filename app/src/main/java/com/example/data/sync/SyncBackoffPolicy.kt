package com.example.data.sync

import kotlin.math.min

/**
 * Pure Kotlin helper for exponential backoff calculation and retry decisions.
 */
object SyncBackoffPolicy {
    const val BASE_DELAY_MS = 30_000L // 30 seconds
    const val MAX_DELAY_MS = 15L * 60L * 1000L // 15 minutes
    const val DEFAULT_MAX_RETRIES = 5

    fun computeNextRetryDelayMs(retryCountAfterFailure: Int): Long {
        val safeAttempt = retryCountAfterFailure.coerceAtLeast(1)
        val exponent = (safeAttempt - 1).coerceAtMost(10)
        val multiplier = 1L shl exponent
        val rawDelay = BASE_DELAY_MS.saturatingMultiply(multiplier)
        return min(rawDelay, MAX_DELAY_MS)
    }

    fun computeNextRetryAtMillis(nowMillis: Long, retryCountAfterFailure: Int): Long {
        return nowMillis + computeNextRetryDelayMs(retryCountAfterFailure)
    }

    fun canRetry(retryCount: Int, maxRetries: Int = DEFAULT_MAX_RETRIES): Boolean {
        return retryCount < maxRetries
    }

    private fun Long.saturatingMultiply(other: Long): Long {
        if (this == 0L || other == 0L) return 0L
        return if (this > Long.MAX_VALUE / other) Long.MAX_VALUE else this * other
    }
}
