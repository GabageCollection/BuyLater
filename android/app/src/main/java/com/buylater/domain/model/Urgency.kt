package com.buylater.domain.model

import java.time.Instant
import java.time.temporal.ChronoUnit

private const val DAYS_IN_WEEK = 7

/**
 * 决策紧迫度分组
 */
enum class UrgencyGroup(val title: String, val description: String) {
    THIS_WEEK("本周需决策", "冷静期结束或提醒日期在 7 天内"),
    COOLING("冷静期中", "正在冷静，暂不急于决定"),
    WAITING("等待降价/购物节", "有明确目标价或购物节"),
    LONG_TERM("长期关注", "暂时没有明确购买条件"),
}

/**
 * 商品决策紧迫度分数：分数越高越紧迫。
 */
fun Product.urgencyScore(): Int {
    val now = Instant.now()
    var score = 0

    // 冷静期即将结束：按剩余天数加权
    coolingEndAt?.let { end ->
        val daysUntil = ChronoUnit.DAYS.between(now, end).coerceAtLeast(0)
        if (daysUntil <= DAYS_IN_WEEK) score += (DAYS_IN_WEEK - daysUntil.toInt()) * 10 + 50
    }

    // 提醒日期临近
    reminderDate?.let { reminder ->
        val daysUntil = ChronoUnit.DAYS.between(now, reminder).coerceAtLeast(0)
        if (daysUntil <= DAYS_IN_WEEK) score += (DAYS_IN_WEEK - daysUntil.toInt()) * 10 + 40
    }

    // 目标价已达成：非常紧迫
    if (isPriceReached) score += 80

    // 优先级越高越紧迫
    score += priority.stars * 5

    // 有目标价或购物节但还没达到：中等紧迫
    if (targetPrice != null && !isPriceReached) score += 20
    if (festivalId != null) score += 15

    return score
}

/**
 * 将商品映射到决策紧迫度分组。
 */
fun Product.toUrgencyGroup(): UrgencyGroup {
    val now = Instant.now()

    val coolingEndsSoon = coolingEndAt?.let {
        ChronoUnit.DAYS.between(now, it) in 0L..DAYS_IN_WEEK.toLong()
    } == true
    val reminderSoon = reminderDate?.let {
        ChronoUnit.DAYS.between(now, it) in 0L..DAYS_IN_WEEK.toLong()
    } == true

    if (coolingEndsSoon || reminderSoon || isPriceReached) {
        return UrgencyGroup.THIS_WEEK
    }

    if (status == ProductStatus.COOLING) {
        return UrgencyGroup.COOLING
    }

    if (targetPrice != null || festivalId != null || reminderDate != null) {
        return UrgencyGroup.WAITING
    }

    return UrgencyGroup.LONG_TERM
}
