package com.buylater.core.util

import java.time.Instant
import java.time.temporal.ChronoUnit

data class CoolingRemaining(
    val days: Long,
    val hours: Long,
    val expired: Boolean,
    val progress: Float = if (expired) 1f else 0f,
)

fun calculateCooling(startAt: Instant?, endAt: Instant?, now: Instant = Instant.now()): CoolingRemaining? {
    if (startAt == null || endAt == null) return null
    if (now >= endAt) return CoolingRemaining(0, 0, expired = true, progress = 1f)
    val total = ChronoUnit.MILLIS.between(startAt, endAt).coerceAtLeast(1L)
    val elapsed = ChronoUnit.MILLIS.between(startAt, now).coerceIn(0L, total)
    val remaining = ChronoUnit.MILLIS.between(now, endAt)
    val remainingHours = remaining / (1000 * 60 * 60)
    return CoolingRemaining(
        days = remainingHours / 24,
        hours = remainingHours % 24,
        expired = false,
        progress = (elapsed.toFloat() / total.toFloat()).coerceIn(0f, 1f),
    )
}
