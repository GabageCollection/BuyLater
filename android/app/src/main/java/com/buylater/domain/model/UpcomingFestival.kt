package com.buylater.domain.model

/**
 * 即将到来的购物节展示项
 */
data class UpcomingFestival(
    val festival: ShoppingFestival,
    val daysUntil: Int,
    val productCount: Int,
    val currentTotal: Double,
    val targetTotal: Double,
)
