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

/**
 * 计算距离目标日期的天数。目标日期在今天返回 0，在过去返回负数，
 * 调用方需自行用 `in 0..n` 之类的区间判断过滤已过期的日期。
 */
fun getDaysUntil(dateStr: String, now: LocalDate = LocalDate.now()): Int {
    val format = DateTimeFormatter.ISO_LOCAL_DATE
    val target = LocalDate.parse(dateStr, format)
    return ChronoUnit.DAYS.between(now, target).toInt()
}

/**
 * 判断某个商品所绑定的内置购物节是否已经发生（到达或过去）。
 *
 * 内置购物节只有月日（如 6/18），[getUpcomingPresetFestivals] 保证返回的日期在未来，
 * 导致 618 当天过后日期会自动滚到明年（如 6/19 变成次年 6/18）。
 * 对某个具体商品而言，它所等待的是创建时间之后对应的首个发生：
 * - 2026-05-01 创建的商品绑定 618，目标是 2026-06-18；到了 2026-06-19 该节日已到达。
 * - 2026-07-01 创建的商品绑定 618，目标是 2027-06-18；在 2026-07-02 该节日未到达。
 */
fun isPresetFestivalArrivedForProduct(
    festivalId: String,
    createdAt: LocalDate,
    today: LocalDate = LocalDate.now(),
): Boolean {
    val def = PRESET_FESTIVAL_DEFS.find { it.id == festivalId } ?: return false
    // 商品创建年份对应的节日日期
    val inCreatedYear = LocalDate.of(createdAt.year, def.month, def.day)
    // 1. 若商品在创建年的节日当天或之前创建，且该节日 <= today，说明已经到达
    if (!inCreatedYear.isBefore(createdAt) && !inCreatedYear.isAfter(today)) {
        return true
    }
    // 2. 若跨年且当前年份的该节日也已发生（商品创建更早，例如前年创建）
    val inCurrentYear = LocalDate.of(today.year, def.month, def.day)
    if (!inCurrentYear.isBefore(createdAt) && !inCurrentYear.isAfter(today)) {
        return true
    }
    return false
}
