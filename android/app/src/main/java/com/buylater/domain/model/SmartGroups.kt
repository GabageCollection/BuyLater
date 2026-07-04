package com.buylater.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * 智能分组枚举，用于将商品按业务规则自动归类。
 */
enum class SmartGroup(val title: String, val description: String) {
    IN_COOLING("冷静期中", "正在冷静，暂不急于决定"),
    THIS_WEEK_REVIEW("本周待复盘", "冷静期快结束或需要复盘"),
    THIS_WEEK_DECISION("本周需决策", "已经可以或需要做出决定"),
    LONG_TERM("长期关注", "暂时没有明确的购买条件"),
    RECENT("最近记录的", "最近新增或编辑的想法"),
    PRICE_REACHED("已达目标价", "当前价格已达到或低于目标价"),
}

/**
 * 根据商品当前状态返回其所属的智能分组集合。
 * 一个商品可能同时属于多个分组。
 */
fun getSmartGroups(
    product: Product,
    now: Instant = Instant.now(),
    festivals: List<ShoppingFestival> = PRESET_FESTIVALS
): Set<SmartGroup> {
    val groups = mutableSetOf<SmartGroup>()
    val effectiveStatus = getProductStatus(product, now)

    // 1. IN_COOLING: 当前有效状态为 COOLING
    if (effectiveStatus == ProductStatus.COOLING) {
        groups.add(SmartGroup.IN_COOLING)
    }

    // 3. THIS_WEEK_DECISION: 本周需要做出决定：
    //    - 有效状态为 REVIEW_DUE 或 READY_TO_BUY
    //    - COOLING 且冷静期在7天内结束
    //    - 提醒日期在7天内
    //    - 目标价已达成
    //    - 关联购物节在7天内
    if (effectiveStatus == ProductStatus.REVIEW_DUE ||
        effectiveStatus == ProductStatus.READY_TO_BUY ||
        (product.status == ProductStatus.COOLING && product.coolingEndAt != null && isWithinDays(product.coolingEndAt, now, 7)) ||
        (product.reminderDate != null && isWithinDays(product.reminderDate, now, 7)) ||
        product.isPriceReached ||
        (product.festivalId != null && festivals.any { festival -> festival.id == product.festivalId && getDaysUntil(festival.date) in 0..7 })
    ) {
        groups.add(SmartGroup.THIS_WEEK_DECISION)
    }

    // 4. THIS_WEEK_REVIEW: 本周值得再想想：
    //    - REVIEW_DUE 状态
    //    - COOLING 且冷静期在7天内结束
    if (effectiveStatus == ProductStatus.REVIEW_DUE ||
        (product.status == ProductStatus.COOLING && product.coolingEndAt != null && isWithinDays(product.coolingEndAt, now, 7))
    ) {
        groups.add(SmartGroup.THIS_WEEK_REVIEW)
    }

    // 4. RECENT: 非终态且 updatedAt 在最近7天内（含今天）
    if (!product.isTerminal() && isRecentWithinDays(product.updatedAt, now, 7)) {
        groups.add(SmartGroup.RECENT)
    }

    // 5. PRICE_REACHED: 非终态且 isPriceReached
    if (!product.isTerminal() && product.isPriceReached) {
        groups.add(SmartGroup.PRICE_REACHED)
    }

    // 6. LONG_TERM: 非终态，状态为 CAPTURED/WAITING_PRICE/WAITING_FESTIVAL，且 coolingEndAt 不在7天内、reminderDate 不在7天内、未达目标价
    if (!product.isTerminal() &&
        (product.status == ProductStatus.CAPTURED || product.status == ProductStatus.WAITING_PRICE || product.status == ProductStatus.WAITING_FESTIVAL) &&
        (product.coolingEndAt == null || !isWithinDays(product.coolingEndAt, now, 7)) &&
        (product.reminderDate == null || !isWithinDays(product.reminderDate, now, 7)) &&
        !product.isPriceReached
    ) {
        groups.add(SmartGroup.LONG_TERM)
    }

    return groups
}

/**
 * 返回商品当前最优先的分组原因说明。
 * 按优先级从高到低：目标价达成 > 冷静期即将结束 > 提醒日期临近 > 购物节临近。
 */
fun getGroupReason(product: Product, now: Instant = Instant.now(), festivals: List<ShoppingFestival> = PRESET_FESTIVALS): String? {
    // 优先级1：已达成目标价
    if (!product.isTerminal() && product.isPriceReached) {
        return "已达到目标价"
    }

    // 优先级2：coolingEndAt 在7天内
    val coolingEndAt = product.coolingEndAt
    if (coolingEndAt != null && !product.isTerminal()) {
        val days = daysBetween(now, coolingEndAt)
        if (days in 0..7) {
            return if (days == 0) "冷静期今天结束" else "冷静期还剩 ${days} 天"
        }
    }

    // 优先级3：reminderDate 在7天内
    val reminderDate = product.reminderDate
    if (reminderDate != null && !product.isTerminal()) {
        val days = daysBetween(now, reminderDate)
        if (days in 0..7) {
            return if (days == 0) "提醒日期今天到达" else "提醒日期在 ${days} 天内"
        }
    }

    // 优先级4：festivalId 对应购物节在7天内（含今天）
    val festivalId = product.festivalId
    if (festivalId != null && !product.isTerminal()) {
        val festival = festivals.find { it.id == festivalId }
        if (festival != null) {
            val days = getDaysUntil(festival.date)
            if (days in 0..7) {
                return "购物节快到了"
            }
        }
    }

    return null
}

/**
 * 判断目标时间是否在当前时间起未来 days 天内（含今天）。
 */
private fun isWithinDays(target: Instant, now: Instant, days: Int): Boolean {
    val diff = ChronoUnit.DAYS.between(
        LocalDate.ofInstant(now, ZoneId.systemDefault()),
        LocalDate.ofInstant(target, ZoneId.systemDefault())
    )
    return diff in 0..days
}

/**
 * 判断目标时间是否在当前时间过去 days 天内（含今天）。
 */
private fun isRecentWithinDays(target: Instant, now: Instant, days: Int): Boolean {
    val diff = ChronoUnit.DAYS.between(
        LocalDate.ofInstant(target, ZoneId.systemDefault()),
        LocalDate.ofInstant(now, ZoneId.systemDefault())
    )
    return diff in 0..days
}

/**
 * 计算两个 Instant 之间相差的天数（目标 - 当前，可能为负）。
 */
private fun daysBetween(now: Instant, target: Instant): Int {
    return ChronoUnit.DAYS.between(
        LocalDate.ofInstant(now, ZoneId.systemDefault()),
        LocalDate.ofInstant(target, ZoneId.systemDefault())
    ).toInt()
}
