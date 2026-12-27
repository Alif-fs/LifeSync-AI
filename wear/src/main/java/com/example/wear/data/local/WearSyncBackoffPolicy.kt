package com.example.wear.data.local

import kotlin.math.min

object WearSyncBackoffPolicy {
    const val DEFAULT_MAX_RETRIES = 6
    private const val BASE_DELAY_MILLIS = 15_000L
    private const val MAX_DELAY_MILLIS = 15 * 60 * 1000L

    fun computeDelayMillis(retryCount: Int): Long {
        if (retryCount <= 0) return BASE_DELAY_MILLIS
        val shift = min(retryCount - 1, 6)
        val raw = BASE_DELAY_MILLIS * (1L shl shift)
        return min(raw, MAX_DELAY_MILLIS)
    }

    fun computeNextRetryAtMillis(nowMillis: Long, retryCount: Int): Long =
        nowMillis + computeDelayMillis(retryCount)
}
