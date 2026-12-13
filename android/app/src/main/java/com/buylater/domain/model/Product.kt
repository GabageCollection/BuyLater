package com.buylater.domain.model

import java.time.Instant

data class Product(
    val id: String,
    val title: String,
    val createdAt: Instant,
    val updatedAt: Instant,
    val intent: PurchaseIntent = PurchaseIntent.WANT,
    val reason: String? = null,                    // 为什么想买 / 备注
    val categoryId: String = ProductCategory.OTHER.id,
    val status: ProductStatus = ProductStatus.CAPTURED,
    val priority: Priority = Priority.OPTIONAL,
    val tags: List<String> = emptyList(),
    val currentPrice: Double? = null,
    val targetPrice: Double? = null,
    val platform: String? = null,
    val url: String? = null,
    val festivalId: String? = null,
    val reminderDate: Instant? = null,
    val coolingStartAt: Instant? = null,
    val coolingEndAt: Instant? = null,
    val seriesName: String? = null,
    val listIds: List<String> = emptyList(),
    val note: String? = null,
    val purchasedAt: Instant? = null,
    val purchasedPrice: Double? = null,
    val abandonedReason: String? = null,
    val festivalDate: String? = null,
) {
    val plannedPrice: Double? get() = targetPrice?.takeIf { it.isFinite() && it >= 0 }
        ?: currentPrice?.takeIf { it.isFinite() && it >= 0 }
    /** 是否已达到目标价 */
    val isPriceReached: Boolean
        get() = currentPrice != null && targetPrice != null && currentPrice <= targetPrice

    /** 距离目标价还差多少 */
    val priceGap: Double?
        get() = if (currentPrice != null && targetPrice != null && currentPrice > targetPrice) {
            currentPrice - targetPrice
        } else null
}
