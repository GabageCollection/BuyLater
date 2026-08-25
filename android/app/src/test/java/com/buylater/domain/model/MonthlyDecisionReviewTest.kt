package com.buylater.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class MonthlyDecisionReviewTest {

    private val now = Instant.parse("2026-07-18T12:00:00Z")

    @Test
    fun `只统计本月的记录和最终决策`() {
        val thisMonthBought = product(
            id = "bought",
            status = ProductStatus.BOUGHT,
            createdAt = Instant.parse("2026-07-02T00:00:00Z"),
            purchasedAt = Instant.parse("2026-07-10T00:00:00Z"),
        )
        val thisMonthAbandoned = product(
            id = "abandoned",
            status = ProductStatus.ABANDONED,
            createdAt = Instant.parse("2026-06-20T00:00:00Z"),
            lastActionAt = Instant.parse("2026-07-12T00:00:00Z"),
            coolingStartAt = Instant.parse("2026-07-01T00:00:00Z"),
            currentPrice = 199.0,
        )
        val oldAbandoned = product(
            id = "old",
            status = ProductStatus.ABANDONED,
            createdAt = Instant.parse("2026-06-01T00:00:00Z"),
            lastActionAt = Instant.parse("2026-06-05T00:00:00Z"),
            currentPrice = 999.0,
        )

        val result = getMonthlyDecisionReview(
            listOf(thisMonthBought, thisMonthAbandoned, oldAbandoned),
            now,
            ZoneId.of("UTC"),
        )

        assertEquals(1, result.recordedCount)
        assertEquals(1, result.boughtCount)
        assertEquals(1, result.abandonedCount)
        assertEquals(199.0, result.avoidedSpendingEstimate, 0.001)
        assertEquals(1, result.coolingAbandonedCount)
        assertEquals(100, result.coolingEffectRate)
    }

    private fun product(
        id: String,
        status: ProductStatus,
        createdAt: Instant,
        purchasedAt: Instant? = null,
        lastActionAt: Instant? = null,
        coolingStartAt: Instant? = null,
        currentPrice: Double? = null,
    ) = Product(
        id = id,
        title = id,
        reason = null,
        categoryId = "other",
        status = status,
        priority = Priority.OPTIONAL,
        purchaseStrategy = emptyList(),
        tags = emptyList(),
        currentPrice = currentPrice,
        targetPrice = null,
        platform = null,
        url = null,
        festivalId = null,
        reminderDate = null,
        coolingStartAt = coolingStartAt,
        coolingEndAt = null,
        seriesName = null,
        budgetGroupId = null,
        listIds = emptyList(),
        note = null,
        createdAt = createdAt,
        updatedAt = createdAt,
        purchasedAt = purchasedAt,
        purchasedPrice = null,
        abandonedReason = null,
        lastActionAt = lastActionAt,
    )
}
