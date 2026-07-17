package com.buylater.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class ProductStatusRulesTest {

    private val now = Instant.parse("2026-07-04T12:00:00Z")
    private val yesterday = Instant.parse("2026-07-03T12:00:00Z")
    private val tomorrow = Instant.parse("2026-07-05T12:00:00Z")

    private fun createProduct(
        status: ProductStatus = ProductStatus.CAPTURED,
        coolingEndAt: Instant? = null,
        reminderDate: Instant? = null,
        festivalId: String? = null,
        currentPrice: Double? = null,
        targetPrice: Double? = null,
    ): Product {
        return Product(
            id = "test-id",
            title = "Test Product",
            reason = null,
            categoryId = "game",
            status = status,
            priority = Priority.MUST_BUY,
            purchaseStrategy = emptyList(),
            tags = emptyList(),
            currentPrice = currentPrice,
            targetPrice = targetPrice,
            platform = null,
            url = null,
            festivalId = festivalId,
            reminderDate = reminderDate,
            coolingStartAt = null,
            coolingEndAt = coolingEndAt,
            seriesName = null,
            budgetGroupId = null,
            listIds = emptyList(),
            note = null,
            createdAt = now,
            updatedAt = now,
            purchasedAt = null,
            purchasedPrice = null,
            abandonedReason = null,
            lastActionAt = null,
        )
    }

    // region getProductStatus - 终态测试

    @Test
    fun `getProductStatus BOUGHT returns BOUGHT`() {
        val product = createProduct(status = ProductStatus.BOUGHT)
        assertEquals(ProductStatus.BOUGHT, getProductStatus(product, now))
    }

    @Test
    fun `getProductStatus ABANDONED returns ABANDONED`() {
        val product = createProduct(status = ProductStatus.ABANDONED)
        assertEquals(ProductStatus.ABANDONED, getProductStatus(product, now))
    }

    // endregion

    // region getProductStatus - COOLING 测试

    @Test
    fun `getProductStatus COOLING with null coolingEndAt returns COOLING`() {
        val product = createProduct(status = ProductStatus.COOLING, coolingEndAt = null)
        assertEquals(ProductStatus.COOLING, getProductStatus(product, now))
    }

    @Test
    fun `getProductStatus COOLING with future coolingEndAt returns COOLING`() {
        val product = createProduct(status = ProductStatus.COOLING, coolingEndAt = tomorrow)
        assertEquals(ProductStatus.COOLING, getProductStatus(product, now))
    }

    @Test
    fun `getProductStatus COOLING with past coolingEndAt returns REVIEW_DUE`() {
        val product = createProduct(status = ProductStatus.COOLING, coolingEndAt = yesterday)
        assertEquals(ProductStatus.REVIEW_DUE, getProductStatus(product, now))
    }

    @Test
    fun `getProductStatus COOLING with exactly now coolingEndAt returns REVIEW_DUE`() {
        val product = createProduct(status = ProductStatus.COOLING, coolingEndAt = now)
        assertEquals(ProductStatus.REVIEW_DUE, getProductStatus(product, now))
    }

    // endregion

    // region getProductStatus - 价格达成测试

    @Test
    fun `getProductStatus WAITING_PRICE with price reached returns READY_TO_BUY`() {
        val product = createProduct(status = ProductStatus.WAITING_PRICE, currentPrice = 80.0, targetPrice = 100.0)
        assertEquals(ProductStatus.READY_TO_BUY, getProductStatus(product, now))
    }

    @Test
    fun `getProductStatus CAPTURED with price reached returns READY_TO_BUY`() {
        val product = createProduct(status = ProductStatus.CAPTURED, currentPrice = 80.0, targetPrice = 100.0)
        assertEquals(ProductStatus.READY_TO_BUY, getProductStatus(product, now))
    }

    // endregion

    // region getProductStatus - reminderDate 测试

    @Test
    fun `getProductStatus with past reminderDate returns READY_TO_BUY`() {
        val product = createProduct(status = ProductStatus.CAPTURED, reminderDate = yesterday)
        assertEquals(ProductStatus.READY_TO_BUY, getProductStatus(product, now))
    }

    @Test
    fun `getProductStatus with exactly now reminderDate returns READY_TO_BUY`() {
        val product = createProduct(status = ProductStatus.CAPTURED, reminderDate = now)
        assertEquals(ProductStatus.READY_TO_BUY, getProductStatus(product, now))
    }

    @Test
    fun `getProductStatus with future reminderDate returns original status`() {
        val product = createProduct(status = ProductStatus.CAPTURED, reminderDate = tomorrow)
        assertEquals(ProductStatus.CAPTURED, getProductStatus(product, now))
    }

    // endregion

    // region getProductStatus - 其他状态

    @Test
    fun `getProductStatus WAITING_FESTIVAL returns original status`() {
        val product = createProduct(status = ProductStatus.WAITING_FESTIVAL)
        assertEquals(ProductStatus.WAITING_FESTIVAL, getProductStatus(product, now))
    }

    @Test
    fun `getProductStatus READY_TO_BUY returns original status`() {
        val product = createProduct(status = ProductStatus.READY_TO_BUY)
        assertEquals(ProductStatus.READY_TO_BUY, getProductStatus(product, now))
    }

    // endregion

    // region isTerminal

    @Test
    fun `isTerminal BOUGHT returns true`() {
        assertTrue(createProduct(status = ProductStatus.BOUGHT).isTerminal())
    }

    @Test
    fun `isTerminal ABANDONED returns true`() {
        assertTrue(createProduct(status = ProductStatus.ABANDONED).isTerminal())
    }

    @Test
    fun `isTerminal CAPTURED returns false`() {
        assertFalse(createProduct(status = ProductStatus.CAPTURED).isTerminal())
    }

    @Test
    fun `isTerminal COOLING returns false`() {
        assertFalse(createProduct(status = ProductStatus.COOLING).isTerminal())
    }

    @Test
    fun `isTerminal REVIEW_DUE returns false`() {
        assertFalse(createProduct(status = ProductStatus.REVIEW_DUE).isTerminal())
    }

    @Test
    fun `isTerminal WAITING_PRICE returns false`() {
        assertFalse(createProduct(status = ProductStatus.WAITING_PRICE).isTerminal())
    }

    @Test
    fun `isTerminal WAITING_FESTIVAL returns false`() {
        assertFalse(createProduct(status = ProductStatus.WAITING_FESTIVAL).isTerminal())
    }

    @Test
    fun `isTerminal READY_TO_BUY returns false`() {
        assertFalse(createProduct(status = ProductStatus.READY_TO_BUY).isTerminal())
    }

    // endregion

    // region isReadyConditionMet

    @Test
    fun `isReadyConditionMet BOUGHT returns false`() {
        assertFalse(createProduct(status = ProductStatus.BOUGHT, currentPrice = 100.0, targetPrice = 200.0).isReadyConditionMet(now))
    }

    @Test
    fun `isReadyConditionMet ABANDONED returns false`() {
        assertFalse(createProduct(status = ProductStatus.ABANDONED, currentPrice = 100.0, targetPrice = 200.0).isReadyConditionMet(now))
    }

    @Test
    fun `isReadyConditionMet with price reached returns true`() {
        assertTrue(createProduct(currentPrice = 100.0, targetPrice = 200.0).isReadyConditionMet(now))
    }

    @Test
    fun `isReadyConditionMet with price not reached returns false`() {
        assertFalse(createProduct(currentPrice = 200.0, targetPrice = 100.0).isReadyConditionMet(now))
    }

    @Test
    fun `isReadyConditionMet with null prices returns false`() {
        assertFalse(createProduct(currentPrice = null, targetPrice = null).isReadyConditionMet(now))
    }

    @Test
    fun `isReadyConditionMet with reminderDate passed returns true`() {
        assertTrue(createProduct(reminderDate = yesterday).isReadyConditionMet(now))
    }

    @Test
    fun `isReadyConditionMet with reminderDate exactly now returns true`() {
        assertTrue(createProduct(reminderDate = now).isReadyConditionMet(now))
    }

    @Test
    fun `isReadyConditionMet with future reminderDate returns false`() {
        assertFalse(createProduct(reminderDate = tomorrow).isReadyConditionMet(now))
    }

    @Test
    fun `isReadyConditionMet with festival today returns true`() {
        val todayStr = LocalDate.ofInstant(now, ZoneId.systemDefault()).toString()
        val festival = ShoppingFestival("test-festival", "Test", todayStr, 0xFF000000)
        assertTrue(createProduct(festivalId = "test-festival").isReadyConditionMet(now, listOf(festival)))
    }

    @Test
    fun `isReadyConditionMet with past festival returns true`() {
        val pastDate = LocalDate.ofInstant(now, ZoneId.systemDefault()).minusDays(1).toString()
        val festival = ShoppingFestival("test-festival", "Test", pastDate, 0xFF000000)
        assertTrue(createProduct(festivalId = "test-festival").isReadyConditionMet(now, listOf(festival)))
    }

    @Test
    fun `isReadyConditionMet with future festival returns false`() {
        val futureDate = LocalDate.ofInstant(now, ZoneId.systemDefault()).plusDays(1).toString()
        val festival = ShoppingFestival("test-festival", "Test", futureDate, 0xFF000000)
        assertFalse(createProduct(festivalId = "test-festival").isReadyConditionMet(now, listOf(festival)))
    }

    @Test
    fun `isReadyConditionMet with unknown festival returns false`() {
        assertFalse(createProduct(festivalId = "unknown-festival").isReadyConditionMet(now))
    }

    @Test
    fun `isReadyConditionMet with no conditions returns false`() {
        assertFalse(createProduct().isReadyConditionMet(now))
    }

    @Test
    fun `isReadyConditionMet COOLING not expired returns false`() {
        assertFalse(createProduct(status = ProductStatus.COOLING, coolingEndAt = tomorrow).isReadyConditionMet(now))
    }

    @Test
    fun `isReadyConditionMet COOLING expired returns false`() {
        assertFalse(createProduct(status = ProductStatus.COOLING, coolingEndAt = yesterday).isReadyConditionMet(now))
    }

    // endregion

    // region computePersistentStatus

    @Test
    fun `computePersistentStatus no conditions returns CAPTURED`() {
        assertEquals(ProductStatus.CAPTURED, computePersistentStatus(createProduct(), now))
    }

    @Test
    fun `computePersistentStatus with targetPrice not reached returns WAITING_PRICE`() {
        val product = createProduct(currentPrice = 200.0, targetPrice = 100.0)
        assertEquals(ProductStatus.WAITING_PRICE, computePersistentStatus(product, now))
    }

    @Test
    fun `computePersistentStatus with future festival returns WAITING_FESTIVAL`() {
        val futureDate = LocalDate.ofInstant(now, ZoneId.systemDefault()).plusDays(1).toString()
        val festival = ShoppingFestival("test-festival", "Test", futureDate, 0xFF000000)
        val product = createProduct(festivalId = "test-festival")
        assertEquals(ProductStatus.WAITING_FESTIVAL, computePersistentStatus(product, now, listOf(festival)))
    }

    @Test
    fun `computePersistentStatus with future cooling returns COOLING`() {
        val product = createProduct(coolingEndAt = tomorrow)
        assertEquals(ProductStatus.COOLING, computePersistentStatus(product, now))
    }

    @Test
    fun `computePersistentStatus with price reached returns READY_TO_BUY`() {
        val product = createProduct(currentPrice = 80.0, targetPrice = 100.0)
        assertEquals(ProductStatus.READY_TO_BUY, computePersistentStatus(product, now))
    }

    @Test
    fun `computePersistentStatus expired cooling returns REVIEW_DUE`() {
        val product = createProduct(status = ProductStatus.COOLING, coolingEndAt = yesterday)
        assertEquals(ProductStatus.REVIEW_DUE, computePersistentStatus(product, now))
    }

    @Test
    fun `computePersistentStatus BOUGHT remains BOUGHT`() {
        val product = createProduct(status = ProductStatus.BOUGHT, currentPrice = 80.0, targetPrice = 100.0)
        assertEquals(ProductStatus.BOUGHT, computePersistentStatus(product, now))
    }

    // endregion

    // region REVIEW_DUE 自持测试

    @Test
    fun `getProductStatus REVIEW_DUE passes through`() {
        val product = createProduct(status = ProductStatus.REVIEW_DUE)
        assertEquals(ProductStatus.REVIEW_DUE, getProductStatus(product, now))
    }

    @Test
    fun `computePersistentStatus REVIEW_DUE with no other conditions remains REVIEW_DUE`() {
        val product = createProduct(status = ProductStatus.REVIEW_DUE)
        assertEquals(ProductStatus.REVIEW_DUE, computePersistentStatus(product, now))
    }

    @Test
    fun `computePersistentStatus REVIEW_DUE with targetPrice not reached remains REVIEW_DUE`() {
        val product = createProduct(status = ProductStatus.REVIEW_DUE, currentPrice = 200.0, targetPrice = 100.0)
        assertEquals(ProductStatus.REVIEW_DUE, computePersistentStatus(product, now))
    }

    @Test
    fun `computePersistentStatus REVIEW_DUE with future festival remains REVIEW_DUE`() {
        val futureDate = LocalDate.ofInstant(now, ZoneId.systemDefault()).plusDays(1).toString()
        val festival = ShoppingFestival("test-festival", "Test", futureDate, 0xFF000000)
        val product = createProduct(status = ProductStatus.REVIEW_DUE, festivalId = "test-festival")
        assertEquals(ProductStatus.REVIEW_DUE, computePersistentStatus(product, now, listOf(festival)))
    }

    // endregion

    // region 裸等待自持测试（WAITING_PRICE / WAITING_FESTIVAL 无对应条件时保持）

    @Test
    fun `computePersistentStatus WAITING_PRICE without targetPrice remains WAITING_PRICE`() {
        val product = createProduct(status = ProductStatus.WAITING_PRICE)
        assertEquals(ProductStatus.WAITING_PRICE, computePersistentStatus(product, now))
    }

    @Test
    fun `computePersistentStatus WAITING_FESTIVAL without festivalId remains WAITING_FESTIVAL`() {
        val product = createProduct(status = ProductStatus.WAITING_FESTIVAL)
        assertEquals(ProductStatus.WAITING_FESTIVAL, computePersistentStatus(product, now))
    }

    @Test
    fun `computePersistentStatus WAITING_PRICE with targetPrice not reached remains WAITING_PRICE`() {
        val product = createProduct(status = ProductStatus.WAITING_PRICE, currentPrice = 200.0, targetPrice = 100.0)
        assertEquals(ProductStatus.WAITING_PRICE, computePersistentStatus(product, now))
    }

    @Test
    fun `computePersistentStatus WAITING_FESTIVAL with future festival remains WAITING_FESTIVAL`() {
        val futureDate = LocalDate.ofInstant(now, ZoneId.systemDefault()).plusDays(1).toString()
        val festival = ShoppingFestival("test-festival", "Test", futureDate, 0xFF000000)
        val product = createProduct(status = ProductStatus.WAITING_FESTIVAL, festivalId = "test-festival")
        assertEquals(ProductStatus.WAITING_FESTIVAL, computePersistentStatus(product, now, listOf(festival)))
    }

    @Test
    fun `computePersistentStatus WAITING_PRICE without targetPrice but reminder passed returns READY_TO_BUY`() {
        val product = createProduct(status = ProductStatus.WAITING_PRICE, reminderDate = yesterday)
        assertEquals(ProductStatus.READY_TO_BUY, computePersistentStatus(product, now))
    }

    // endregion

    // region 展示层与持久层规则统一测试（COOLING + 价格达成）

    @Test
    fun `getProductStatus COOLING not expired with price reached returns READY_TO_BUY`() {
        val product = createProduct(
            status = ProductStatus.COOLING,
            coolingEndAt = tomorrow,
            currentPrice = 80.0,
            targetPrice = 100.0,
        )
        assertEquals(ProductStatus.READY_TO_BUY, getProductStatus(product, now))
    }

    @Test
    fun `computePersistentStatus COOLING not expired with price reached returns READY_TO_BUY`() {
        val product = createProduct(
            status = ProductStatus.COOLING,
            coolingEndAt = tomorrow,
            currentPrice = 80.0,
            targetPrice = 100.0,
        )
        assertEquals(ProductStatus.READY_TO_BUY, computePersistentStatus(product, now))
    }

    @Test
    fun `getProductStatus COOLING expired with price reached returns READY_TO_BUY`() {
        val product = createProduct(
            status = ProductStatus.COOLING,
            coolingEndAt = yesterday,
            currentPrice = 80.0,
            targetPrice = 100.0,
        )
        assertEquals(ProductStatus.READY_TO_BUY, getProductStatus(product, now))
    }

    @Test
    fun `computePersistentStatus COOLING expired with price reached returns READY_TO_BUY`() {
        val product = createProduct(
            status = ProductStatus.COOLING,
            coolingEndAt = yesterday,
            currentPrice = 80.0,
            targetPrice = 100.0,
        )
        assertEquals(ProductStatus.READY_TO_BUY, computePersistentStatus(product, now))
    }

    // endregion
}
