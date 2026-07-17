package com.buylater.domain.model

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

data class ShoppingFestival(
    val id: String,
    val name: String,
    val date: String,
    val color: Long,
)

/** 内置购物节的固定月日定义（滚年计算的基础数据） */
private data class PresetFestivalDef(
    val id: String,
    val name: String,
    val month: Int,
    val day: Int,
    val color: Long,
)

private val PRESET_FESTIVAL_DEFS = listOf(
    PresetFestivalDef("618", "618", 6, 18, 0xFFEC4899),
    PresetFestivalDef("double11", "双11", 11, 11, 0xFFF59E0B),
    PresetFestivalDef("double12", "双12", 12, 12, 0xFF8B5CF6),
    PresetFestivalDef("steam-summer", "Steam 夏促", 6, 25, 0xFF06B6D4),
    PresetFestivalDef("steam-winter", "Steam 冬促", 12, 22, 0xFF3B82F6),
    PresetFestivalDef("new-year", "年货节", 1, 10, 0xFFEF4444),
    PresetFestivalDef("back-school", "开学季", 9, 1, 0xFF10B981),
)

/** 按指定年份生成内置购物节日期（年货节归属下一年 1 月） */
fun getPresetFestivalsForYear(year: Int): List<ShoppingFestival> {
    return PRESET_FESTIVAL_DEFS.map { def ->
        val dateYear = if (def.id == "new-year") year + 1 else year
        ShoppingFestival(def.id, def.name, LocalDate.of(dateYear, def.month, def.day).toString(), def.color)
    }
}

/**
 * 获取每个内置购物节"下一次发生"的日期：
 * 今年的日期 >= today 取今年，否则取明年。保证返回的日期永远不在过去。
 * （如年货节：1月初时下一次是几天后，12月时下一次是明年1月）
 */
fun getUpcomingPresetFestivals(today: LocalDate = LocalDate.now()): List<ShoppingFestival> {
    return PRESET_FESTIVAL_DEFS.map { def ->
        var date = LocalDate.of(today.year, def.month, def.day)
        if (date.isBefore(today)) date = date.plusYears(1)
        ShoppingFestival(def.id, def.name, date.toString(), def.color)
    }
}

/** 默认预设（每个节日解析到下一次发生的日期） */
val PRESET_FESTIVALS: List<ShoppingFestival>
    get() = getUpcomingPresetFestivals()

/** 颜色选项（用于创建自定义购物节） */
val FESTIVAL_COLOR_OPTIONS = listOf(
    0xFFEC4899,
    0xFFF59E0B,
    0xFF8B5CF6,
    0xFF06B6D4,
    0xFF3B82F6,
    0xFFEF4444,
    0xFF10B981,
    0xFF6366F1,
)

/**
 * 计算距离目标日期的天数。目标日期在今天返回 0，在过去返回负数，
 * 调用方需自行用 `in 0..n` 之类的区间判断过滤已过期的日期。
 */
fun getDaysUntil(dateStr: String, now: LocalDate = LocalDate.now()): Int {
    val format = DateTimeFormatter.ISO_LOCAL_DATE
    val target = LocalDate.parse(dateStr, format)
    return ChronoUnit.DAYS.between(now, target).toInt()
}
