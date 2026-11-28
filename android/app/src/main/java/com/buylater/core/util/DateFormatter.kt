package com.buylater.core.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit

/** ISO 日期字符串（yyyy-MM-dd）→ "11月11日"；解析失败回退原字符串 */
fun formatFestivalDate(dateStr: String): String {
    return try {
        val date = java.time.LocalDate.parse(dateStr)
        "${date.monthValue}月${date.dayOfMonth}日"
    } catch (e: Exception) {
        dateStr
    }
}

private val StandardDateFormatter = DateTimeFormatter.ofPattern("yyyy/MM/dd")
private val ListDateFormatter = DateTimeFormatter.ofPattern("M/d")

fun formatDate(instant: Instant?): String {
    if (instant == null) return "未设置"
    val local = instant.atZone(ZoneId.systemDefault()).toLocalDateTime()
    return local.format(StandardDateFormatter)
}

/** 列表行内的短日期（如 6/18） */
fun formatShortDate(instant: Instant?): String? {
    if (instant == null) return null
    return instant.atZone(ZoneId.systemDefault()).toLocalDateTime().format(ListDateFormatter)
}

fun relativeTime(instant: Instant, now: Instant = Instant.now()): String {
    val minutes = ChronoUnit.MINUTES.between(instant, now)
    return when {
        minutes < 1 -> "刚刚"
        minutes < 60 -> "${minutes}分钟前"
        else -> formatDate(instant)
    }
}

/**
 * DatePicker 的 selectedDateMillis 是 UTC 零点毫秒，必须用 UTC 解读，
 * 否则负时区会选到前一天。提醒日期的选择/展示统一走这里。
 */
fun localDateFromPickerMillis(millis: Long): LocalDate =
    Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()

/** ISO 日期字符串（yyyy-MM-dd）→ 本地零点 Instant（提醒日期的持久化形式）；非法返回 null */
fun parseReminderDate(dateStr: String): Instant? = try {
    LocalDate.parse(dateStr).atStartOfDay(ZoneId.systemDefault()).toInstant()
} catch (e: DateTimeParseException) {
    null
}
