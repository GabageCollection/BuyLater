package com.buylater.domain.model

data class BudgetSummary(val planned: Double, val unknownCount: Int, val percentage: Int, val overBy: Double)

fun summarizeBudget(products: List<Product>, cap: Double?): BudgetSummary {
    val active = products.filter { it.isActive() }
    val amount = active.sumOf { it.plannedPrice ?: 0.0 }
    val percent = when {
        cap == null -> 0
        cap <= 0 -> if (amount > 0) 100 else 0
        else -> (amount / cap * 100).coerceIn(0.0, 100.0).toInt()
    }
    return BudgetSummary(amount, active.count { it.plannedPrice == null }, percent,
        if (cap == null) 0.0 else (amount - cap).coerceAtLeast(0.0))
}

fun Product.categoryName(): String = if (categoryId.startsWith("custom_")) {
    categoryId.removePrefix("custom_")
} else ProductCategory.fromId(categoryId).displayName

fun Product.isWaiting(): Boolean = status in setOf(
    ProductStatus.COOLING, ProductStatus.WAITING_PRICE, ProductStatus.WAITING_FESTIVAL, ProductStatus.WAITING_DATE,
)

/** 双轨汇总统计（需要买 / 再想想），未知价格单列计数，不按 ¥0 估算。 */
data class TrackSummary(
    val count: Int = 0,
    val dueCount: Int = 0,
    val plannedAmount: Double = 0.0,
    val unknownPriceCount: Int = 0,
) {
    val allUnknownPrice: Boolean get() = count > 0 && unknownPriceCount == count
}

fun summarizeTrack(products: List<Product>): TrackSummary {
    val active = products.filter { it.isActive() }
    val due = active.count { it.status == ProductStatus.REVIEW_DUE || it.status == ProductStatus.READY_TO_BUY }
    return TrackSummary(
        count = active.size,
        dueCount = due,
        plannedAmount = active.sumOf { it.plannedPrice ?: 0.0 },
        unknownPriceCount = active.count { it.plannedPrice == null },
    )
}

data class RationalReviewSummary(
    val abandonedCount: Int = 0,
    val savedAmount: Double = 0.0,
    val abandonedUnknownPriceCount: Int = 0,
    val boughtCount: Int = 0,
    val spentAmount: Double = 0.0,
    val boughtUnknownPriceCount: Int = 0,
    val cooledDecidedCount: Int = 0,
    val cooledAbandonedCount: Int = 0,
) {
    val hasHistory: Boolean get() = abandonedCount > 0 || boughtCount > 0
    val cooledAbandonRatePercent: Int?
        get() = if (cooledDecidedCount > 0) (cooledAbandonedCount * 100 / cooledDecidedCount) else null
}

/** 汇总历史决策（已放弃 / 已购买），未知价格单列计数，不按 ¥0 估算。 */
fun summarizeRationalReview(products: List<Product>): RationalReviewSummary {
    val abandoned = products.filter { it.status == ProductStatus.ABANDONED }
    val bought = products.filter { it.status == ProductStatus.BOUGHT }
    val cooledDecided = (abandoned + bought).filter { it.coolingStartAt != null }
    return RationalReviewSummary(
        abandonedCount = abandoned.size,
        savedAmount = abandoned.sumOf { it.plannedPrice ?: 0.0 },
        abandonedUnknownPriceCount = abandoned.count { it.plannedPrice == null },
        boughtCount = bought.size,
        spentAmount = bought.sumOf { (it.purchasedPrice ?: it.plannedPrice) ?: 0.0 },
        boughtUnknownPriceCount = bought.count { it.purchasedPrice == null && it.plannedPrice == null },
        cooledDecidedCount = cooledDecided.size,
        cooledAbandonedCount = cooledDecided.count { it.status == ProductStatus.ABANDONED },
    )
}
