package com.buylater.domain.model

import java.time.Instant

data class Product(
    val id: String,
    val title: String,
    val reason: String?,                    // 新增：为什么想买
    val categoryId: String,
    val status: ProductStatus,
    val priority: Priority,
    val purchaseStrategy: List<PurchaseStrategy>,
    val tags: List<String>,
    val currentPrice: Double?,
    val targetPrice: Double?,
    val platform: String?,
    val url: String?,
    val festivalId: String?,
    val reminderDate: Instant?,
    val coolingStartAt: Instant?,
    val coolingEndAt: Instant?,
    val seriesName: String?,
    val budgetGroupId: String?,
    val listIds: List<String>,
    val note: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
    val purchasedAt: Instant?,
    val purchasedPrice: Double?,
    val abandonedReason: String?,
    val lastActionAt: Instant? = null,
) {
    /** 是否已达到目标价 */
    val isPriceReached: Boolean
        get() = currentPrice != null && targetPrice != null && currentPrice <= targetPrice

    /** 距离目标价还差多少 */
    val priceGap: Double?
        get() = if (currentPrice != null && targetPrice != null && currentPrice > targetPrice) {
            currentPrice - targetPrice
        } else null

    /** 降价目标百分比 */
    val priceDropPercent: Int?
        get() = if (currentPrice != null && targetPrice != null && currentPrice > targetPrice) {
            ((currentPrice - targetPrice) / currentPrice * 100).toInt()
        } else null
}
