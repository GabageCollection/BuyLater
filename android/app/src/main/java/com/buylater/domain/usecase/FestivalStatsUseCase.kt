package com.buylater.domain.usecase

import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.ShoppingFestival
import javax.inject.Inject

data class FestivalStats(
    val products: List<Product>,
    val itemCount: Int,
    val currentTotal: Double,
    val targetTotal: Double,
    val purchasedTotal: Double,
)

class FestivalStatsUseCase @Inject constructor() {
    fun byFestival(products: List<Product>, festival: ShoppingFestival): FestivalStats {
        val items = products.filter { it.festivalId == festival.id }
        return statsFor(items)
    }

    fun byCategory(products: List<Product>, category: ProductCategory): FestivalStats =
        statsFor(products.filter { it.categoryId == category.id })

    fun byStatus(products: List<Product>, status: ProductStatus): FestivalStats =
        statsFor(products.filter { it.status == status })

    private fun statsFor(items: List<Product>): FestivalStats {
        val purchased = items.filter { it.status == ProductStatus.PURCHASED }
        return FestivalStats(
            products = items,
            itemCount = items.size,
            currentTotal = items.sumOf { it.currentPrice ?: 0.0 },
            targetTotal = items.sumOf { it.targetPrice ?: it.currentPrice ?: 0.0 },
            purchasedTotal = purchased.sumOf { it.purchasedPrice ?: it.currentPrice ?: 0.0 },
        )
    }
}
