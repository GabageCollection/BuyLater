package com.buylater.core.util

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

fun formatDate(instant: Instant?): String {
    if (instant == null) return "未设置"
    val local = instant.atZone(ZoneId.systemDefault()).toLocalDateTime()
    return local.format(DateTimeFormatter.ofPattern("yyyy/MM/dd"))
}

fun daysUntil(target: Instant?): Int {
    if (target == null) return 0
    val now = Instant.now()
    return maxOf(0, ChronoUnit.DAYS.between(now, target).toInt())
}

fun relativeTime(instant: Instant): String {
    val now = Instant.now()
    val minutes = ChronoUnit.MINUTES.between(instant, now)
    return when {
        minutes < 1 -> "刚刚"
        minutes < 60 -> "${minutes}分钟前"
        else -> formatDate(instant)
    }
}
