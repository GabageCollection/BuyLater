package com.buylater.domain.model

import com.buylater.data.local.FestivalDateStore
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

data class ShoppingFestival(
    val id: String,
    val name: String,
    val date: String,
    val emoji: String,
    val color: Long,
)

private val DEFAULT_FESTIVALS = listOf(
    ShoppingFestival("618", "618", "2026-06-18", "🛍️", 0xFFEC4899),
    ShoppingFestival("double11", "双11", "2026-11-11", "🎉", 0xFFF59E0B),
    ShoppingFestival("double12", "双12", "2026-12-12", "🎁", 0xFF8B5CF6),
    ShoppingFestival("steam-summer", "Steam 夏促", "2026-06-25", "☀️", 0xFF06B6D4),
    ShoppingFestival("steam-winter", "Steam 冬促", "2026-12-22", "❄️", 0xFF3B82F6),
    ShoppingFestival("new-year", "年货节", "2027-01-10", "🧧", 0xFFEF4444),
    ShoppingFestival("back-school", "开学季", "2026-09-01", "📚", 0xFF10B981),
)

/** 默认预设（用于显示名称列表等不需要日期的场景） */
val PRESET_FESTIVALS = DEFAULT_FESTIVALS

/**
 * 加载购物节列表：内置未被删除的 + 自定义的。
 * 如果用户为某购物节设置了自定义日期，使用自定义日期。
 */
fun loadPresetFestivals(store: FestivalDateStore?): List<ShoppingFestival> {
    if (store == null) return DEFAULT_FESTIVALS
    val builtIn = DEFAULT_FESTIVALS
        .map { f ->
            store.getCustomDate(f.id)?.let { f.copy(date = it) } ?: f
        }
    val custom = store.getCustomFestivals().map { c ->
        store.getCustomDate(c.id)?.let { c.copy(date = it) } ?: c
    }
    return builtIn + custom
}

/** 返回默认 emoji 和颜色列表用于创建自定义购物节 */
val FESTIVAL_EMOJI_OPTIONS = listOf(
    Pair("🛍️", 0xFFEC4899),
    Pair("🎉", 0xFFF59E0B),
    Pair("🎁", 0xFF8B5CF6),
    Pair("☀️", 0xFF06B6D4),
    Pair("❄️", 0xFF3B82F6),
    Pair("🧧", 0xFFEF4444),
    Pair("📚", 0xFF10B981),
    Pair("💡", 0xFF6366F1),
    Pair("🔥", 0xFFEF4444),
    Pair("⭐", 0xFFF59E0B),
    Pair("💎", 0xFF06B6D4),
    Pair("🎮", 0xFF8B5CF6),
)

fun getDaysUntil(dateStr: String): Int {
    val format = DateTimeFormatter.ISO_LOCAL_DATE
    val target = LocalDate.parse(dateStr, format)
    val now = LocalDate.now()
    return maxOf(0, ChronoUnit.DAYS.between(now, target).toInt())
}
