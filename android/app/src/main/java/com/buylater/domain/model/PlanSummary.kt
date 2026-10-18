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
