package com.buylater.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** 仅基于本地商品数据计算的月度决策摘要，不上传任何用户行为。 */
data class MonthlyDecisionReview(
    val recordedCount: Int = 0,
    val boughtCount: Int = 0,
    val abandonedCount: Int = 0,
    val avoidedSpendingEstimate: Double = 0.0,
    val coolingAbandonedCount: Int = 0,
) {
    val decidedCount: Int get() = boughtCount + abandonedCount
    val coolingEffectRate: Int
        get() = if (abandonedCount == 0) 0 else (coolingAbandonedCount * 100 / abandonedCount)
}

fun getMonthlyDecisionReview(
    products: List<Product>,
    now: Instant = Instant.now(),
    zoneId: ZoneId = ZoneId.systemDefault(),
): MonthlyDecisionReview {
    val monthStart = LocalDate.ofInstant(now, zoneId).withDayOfMonth(1)
    fun isInThisMonth(instant: Instant?): Boolean = instant != null &&
        !LocalDate.ofInstant(instant, zoneId).isBefore(monthStart)

    val bought = products.filter { it.status == ProductStatus.BOUGHT && isInThisMonth(it.purchasedAt) }
    val abandoned = products.filter { it.status == ProductStatus.ABANDONED && isInThisMonth(it.lastActionAt) }
    return MonthlyDecisionReview(
        recordedCount = products.count { isInThisMonth(it.createdAt) },
        boughtCount = bought.size,
        abandonedCount = abandoned.size,
        avoidedSpendingEstimate = abandoned.sumOf { it.currentPrice ?: it.targetPrice ?: 0.0 },
        coolingAbandonedCount = abandoned.count { it.coolingStartAt != null },
    )
}
