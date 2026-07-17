package com.buylater.domain.model

import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.temporal.ChronoUnit

class SmartGroupsTest {

    private val now = Instant.parse("2026-07-04T00:00:00Z")

    private fun createProduct(
        id: String = "test",
        status: ProductStatus = ProductStatus.CAPTURED,
        coolingEndAt: Instant? = null,
        reminderDate: Instant? = null,
        currentPrice: Double? = null,
        targetPrice: Double? = null,
        festivalId: String? = null,
        updatedAt: Instant = now,
    ): Product {
        return Product(
            id = id,
            title = "Test",
            reason = null,
            categoryId = "other",
            status = status,
            priority = Priority.OPTIONAL,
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
            updatedAt = updatedAt,
            purchasedAt = null,
            purchasedPrice = null,
            abandonedReason = null,
        )
    }

    // --- IN_COOLING ---

    @Test
    fun `IN_COOLING when status is COOLING and not expired`() {
        val product = createProduct(
            status = ProductStatus.COOLING,
            coolingEndAt = now.plus(3, ChronoUnit.DAYS)
        )
        assertTrue(SmartGroup.IN_COOLING in getSmartGroups(product, now))
    }

    @Test
    fun `not IN_COOLING when cooling expired`() {
        val product = createProduct(
            status = ProductStatus.COOLING,
            coolingEndAt = now.minus(1, ChronoUnit.DAYS)
        )
        assertFalse(SmartGroup.IN_COOLING in getSmartGroups(product, now))
    }

    // --- THIS_WEEK_REVIEW ---

    @Test
    fun `THIS_WEEK_REVIEW when effective status is REVIEW_DUE`() {
        val product = createProduct(
            status = ProductStatus.COOLING,
            coolingEndAt = now.minus(1, ChronoUnit.DAYS)
        )
        assertTrue(SmartGroup.THIS_WEEK_REVIEW in getSmartGroups(product, now))
    }

    @Test
    fun `THIS_WEEK_REVIEW when cooling ends within 7 days`() {
        val product = createProduct(
            status = ProductStatus.COOLING,
            coolingEndAt = now.plus(5, ChronoUnit.DAYS)
        )
        assertTrue(SmartGroup.THIS_WEEK_REVIEW in getSmartGroups(product, now))
    }

    @Test
    fun `not THIS_WEEK_REVIEW when cooling ends after 7 days`() {
        val product = createProduct(
            status = ProductStatus.COOLING,
            coolingEndAt = now.plus(10, ChronoUnit.DAYS)
        )
        assertFalse(SmartGroup.THIS_WEEK_REVIEW in getSmartGroups(product, now))
    }

    // --- THIS_WEEK_DECISION ---

    @Test
    fun `THIS_WEEK_DECISION when effective status is REVIEW_DUE`() {
        val product = createProduct(
            status = ProductStatus.COOLING,
            coolingEndAt = now.minus(1, ChronoUnit.DAYS)
        )
        assertTrue(SmartGroup.THIS_WEEK_DECISION in getSmartGroups(product, now))
    }

    @Test
    fun `THIS_WEEK_DECISION when status is READY_TO_BUY`() {
        val product = createProduct(status = ProductStatus.READY_TO_BUY)
        assertTrue(SmartGroup.THIS_WEEK_DECISION in getSmartGroups(product, now))
    }

    @Test
    fun `not THIS_WEEK_DECISION when status is CAPTURED`() {
        val product = createProduct(status = ProductStatus.CAPTURED)
        assertFalse(SmartGroup.THIS_WEEK_DECISION in getSmartGroups(product, now))
    }

    @Test
    fun `not THIS_WEEK_DECISION when bound festival is in the past`() {
        val pastFestival = ShoppingFestival(
            id = "past-festival",
            name = "已过期购物节",
            date = "2026-07-01",
            color = 0xFFF59E0B
        )
        val product = createProduct(
            status = ProductStatus.CAPTURED,
            festivalId = "past-festival"
        )
        assertFalse(SmartGroup.THIS_WEEK_DECISION in getSmartGroups(product, now, listOf(pastFestival)))
    }

    // --- RECENT ---

    @Test
    fun `RECENT when updatedAt within 7 days and not terminal`() {
        val product = createProduct(updatedAt = now.minus(3, ChronoUnit.DAYS))
        assertTrue(SmartGroup.RECENT in getSmartGroups(product, now))
    }

    @Test
    fun `not RECENT when updatedAt more than 7 days ago`() {
        val product = createProduct(updatedAt = now.minus(10, ChronoUnit.DAYS))
        assertFalse(SmartGroup.RECENT in getSmartGroups(product, now))
    }

    @Test
    fun `not RECENT when terminal`() {
        val product = createProduct(
            status = ProductStatus.BOUGHT,
            updatedAt = now.minus(3, ChronoUnit.DAYS)
        )
        assertFalse(SmartGroup.RECENT in getSmartGroups(product, now))
    }

    // --- PRICE_REACHED ---

    @Test
    fun `PRICE_REACHED when currentPrice lessOrEq targetPrice and not terminal`() {
        val product = createProduct(currentPrice = 80.0, targetPrice = 100.0)
        assertTrue(SmartGroup.PRICE_REACHED in getSmartGroups(product, now))
    }

    @Test
    fun `not PRICE_REACHED when currentPrice greater than targetPrice`() {
        val product = createProduct(currentPrice = 150.0, targetPrice = 100.0)
        assertFalse(SmartGroup.PRICE_REACHED in getSmartGroups(product, now))
    }

