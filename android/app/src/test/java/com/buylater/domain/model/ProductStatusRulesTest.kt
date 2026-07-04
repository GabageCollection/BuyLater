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

    // region getProductStatus - reminderDate 测试

    @Test
    fun `getProductStatus with past reminderDate returns REVIEW_DUE`() {
        val product = createProduct(status = ProductStatus.WAITING_PRICE, reminderDate = yesterday)
        assertEquals(ProductStatus.REVIEW_DUE, getProductStatus(product, now))
    }

    @Test
    fun `getProductStatus with exactly now reminderDate returns REVIEW_DUE`() {
        val product = createProduct(status = ProductStatus.WAITING_PRICE, reminderDate = now)
        assertEquals(ProductStatus.REVIEW_DUE, getProductStatus(product, now))
    }

    @Test
    fun `getProductStatus with future reminderDate returns original status`() {
        val product = createProduct(status = ProductStatus.WAITING_PRICE, reminderDate = tomorrow)
        assertEquals(ProductStatus.WAITING_PRICE, getProductStatus(product, now))
    }

    @Test
    fun `getProductStatus with null reminderDate returns original status`() {
        val product = createProduct(status = ProductStatus.CAPTURED, reminderDate = null)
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
        val festival = ShoppingFestival("test-festival", "Test", todayStr, "🎉", 0xFF000000)
        assertTrue(createProduct(festivalId = "test-festival").isReadyConditionMet(now, listOf(festival)))
    }

    @Test
    fun `isReadyConditionMet with past festival returns true`() {
        val pastDate = LocalDate.ofInstant(now, ZoneId.systemDefault()).minusDays(1).toString()
        val festival = ShoppingFestival("test-festival", "Test", pastDate, "🎉", 0xFF000000)
        assertTrue(createProduct(festivalId = "test-festival").isReadyConditionMet(now, listOf(festival)))
    }

    @Test
    fun `isReadyConditionMet with future festival returns false`() {
        val futureDate = LocalDate.ofInstant(now, ZoneId.systemDefault()).plusDays(1).toString()
        val festival = ShoppingFestival("test-festival", "Test", futureDate, "🎉", 0xFF000000)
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
    fun `isReadyConditionMet COOLING expired returns true`() {
        assertTrue(createProduct(status = ProductStatus.COOLING, coolingEndAt = yesterday).isReadyConditionMet(now))
    }

    // endregion
}
