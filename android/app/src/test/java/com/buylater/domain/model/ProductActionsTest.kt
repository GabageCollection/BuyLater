package com.buylater.domain.model

import com.buylater.testing.product
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class ProductActionsTest {
    private val now = Instant.parse("2026-10-16T12:00:00Z")
    private fun actions(status: ProductStatus) = getAvailableActions(product(status = status,
        coolingEndAt = if (status == ProductStatus.COOLING) now.plusSeconds(86_400L) else null,
        currentPrice = if (status == ProductStatus.READY_TO_BUY) 90.0 else null,
        targetPrice = if (status == ProductStatus.READY_TO_BUY) 100.0 else null), now, emptyList())

    @Test fun `记录中有开始冷静的主操作及购买出口`() {
        val items = actions(ProductStatus.CAPTURED)
        assertEquals(ProductAction.CoolAgain, items.first().action)
        assertTrue(items.any { it.action == ProductAction.MarkAsBought })
    }
    @Test fun `冷静中不突出跳过或购买`() {
        val items = actions(ProductStatus.COOLING)
        assertEquals(ProductAction.EditConditions, items.first().action)
        assertFalse(items.first { it.action == ProductAction.SkipCooling }.isPrimary)
    }
    @Test fun `等待价格以调整计划为主操作`() {
        assertEquals(ProductAction.EditConditions, actions(ProductStatus.WAITING_PRICE).first().action)
    }
    @Test fun `等待购物节以调整计划为主操作`() {
        assertEquals(ProductAction.EditConditions, actions(ProductStatus.WAITING_FESTIVAL).first().action)
    }
    @Test fun `等待日期可修改计划且保留购买记录入口`() {
        val items = getAvailableActions(product(reminderDate = now.plusSeconds(86400)), now, emptyList())
        assertEquals(ProductAction.EditConditions, items.first().action)
        assertTrue(items.any { it.action == ProductAction.MarkAsBought })
    }
    @Test fun `待复盘可确认购买和继续冷静`() {
        assertEquals(ProductAction.MarkAsBought, actions(ProductStatus.REVIEW_DUE).first().action)
        assertTrue(actions(ProductStatus.REVIEW_DUE).any { it.action == ProductAction.CoolAgain })
    }
    @Test fun `条件达成可标记购买`() {
        assertEquals(ProductAction.MarkAsBought, actions(ProductStatus.READY_TO_BUY).first().action)
    }
    @Test fun `终态可以重新记录或删除`() {
        for (status in listOf(ProductStatus.BOUGHT, ProductStatus.ABANDONED)) {
            assertEquals(listOf(ProductAction.ReCapture, ProductAction.DeleteProduct), actions(status).map { it.action })
        }
    }
    @Test fun `所有状态恰有一个主操作并能删除`() {
        ProductStatus.entries.forEach { status ->
            assertEquals(1, actions(status).count { it.isPrimary })
            assertTrue(actions(status).any { it.action == ProductAction.DeleteProduct })
        }
    }
    @Test fun `自定义购物节到期可进入决策`() {
        val items = getAvailableActions(product(festivalId = "custom_f"), now,
            listOf(ShoppingFestival("custom_f", "自定义", "2026-10-16", 0)))
        assertEquals(ProductAction.MarkAsBought, items.first().action)
    }
    @Test fun `冷静期结束后显示回顾操作`() {
        val items = getAvailableActions(product(status = ProductStatus.COOLING, coolingEndAt = now.minusSeconds(1)), now, emptyList())
        assertEquals(ProductAction.MarkAsBought, items.first().action)
    }
    @Test fun `需要买活跃商品主操作为购买且提供转入再想想`() {
        val items = getAvailableActions(product(intent = PurchaseIntent.NEED, status = ProductStatus.CAPTURED), now, emptyList())
        assertEquals(ProductAction.MarkAsBought, items.first { it.isPrimary }.action)
        assertTrue(items.any { it.action == ProductAction.SwitchToWant && !it.isPrimary })
    }
    @Test fun `再想想活跃商品提供转入需要买入口`() {
        val items = actions(ProductStatus.COOLING)
        assertTrue(items.any { it.action == ProductAction.SwitchToNeed && !it.isPrimary })
    }
}
