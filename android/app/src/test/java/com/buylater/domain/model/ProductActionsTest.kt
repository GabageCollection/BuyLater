package com.buylater.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class ProductActionsTest {

    private fun makeProduct(
        status: ProductStatus,
        coolingEndAt: Instant? = null,
        reminderDate: Instant? = null
    ): Product {
        val now = Instant.now()
        return Product(
            id = "test",
            title = "Test",
            reason = null,
            categoryId = "other",
            status = status,
            priority = Priority.OPTIONAL,
            purchaseStrategy = emptyList(),
            tags = emptyList(),
            currentPrice = null,
            targetPrice = null,
            platform = null,
            url = null,
            festivalId = null,
            reminderDate = reminderDate,
            coolingStartAt = if (coolingEndAt != null) now else null,
            coolingEndAt = coolingEndAt,
            seriesName = null,
            budgetGroupId = null,
            listIds = emptyList(),
            note = null,
            createdAt = now,
            updatedAt = now,
            purchasedAt = null,
            purchasedPrice = null,
            abandonedReason = null
        )
    }

    @Test
    fun `cooling 状态返回继续等待主按钮和次按钮`() {
        val product = makeProduct(
            status = ProductStatus.COOLING,
            coolingEndAt = Instant.now().plusSeconds(86400) // 未过期
        )
        val actions = getAvailableActions(product)
        assertEquals(3, actions.size)
        assertEquals(ProductAction.ContinueWaiting, actions[0].action)
        assertEquals(true, actions[0].isPrimary)
        assertEquals(ProductAction.SkipCooling, actions[1].action)
        assertEquals(ProductAction.EditConditions, actions[2].action)
    }

    @Test
    fun `cooling 过期后表现为 review_due`() {
        val product = makeProduct(
            status = ProductStatus.COOLING,
            coolingEndAt = Instant.now().minusSeconds(1) // 已过期
        )
        val actions = getAvailableActions(product)
        assertEquals(ProductAction.MarkAsBought, actions[0].action)
        assertEquals(true, actions[0].isPrimary)
        assertEquals(ProductAction.Abandon, actions[1].action)
        assertEquals(ProductAction.CoolAgain, actions[2].action)
        assertEquals(ProductAction.WaitForPrice, actions[3].action)
        assertEquals(ProductAction.WaitForFestival, actions[4].action)
        assertEquals(ProductAction.ContinueWaiting, actions[5].action)
    }

    @Test
    fun `review_due 状态返回正确操作`() {
        val product = makeProduct(status = ProductStatus.REVIEW_DUE)
        val actions = getAvailableActions(product)
        assertEquals(6, actions.size)
        assertEquals(ProductAction.MarkAsBought, actions[0].action)
        assertEquals(true, actions[0].isPrimary)
        assertEquals(ProductAction.Abandon, actions[1].action)
        assertEquals(ProductAction.CoolAgain, actions[2].action)
        assertEquals(ProductAction.WaitForPrice, actions[3].action)
        assertEquals(ProductAction.WaitForFestival, actions[4].action)
        assertEquals(ProductAction.ContinueWaiting, actions[5].action)
    }

    @Test
    fun `waiting_price 状态返回继续等待主按钮`() {
        val product = makeProduct(status = ProductStatus.WAITING_PRICE)
        val actions = getAvailableActions(product)
        assertEquals(3, actions.size)
        assertEquals(ProductAction.ContinueWaiting, actions[0].action)
        assertEquals(true, actions[0].isPrimary)
        assertEquals(ProductAction.Abandon, actions[1].action)
        assertEquals(ProductAction.WaitForFestival, actions[2].action)
    }

    @Test
    fun `waiting_festival 状态返回继续等待主按钮`() {
        val product = makeProduct(status = ProductStatus.WAITING_FESTIVAL)
        val actions = getAvailableActions(product)
        assertEquals(4, actions.size)
        assertEquals(ProductAction.ContinueWaiting, actions[0].action)
        assertEquals(true, actions[0].isPrimary)
        assertEquals(ProductAction.WaitForPrice, actions[1].action)
        assertEquals(ProductAction.BuyEarly, actions[2].action)
        assertEquals(ProductAction.Abandon, actions[3].action)
    }

    @Test
    fun `ready_to_buy 状态返回标记已购买主按钮`() {
        val product = makeProduct(status = ProductStatus.READY_TO_BUY)
        val actions = getAvailableActions(product)
        assertEquals(3, actions.size)
        assertEquals(ProductAction.MarkAsBought, actions[0].action)
        assertEquals(true, actions[0].isPrimary)
        assertEquals(ProductAction.ContinueWaiting, actions[1].action)
        assertEquals(ProductAction.Abandon, actions[2].action)
    }

    @Test
    fun `bought 状态返回重新想买和删除`() {
        val product = makeProduct(status = ProductStatus.BOUGHT)
        val actions = getAvailableActions(product)
        assertEquals(2, actions.size)
        assertEquals(ProductAction.ReCapture, actions[0].action)
        assertEquals(false, actions[0].isPrimary)
        assertEquals(ProductAction.DeleteProduct, actions[1].action)
    }

    @Test
    fun `abandoned 状态返回重新想买和删除`() {
        val product = makeProduct(status = ProductStatus.ABANDONED)
        val actions = getAvailableActions(product)
        assertEquals(2, actions.size)
        assertEquals(ProductAction.ReCapture, actions[0].action)
        assertEquals(ProductAction.DeleteProduct, actions[1].action)
    }

    @Test
    fun `captured 状态返回继续等待主按钮和编辑条件`() {
        val product = makeProduct(status = ProductStatus.CAPTURED)
        val actions = getAvailableActions(product)
        assertEquals(2, actions.size)
        assertEquals(ProductAction.ContinueWaiting, actions[0].action)
        assertEquals(true, actions[0].isPrimary)
        assertEquals(ProductAction.EditConditions, actions[1].action)
    }
}
