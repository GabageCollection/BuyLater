package com.buylater.core.util

import java.time.Instant
import java.time.temporal.ChronoUnit

data class CoolingRemaining(val days: Long, val hours: Long, val expired: Boolean)

fun calculateCooling(startAt: Instant?, endAt: Instant?, now: Instant = Instant.now()): CoolingRemaining? {
    if (startAt == null || endAt == null) return null
    if (now >= endAt) return CoolingRemaining(0, 0, expired = true)
    val remaining = ChronoUnit.MILLIS.between(now, endAt)
    val remainingHours = remaining / (1000 * 60 * 60)
    return CoolingRemaining(
        days = remainingHours / 24,
        hours = remainingHours % 24,
        expired = false
    )
}
