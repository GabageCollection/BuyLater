package com.buylater.domain.model

import com.buylater.testing.product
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
        createdAt: Instant = now,
    ): Product {
        return product(
            id = "test-id",
            title = "Test Product",
            categoryId = "game",
            status = status,
            priority = Priority.MUST_BUY,
            currentPrice = currentPrice,
            targetPrice = targetPrice,
            festivalId = festivalId,
            reminderDate = reminderDate,
            coolingEndAt = coolingEndAt,
            createdAt = createdAt,
            updatedAt = now,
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
    fun `getProductStatus COOLING with null coolingEndAt returns REVIEW_DUE`() {
        val product = createProduct(status = ProductStatus.COOLING, coolingEndAt = null)
        assertEquals(ProductStatus.REVIEW_DUE, getProductStatus(product, now))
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
    fun `getProductStatus with future reminderDate waits for review date`() {
        val product = createProduct(status = ProductStatus.CAPTURED, reminderDate = tomorrow)
        assertEquals(ProductStatus.WAITING_DATE, getProductStatus(product, now))
    }

    // endregion

    // region getProductStatus - 其他状态

    @Test
    fun `getProductStatus WAITING_FESTIVAL returns original status`() {
        val product = createProduct(status = ProductStatus.WAITING_FESTIVAL)
        assertEquals(ProductStatus.WAITING_FESTIVAL, getProductStatus(product, now))
    }

    @Test
    fun `getProductStatus READY_TO_BUY without conditions is recomputed`() {
        val product = createProduct(status = ProductStatus.READY_TO_BUY)
        assertEquals(ProductStatus.CAPTURED, getProductStatus(product, now))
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
    fun `getProductStatus COOLING not expired with price reached remains COOLING`() {
        val product = createProduct(
            status = ProductStatus.COOLING,
            coolingEndAt = tomorrow,
            currentPrice = 80.0,
            targetPrice = 100.0,
        )
        assertEquals(ProductStatus.COOLING, getProductStatus(product, now))
    }

    @Test
    fun `computePersistentStatus COOLING not expired with price reached remains COOLING`() {
        val product = createProduct(
            status = ProductStatus.COOLING,
            coolingEndAt = tomorrow,
            currentPrice = 80.0,
            targetPrice = 100.0,
        )
        assertEquals(ProductStatus.COOLING, computePersistentStatus(product, now))
    }

    @Test
    fun `getProductStatus COOLING expired with price reached enters REVIEW_DUE`() {
        val product = createProduct(
            status = ProductStatus.COOLING,
            coolingEndAt = yesterday,
            currentPrice = 80.0,
            targetPrice = 100.0,
        )
        assertEquals(ProductStatus.REVIEW_DUE, getProductStatus(product, now))
    }

    @Test
    fun `computePersistentStatus COOLING expired with price reached enters REVIEW_DUE`() {
        val product = createProduct(
            status = ProductStatus.COOLING,
            coolingEndAt = yesterday,
            currentPrice = 80.0,
            targetPrice = 100.0,
        )
        assertEquals(ProductStatus.REVIEW_DUE, computePersistentStatus(product, now))
    }

    // endregion

    // region 购物节滚年不得撤回已达成的 READY_TO_BUY

    @Test
    fun `festival rollover to next year does not demote an already ready product`() {
        // 内置购物节的日期会被解析到"下一次发生"：618 当天过后，同一个 id 的日期会变成明年。
        // 若不保护，节日当天晋升 READY_TO_BUY 的商品会在次日被后台刷新打回 WAITING_FESTIVAL，
        // 等于要求用户再等一整年。
        val onFestivalDay = Instant.parse("2026-06-18T12:00:00Z")
        val dayAfter = Instant.parse("2026-06-19T12:00:00Z")
        val day = LocalDate.ofInstant(onFestivalDay, ZoneId.systemDefault())

        val today = ShoppingFestival("618", "618", day.toString(), 0xFFEC4899)
        val rolledOver = ShoppingFestival("618", "618", day.plusYears(1).toString(), 0xFFEC4899)

        // 商品创建于 618 之前（如 2026-05-01）
        val product = createProduct(
            status = ProductStatus.WAITING_FESTIVAL,
            festivalId = "618",
            createdAt = Instant.parse("2026-05-01T12:00:00Z"),
        )

        // 节日当天：条件达成，晋升为可购买
        val promoted = product.copy(status = computePersistentStatus(product, onFestivalDay, listOf(today)))
        assertEquals(ProductStatus.READY_TO_BUY, promoted.status)

        // 次日日期滚到明年：状态必须保持 READY_TO_BUY，不能被撤回
        assertEquals(
            ProductStatus.READY_TO_BUY,
            computePersistentStatus(promoted, dayAfter, listOf(rolledOver)),
        )
    }

    @Test
    fun `festival rollover still lets the user restart waiting explicitly`() {
        // 保护只针对"已达成的 READY_TO_BUY 不会被自动撤销"；
        // 若用户在节日过后新建/显式改成等下一届购物节（创建时间在节日后），新状态照常为 WAITING_FESTIVAL。
        val dayAfter = Instant.parse("2026-06-19T12:00:00Z")
        val rolledOver = ShoppingFestival("618", "618", "2027-06-18", 0xFFEC4899)
        val product = createProduct(
            status = ProductStatus.WAITING_FESTIVAL,
            festivalId = "618",
            createdAt = dayAfter, // 创建时间在 2026-06-18 之后，表明等的是 2027 年的 618
        )
        assertEquals(
            ProductStatus.WAITING_FESTIVAL,
            computePersistentStatus(product, dayAfter, listOf(rolledOver)),
        )
    }

    @Test
    fun `editing conditions of a ready product recomputes status properly`() {
        // 用户在详情页编辑条件：如果把目标价改低（当前价高于目标价）且无其他条件达成，
        // 状态应正确重算为 WAITING_PRICE，而不是被 READY_TO_BUY 永久锁死。
        val readyProduct = createProduct(
            status = ProductStatus.READY_TO_BUY,
            currentPrice = 80.0,
            targetPrice = 100.0,
        )
        // 用户将目标价降低至 50（当前价 80 > 目标价 50）
        val edited = readyProduct.copy(targetPrice = 50.0)
        assertEquals(ProductStatus.WAITING_PRICE, computePersistentStatus(edited, now))

        // 用户清空全部条件，恢复为 CAPTURED
        val cleared = readyProduct.copy(currentPrice = null, targetPrice = null)
        assertEquals(ProductStatus.CAPTURED, computePersistentStatus(cleared, now))
    }

    @Test
    fun `getProductStatus keeps READY_TO_BUY after festival rolls over`() {
        // 展示层与持久层口径必须一致，否则列表与详情会显示不同状态。
        val dayAfter = Instant.parse("2026-06-19T12:00:00Z")
        val rolledOver = ShoppingFestival("618", "618", "2027-06-18", 0xFFEC4899)
        val product = createProduct(
            status = ProductStatus.READY_TO_BUY,
            festivalId = "618",
            createdAt = Instant.parse("2026-05-01T12:00:00Z"),
        )
        assertEquals(ProductStatus.READY_TO_BUY, getProductStatus(product, dayAfter, listOf(rolledOver)))
    }

    // endregion

    // region isActive / withEffectiveStatus

    @Test
    fun `isActive is false only for terminal products`() {
        assertFalse(createProduct(status = ProductStatus.BOUGHT).isActive())
        assertFalse(createProduct(status = ProductStatus.ABANDONED).isActive())
        assertTrue(createProduct(status = ProductStatus.CAPTURED).isActive())
        assertTrue(createProduct(status = ProductStatus.WAITING_PRICE).isActive())
        assertTrue(createProduct(status = ProductStatus.READY_TO_BUY).isActive())
    }

    @Test
    fun `withEffectiveStatus upgrades products whose condition is met but not yet persisted`() {
        // 列表页此前直接渲染数据库里的持久化状态，与详情页的动态重算不一致。
        val products = listOf(
            createProduct(status = ProductStatus.CAPTURED, currentPrice = 80.0, targetPrice = 100.0),
            createProduct(status = ProductStatus.CAPTURED),
        )
        val effective = products.withEffectiveStatus(now)
        assertEquals(ProductStatus.READY_TO_BUY, effective[0].status)
        assertEquals(ProductStatus.CAPTURED, effective[1].status)
    }

    @Test
    fun `withEffectiveStatus never touches terminal products`() {
        val products = listOf(
            createProduct(status = ProductStatus.BOUGHT, currentPrice = 80.0, targetPrice = 100.0),
            createProduct(status = ProductStatus.ABANDONED, currentPrice = 80.0, targetPrice = 100.0),
        )
        val effective = products.withEffectiveStatus(now)
        assertEquals(listOf(ProductStatus.BOUGHT, ProductStatus.ABANDONED), effective.map { it.status })
    }

    // endregion
}
