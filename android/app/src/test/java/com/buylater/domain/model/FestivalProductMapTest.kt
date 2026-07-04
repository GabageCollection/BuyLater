package com.buylater.domain.model

import org.junit.Test
import java.time.Instant
import org.junit.Assert.assertEquals

class FestivalProductMapTest {

    private val now = Instant.parse("2026-06-01T00:00:00Z")

    private val festival618 = ShoppingFestival(
        id = "618",
        name = "618",
        date = "2026-06-18",
        emoji = "🛍️",
        color = 0xFFEC4899
    )
    private val festivalDouble11 = ShoppingFestival(
        id = "double11",
        name = "双11",
        date = "2026-11-11",
        emoji = "🎉",
        color = 0xFFF59E0B
    )
    private val festivalDouble12 = ShoppingFestival(
        id = "double12",
        name = "双12",
        date = "2026-12-12",
        emoji = "🎁",
        color = 0xFF8B5CF6
    )

    private fun makeProduct(
        id: String,
        festivalId: String? = null,
        status: ProductStatus = ProductStatus.CAPTURED,
        updatedAt: Instant = now
    ) = Product(
        id = id,
        title = "Product $id",
        reason = null,
        categoryId = "game",
        status = status,
        priority = Priority.OPTIONAL,
        purchaseStrategy = emptyList(),
        tags = emptyList(),
        currentPrice = null,
        targetPrice = null,
        platform = null,
        url = null,
        festivalId = festivalId,
        reminderDate = null,
        coolingStartAt = null,
        coolingEndAt = null,
        seriesName = null,
        budgetGroupId = null,
        listIds = emptyList(),
        note = null,
        createdAt = now,
        updatedAt = updatedAt,
        purchasedAt = null,
        purchasedPrice = null,
        abandonedReason = null
    )

    @Test
    fun `empty festivals returns empty list`() {
        val result = getFestivalProductMap(
            products = listOf(makeProduct("p1", festivalId = "618")),
            festivals = emptyList(),
            now = now
        )
        assertEquals(emptyList<FestivalProductEntry>(), result)
    }

    @Test
    fun `all festivals included even without products`() {
        val result = getFestivalProductMap(
            products = emptyList(),
            festivals = listOf(festival618, festivalDouble11),
            now = now
        )
        assertEquals(2, result.size)
        assertEquals("618", result[0].festival.id)
        assertEquals("double11", result[1].festival.id)
        assertEquals(0, result[0].totalCount)
        assertEquals(0, result[1].totalCount)
    }

    @Test
    fun `festivals sorted by date ascending`() {
        val festivals = listOf(festivalDouble11, festival618, festivalDouble12)
        val result = getFestivalProductMap(
            products = emptyList(),
            festivals = festivals,
            now = now
        )
        assertEquals(listOf("618", "double11", "double12"), result.map { it.festival.id })
    }

    @Test
    fun `products matched by festivalId`() {
        val p1 = makeProduct("p1", festivalId = "618")
        val p2 = makeProduct("p2", festivalId = "618")
        val p3 = makeProduct("p3", festivalId = "double11")
        val result = getFestivalProductMap(
            products = listOf(p1, p2, p3),
            festivals = listOf(festival618, festivalDouble11),
            now = now
        )
        assertEquals(2, result[0].totalCount)
        assertEquals(1, result[1].totalCount)
    }

    @Test
    fun `products without festivalId are ignored`() {
        val p1 = makeProduct("p1", festivalId = null)
        val p2 = makeProduct("p2", festivalId = "618")
        val result = getFestivalProductMap(
            products = listOf(p1, p2),
            festivals = listOf(festival618),
            now = now
        )
        assertEquals(1, result[0].totalCount)
        assertEquals(listOf("p2"), result[0].products.map { it.id })
    }

    @Test
    fun `products sorted by updatedAt descending`() {
        val p1 = makeProduct("p1", festivalId = "618", updatedAt = now.minusSeconds(100))
        val p2 = makeProduct("p2", festivalId = "618", updatedAt = now)
        val p3 = makeProduct("p3", festivalId = "618", updatedAt = now.minusSeconds(200))
        val result = getFestivalProductMap(
            products = listOf(p1, p2, p3),
            festivals = listOf(festival618),
            now = now
        )
        assertEquals(listOf("p2", "p1", "p3"), result[0].products.map { it.id })
    }

    @Test
    fun `counts are correct`() {
        val bought = makeProduct("bought", festivalId = "618", status = ProductStatus.BOUGHT)
        val abandoned = makeProduct("abandoned", festivalId = "618", status = ProductStatus.ABANDONED)
        val waiting1 = makeProduct("waiting1", festivalId = "618", status = ProductStatus.CAPTURED)
        val waiting2 = makeProduct("waiting2", festivalId = "618", status = ProductStatus.COOLING)
        val result = getFestivalProductMap(
            products = listOf(bought, abandoned, waiting1, waiting2),
            festivals = listOf(festival618),
            now = now
        )
        assertEquals(4, result[0].totalCount)
        assertEquals(1, result[0].boughtCount)
        assertEquals(1, result[0].abandonedCount)
        assertEquals(2, result[0].waitingCount)
    }

    @Test
    fun `waitingCount excludes terminal statuses`() {
        val bought = makeProduct("bought", festivalId = "618", status = ProductStatus.BOUGHT)
        val abandoned = makeProduct("abandoned", festivalId = "618", status = ProductStatus.ABANDONED)
        val captured = makeProduct("captured", festivalId = "618", status = ProductStatus.CAPTURED)
        val result = getFestivalProductMap(
            products = listOf(bought, abandoned, captured),
            festivals = listOf(festival618),
            now = now
        )
        assertEquals(3, result[0].totalCount)
        assertEquals(1, result[0].boughtCount)
        assertEquals(1, result[0].abandonedCount)
        assertEquals(1, result[0].waitingCount)
    }

    @Test
    fun `products with unmatched festivalId are ignored`() {
        val p1 = makeProduct("p1", festivalId = "unknown")
        val p2 = makeProduct("p2", festivalId = "618")
        val result = getFestivalProductMap(
            products = listOf(p1, p2),
            festivals = listOf(festival618),
            now = now
        )
        assertEquals(1, result[0].totalCount)
        assertEquals(listOf("p2"), result[0].products.map { it.id })
    }
}
