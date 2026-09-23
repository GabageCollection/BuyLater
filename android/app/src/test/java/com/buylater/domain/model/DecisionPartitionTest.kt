package com.buylater.domain.model

import com.buylater.testing.product
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.temporal.ChronoUnit

class DecisionPartitionTest {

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
        return product(
            id = id,
            title = "Test",
            status = status,
            currentPrice = currentPrice,
            targetPrice = targetPrice,
            festivalId = festivalId,
            reminderDate = reminderDate,
            coolingEndAt = coolingEndAt,
            createdAt = now,
            updatedAt = updatedAt,
        )
    }

    @Test
    fun `decision when effective status is REVIEW_DUE`() {
        val product = createProduct(
            status = ProductStatus.COOLING,
            coolingEndAt = now.minus(1, ChronoUnit.DAYS)
        )
        assertEquals(listOf("test"), partitionDecisionDue(listOf(product), now).decision.map { it.id })
    }

    @Test
    fun `decision when status is READY_TO_BUY`() {
        val product = createProduct(status = ProductStatus.READY_TO_BUY)
        assertEquals(1, partitionDecisionDue(listOf(product), now).decision.size)
    }

    @Test
    fun `rest when status is CAPTURED with no triggers`() {
        val product = createProduct(status = ProductStatus.CAPTURED)
        val partition = partitionDecisionDue(listOf(product), now)
        assertTrue(partition.decision.isEmpty())
        assertEquals(listOf("test"), partition.rest.map { it.id })
    }

    @Test
    fun `decision when reminderDate within 7 days`() {
        val product = createProduct(
            status = ProductStatus.CAPTURED,
            reminderDate = now.plus(3, ChronoUnit.DAYS)
        )
        assertEquals(1, partitionDecisionDue(listOf(product), now).decision.size)
    }

    @Test
    fun `rest when reminderDate beyond 7 days`() {
        val product = createProduct(
            status = ProductStatus.CAPTURED,
            reminderDate = now.plus(10, ChronoUnit.DAYS)
        )
        assertTrue(partitionDecisionDue(listOf(product), now).decision.isEmpty())
    }

    @Test
    fun `decision when price reached`() {
        val product = createProduct(
            status = ProductStatus.CAPTURED,
            currentPrice = 80.0,
            targetPrice = 100.0
        )
        assertEquals(1, partitionDecisionDue(listOf(product), now).decision.size)
    }

    @Test
    fun `rest when price above target`() {
        val product = createProduct(
            status = ProductStatus.CAPTURED,
            currentPrice = 150.0,
            targetPrice = 100.0
        )
        assertTrue(partitionDecisionDue(listOf(product), now).decision.isEmpty())
    }

    @Test
    fun `decision when bound festival within 7 days`() {
        val nearFestival = ShoppingFestival(
            id = "near-festival",
            name = "本周购物节",
            date = "2026-07-08",
            color = 0xFFF59E0B
        )
        val product = createProduct(
            status = ProductStatus.CAPTURED,
            festivalId = "near-festival"
        )
        assertEquals(1, partitionDecisionDue(listOf(product), now, listOf(nearFestival)).decision.size)
    }

    @Test
    fun `decision when bound festival already arrived`() {
        // 购物节已到 → 购买条件达成 → 属于"本周需决策"。
        // 注意：这里必须传入合并后的节日列表；早期实现忽略该参数（回落到内置预设），
        // 导致自定义购物节到期后既不进决策分区、也与每日刷新算出的状态不一致。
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
        assertEquals(1, partitionDecisionDue(listOf(product), now, listOf(pastFestival)).decision.size)
    }

    @Test
    fun `rest when bound festival is beyond a week`() {
        val farFestival = ShoppingFestival(
            id = "far-festival",
            name = "下个月购物节",
            date = "2026-08-20",
            color = 0xFFF59E0B
        )
        val product = createProduct(
            status = ProductStatus.CAPTURED,
            festivalId = "far-festival"
        )
        assertTrue(partitionDecisionDue(listOf(product), now, listOf(farFestival)).decision.isEmpty())
    }

    @Test
    fun `partition is mutually exclusive with no duplicates`() {
        val products = listOf(
            createProduct(id = "p1", status = ProductStatus.READY_TO_BUY),
            createProduct(id = "p2", status = ProductStatus.CAPTURED),
            createProduct(id = "p3", status = ProductStatus.CAPTURED, currentPrice = 50.0, targetPrice = 100.0),
        )
        val partition = partitionDecisionDue(products, now)
        val all = partition.decision + partition.rest
        assertEquals(3, all.size)
        assertEquals(all.size, all.map { it.id }.toSet().size)
        assertEquals(listOf("p1", "p3"), partition.decision.map { it.id })
        assertEquals(listOf("p2"), partition.rest.map { it.id })
    }

    @Test
    fun `both lists sorted by updatedAt descending`() {
        val products = listOf(
            createProduct(id = "old", status = ProductStatus.READY_TO_BUY, updatedAt = now.minus(5, ChronoUnit.DAYS)),
            createProduct(id = "new", status = ProductStatus.READY_TO_BUY, updatedAt = now),
            createProduct(id = "mid", status = ProductStatus.CAPTURED, updatedAt = now.minus(2, ChronoUnit.DAYS)),
            createProduct(id = "ancient", status = ProductStatus.CAPTURED, updatedAt = now.minus(9, ChronoUnit.DAYS)),
        )
        val partition = partitionDecisionDue(products, now)
        assertEquals(listOf("new", "old"), partition.decision.map { it.id })
        assertEquals(listOf("mid", "ancient"), partition.rest.map { it.id })
    }
}