    @Test
    fun `not PRICE_REACHED when terminal`() {
        val product = createProduct(
            status = ProductStatus.BOUGHT,
            currentPrice = 80.0,
            targetPrice = 100.0
        )
        assertFalse(SmartGroup.PRICE_REACHED in getSmartGroups(product, now))
    }

    // --- LONG_TERM ---

    @Test
    fun `LONG_TERM when status is CAPTURED and no triggers within 7 days`() {
        val product = createProduct(
            status = ProductStatus.CAPTURED,
            coolingEndAt = null,
            reminderDate = null,
            currentPrice = 150.0,
            targetPrice = 100.0
        )
        assertTrue(SmartGroup.LONG_TERM in getSmartGroups(product, now))
    }

    @Test
    fun `not LONG_TERM when coolingEndAt within 7 days`() {
        val product = createProduct(
            status = ProductStatus.CAPTURED,
            coolingEndAt = now.plus(3, ChronoUnit.DAYS)
        )
        assertFalse(SmartGroup.LONG_TERM in getSmartGroups(product, now))
    }

    @Test
    fun `not LONG_TERM when reminderDate within 7 days`() {
        val product = createProduct(
            status = ProductStatus.CAPTURED,
            reminderDate = now.plus(3, ChronoUnit.DAYS)
        )
        assertFalse(SmartGroup.LONG_TERM in getSmartGroups(product, now))
    }

    @Test
    fun `not LONG_TERM when price reached`() {
        val product = createProduct(
            status = ProductStatus.CAPTURED,
            currentPrice = 80.0,
            targetPrice = 100.0
        )
        assertFalse(SmartGroup.LONG_TERM in getSmartGroups(product, now))
    }

    @Test
    fun `not LONG_TERM when terminal`() {
        val product = createProduct(status = ProductStatus.BOUGHT)
        assertFalse(SmartGroup.LONG_TERM in getSmartGroups(product, now))
    }

    @Test
    fun `not LONG_TERM when status is COOLING`() {
        val product = createProduct(
            status = ProductStatus.COOLING,
            coolingEndAt = now.plus(10, ChronoUnit.DAYS)
        )
        assertFalse(SmartGroup.LONG_TERM in getSmartGroups(product, now))
    }

    // --- getGroupReason ---

    @Test
    fun `getGroupReason returns price reached`() {
        val product = createProduct(currentPrice = 80.0, targetPrice = 100.0)
        assertEquals("已达到目标价", getGroupReason(product, now))
    }

    @Test
    fun `getGroupReason returns cooling days left`() {
        val product = createProduct(
            status = ProductStatus.COOLING,
            coolingEndAt = now.plus(3, ChronoUnit.DAYS)
        )
        assertEquals("冷静期还剩 3 天", getGroupReason(product, now))
    }

    @Test
    fun `getGroupReason returns cooling ends today`() {
        val product = createProduct(
            status = ProductStatus.COOLING,
            coolingEndAt = now
        )
        assertEquals("冷静期今天结束", getGroupReason(product, now))
    }

    @Test
    fun `getGroupReason returns reminder in days`() {
        val product = createProduct(
            status = ProductStatus.CAPTURED,
            reminderDate = now.plus(2, ChronoUnit.DAYS)
        )
        assertEquals("提醒日期在 2 天内", getGroupReason(product, now))
    }

    @Test
    fun `getGroupReason returns reminder today`() {
        val product = createProduct(
            status = ProductStatus.CAPTURED,
            reminderDate = now
        )
        assertEquals("提醒日期今天到达", getGroupReason(product, now))
    }

    @Test
    fun `getGroupReason returns festival coming`() {
        val festival = ShoppingFestival(
            id = "near-festival",
            name = "近购物节",
            date = "2026-07-09",
            color = 0xFFF59E0B
        )
        val product = createProduct(
            status = ProductStatus.CAPTURED,
            festivalId = "near-festival"
        )
        assertEquals("购物节快到了", getGroupReason(product, now, listOf(festival)))
    }

    @Test
    fun `getGroupReason returns null when no condition met`() {
        val product = createProduct(
            status = ProductStatus.CAPTURED,
            coolingEndAt = null,
            reminderDate = null,
            festivalId = null
        )
        assertNull(getGroupReason(product, now))
    }

    @Test
    fun `getGroupReason price reached takes priority over cooling`() {
        val product = createProduct(
            status = ProductStatus.COOLING,
            currentPrice = 80.0,
            targetPrice = 100.0,
            coolingEndAt = now.plus(2, ChronoUnit.DAYS)
        )
        assertEquals("已达到目标价", getGroupReason(product, now))
    }

    @Test
    fun `getGroupReason cooling takes priority over reminder`() {
        val product = createProduct(
            status = ProductStatus.CAPTURED,
            coolingEndAt = now.plus(2, ChronoUnit.DAYS),
            reminderDate = now.plus(1, ChronoUnit.DAYS)
        )
        assertEquals("冷静期还剩 2 天", getGroupReason(product, now))
    }

    @Test
    fun `getGroupReason reminder takes priority over festival`() {
        val product = createProduct(
            status = ProductStatus.CAPTURED,
            reminderDate = now.plus(2, ChronoUnit.DAYS),
            festivalId = "double11"
        )
        assertEquals("提醒日期在 2 天内", getGroupReason(product, now))
    }

    @Test
    fun `getGroupReason returns null for terminal product`() {
        val product = createProduct(
            status = ProductStatus.BOUGHT,
            currentPrice = 80.0,
            targetPrice = 100.0,
            coolingEndAt = now.plus(2, ChronoUnit.DAYS),
            reminderDate = now.plus(1, ChronoUnit.DAYS),
            festivalId = "double11"
        )
        assertNull(getGroupReason(product, now))
    }
}
