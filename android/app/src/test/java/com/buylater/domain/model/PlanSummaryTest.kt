package com.buylater.domain.model

import com.buylater.testing.product
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class PlanSummaryTest {

    @Test
    fun `无终态商品时 hasHistory 为 false 且冷静放弃率为 null`() {
        val summary = summarizeRationalReview(
            listOf(product(id = "p1", status = ProductStatus.COOLING, targetPrice = 199.0))
        )
        assertFalse(summary.hasHistory)
        assertEquals(0, summary.abandonedCount)
        assertEquals(0, summary.boughtCount)
        assertNull(summary.cooledAbandonRatePercent)
    }

    @Test
    fun `复盘统计区分已知价格与未知价格并计算冷静后放弃率`() {
        val now = Instant.parse("2026-10-16T12:00:00Z")
        val summary = summarizeRationalReview(
            listOf(
                // 冷静后放弃，已知目标价
                product(id = "a1", status = ProductStatus.ABANDONED, targetPrice = 500.0, coolingStartAt = now),
                // 冷静后放弃，未知价格（不能按 ¥0 静默吞掉）
                product(id = "a2", status = ProductStatus.ABANDONED, coolingStartAt = now),
                // 未冷静直接放弃，仅填当前价
                product(id = "a3", status = ProductStatus.ABANDONED, currentPrice = 120.0),
                // 冷静后购买，实付价优先于计划价
                product(
                    id = "b1",
                    status = ProductStatus.BOUGHT,
                    targetPrice = 400.0,
                    purchasedPrice = 350.0,
                    coolingStartAt = now,
                ),
                // 购买且无任何价格
                product(id = "b2", status = ProductStatus.BOUGHT),
                // 活跃商品不计入历史复盘
                product(id = "active", status = ProductStatus.CAPTURED, targetPrice = 999.0),
            )
        )

        assertTrue(summary.hasHistory)
        assertEquals(3, summary.abandonedCount)
        assertEquals(620.0, summary.savedAmount, 0.01)
        assertEquals(1, summary.abandonedUnknownPriceCount)

        assertEquals(2, summary.boughtCount)
        assertEquals(350.0, summary.spentAmount, 0.01)
        assertEquals(1, summary.boughtUnknownPriceCount)

        // 冷静后做出终态决定的共 3 件（a1, a2, b1），其中 2 件放弃 → 66%
        assertEquals(3, summary.cooledDecidedCount)
        assertEquals(2, summary.cooledAbandonedCount)
        assertEquals(66, summary.cooledAbandonRatePercent)
    }

    @Test
    fun `双轨汇总统计正确区分活跃件数、待定件数、计划金额与未知价`() {
        val summary = summarizeTrack(
            listOf(
                product(id = "p1", status = ProductStatus.CAPTURED, currentPrice = 50.0),
                product(id = "p2", status = ProductStatus.REVIEW_DUE, targetPrice = 200.0),
                product(id = "p3", status = ProductStatus.WAITING_PRICE),
                product(id = "done", status = ProductStatus.BOUGHT, purchasedPrice = 999.0),
            )
        )

        assertEquals(3, summary.count)
        assertEquals(1, summary.dueCount)
        assertEquals(250.0, summary.plannedAmount, 0.01)
        assertEquals(1, summary.unknownPriceCount)
        assertFalse(summary.allUnknownPrice)
    }
}
