package com.buylater.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * 商品的两层决策分区结果：本周需决策 + 其余商品。
 * [decision] 与 [rest] 互斥（同一商品只出现一次），各自按 updatedAt 倒序。
 */
data class DecisionPartition(val decision: List<Product>, val rest: List<Product>)

/**
 * 把商品划分为"本周需决策"与"其余"两层。
 *
 * 进入 [DecisionPartition.decision] 的条件（满足其一即可）：
 * - 有效状态为 REVIEW_DUE 或 READY_TO_BUY
 * - 提醒日期在未来 7 天内
 * - 当前价格已达到或低于目标价
 * - 关联购物节在未来 7 天内
 *
 * 其余商品进入 [DecisionPartition.rest]，保持传入顺序。
 * 注意 [festivals] 必须传入合并后的节日列表（含自定义节与改过日期的内置节），
 * 否则会回落到内置预设。
 */
fun partitionDecisionDue(
    products: List<Product>,
    now: Instant = Instant.now(),
    festivals: List<ShoppingFestival> = PRESET_FESTIVALS,
): DecisionPartition {
    val decision = mutableListOf<Product>()
    val rest = mutableListOf<Product>()
    products.forEach { product ->
        val effectiveStatus = getProductStatus(product, now, festivals)
        val isDecision = effectiveStatus == ProductStatus.REVIEW_DUE ||
            effectiveStatus == ProductStatus.READY_TO_BUY ||
            (product.reminderDate != null && isWithinDays(product.reminderDate, now, 7)) ||
            product.isPriceReached ||
            (product.festivalId != null && festivals.any { festival ->
                festival.id == product.festivalId && getDaysUntil(festival.date, today(now)) in 0..7
            })
        if (isDecision) decision.add(product) else rest.add(product)
    }
    return DecisionPartition(
        decision = decision.sortedByDescending { it.updatedAt },
        rest = rest.sortedByDescending { it.updatedAt },
    )
}

/** 判断目标时间是否在当前时间起未来 days 天内（含今天）。 */
private fun isWithinDays(target: Instant, now: Instant, days: Int): Boolean =
    daysBetweenLocal(now, target) in 0..days

/** 两个 Instant 之间相差的天数（目标 - 当前，可能为负），按本地日期计。 */
private fun daysBetweenLocal(from: Instant, to: Instant): Int =
    ChronoUnit.DAYS.between(toLocalDate(from), toLocalDate(to)).toInt()

private fun toLocalDate(instant: Instant): LocalDate =
    instant.toLocalDate()

private fun today(now: Instant): LocalDate = toLocalDate(now)
