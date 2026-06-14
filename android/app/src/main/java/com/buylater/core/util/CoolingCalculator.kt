package com.buylater.core.util

import java.time.Instant
import java.time.temporal.ChronoUnit

data class CoolingRemaining(val days: Long, val hours: Long, val expired: Boolean)

fun calculateCooling(start: Instant?, days: Int?): CoolingRemaining? {
    if (start == null || days == null || days <= 0) return null
    val end = start.plus(days.toLong(), ChronoUnit.DAYS)
    val now = Instant.now()
    if (now >= end) return CoolingRemaining(0, 0, expired = true)
    val remaining = ChronoUnit.MILLIS.between(now, end)
    val remainingHours = remaining / (1000 * 60 * 60)
    return CoolingRemaining(
        days = remainingHours / 24,
        hours = remainingHours % 24,
        expired = false
    )
}
