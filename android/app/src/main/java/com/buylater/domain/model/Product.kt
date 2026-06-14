package com.buylater.domain.model

import java.time.Instant

data class Product(
    val id: String,
    val name: String,
    val category: ProductCategory,
    val status: ProductStatus,
    val currentPrice: Double?,
    val targetPrice: Double?,
    val tags: List<String>,
    val festivalTags: List<String>,
    val targetDate: Instant?,
    val releaseDate: Instant?,
    val coolingDays: Int?,
    val coolingStart: Instant?,
    val series: String?,
    val note: String?,
    val imagePath: String?,
    val link: String?,
    val priority: Int,
    val actualPrice: Double?,
    val purchasedAt: Instant?,
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    val isPriceReached: Boolean
        get() = currentPrice != null && targetPrice != null && currentPrice <= targetPrice
}
