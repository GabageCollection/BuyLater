package com.buylater.domain.model

import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.temporal.ChronoUnit

class HomeSectionsTest {

    private val now = Instant.parse("2026-07-04T00:00:00Z")

    private fun createProduct(
        id: String = "test",
        status: ProductStatus = ProductStatus.CAPTURED,
        coolingEndAt: Instant? = null,
        updatedAt: Instant = now,
        festivalId: String? = null,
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
            currentPrice = null,
            targetPrice = null,
            platform = null,
            url = null,
            festivalId = festivalId,
            reminderDate = null,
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

    private fun createFestival(
        id: String,
        name: String,
        date: String,
    ): ShoppingFestival {
        return ShoppingFestival(
            id = id,
            name = name,
            date = date,
            color = 0xFFF59E0B,
        )
    }

    // --- headerTitle ---

    @Test
    fun `headerTitle shows decision message when thisWeekDecision not empty`() {
        val product = createProduct(
            status = ProductStatus.READY_TO_BUY,
            updatedAt = now,
        )
        val sections = getHomeSections(
            products = listOf(product),
            festivals = emptyList(),
            now = now,
        )
        assertEquals("有 1 件东西等你复盘", sections.headerTitle)
    }

    @Test
    fun `headerTitle shows review message when cooling ends this week`() {
        val product = createProduct(
            status = ProductStatus.COOLING,
            coolingEndAt = now.plus(5, ChronoUnit.DAYS),
            updatedAt = now,
        )
        val sections = getHomeSections(
            products = listOf(product),
            festivals = emptyList(),
            now = now,
        )
        assertEquals("本周有 1 件东西值得再想想", sections.headerTitle)
    }

    @Test
    fun `headerTitle shows review message when thisWeekReview not empty but no decision`() {
        val product = createProduct(
            status = ProductStatus.COOLING,
            coolingEndAt = now.plus(5, ChronoUnit.DAYS),
            updatedAt = now,
        )
        val sections = getHomeSections(
            products = listOf(product),
            festivals = emptyList(),
            now = now,
        )
        assertEquals("本周有 1 件东西值得再想想", sections.headerTitle)
    }

    @Test
    fun `headerTitle shows default when both empty`() {
        val product = createProduct(
            status = ProductStatus.CAPTURED,
            updatedAt = now.minus(10, ChronoUnit.DAYS),
        )
        val sections = getHomeSections(
            products = listOf(product),
            festivals = emptyList(),
            now = now,
        )
        assertEquals("暂时没有需要处理的想法", sections.headerTitle)
    }

    @Test
    fun `headerTitle decision takes priority over review`() {
        val decisionProduct = createProduct(
            id = "decision",
            status = ProductStatus.READY_TO_BUY,
            updatedAt = now,
        )
        val reviewProduct = createProduct(
            id = "review",
            status = ProductStatus.COOLING,
            coolingEndAt = now.plus(8, ChronoUnit.DAYS),
            updatedAt = now,
        )
        val sections = getHomeSections(
            products = listOf(decisionProduct, reviewProduct),
            festivals = emptyList(),
            now = now,
        )
        assertEquals("有 1 件东西等你复盘", sections.headerTitle)
    }

    // --- thisWeekReview ---

    @Test
    fun `thisWeekReview contains REVIEW_DUE products`() {
        val product = createProduct(
            status = ProductStatus.COOLING,
            coolingEndAt = now.minus(1, ChronoUnit.DAYS),
            updatedAt = now,
        )
        val sections = getHomeSections(
            products = listOf(product),
            festivals = emptyList(),
            now = now,
        )
        assertEquals(1, sections.thisWeekReview.size)
        assertEquals("test", sections.thisWeekReview[0].id)
    }

    @Test
    fun `thisWeekReview sorted by updatedAt descending`() {
        val product1 = createProduct(
            id = "older",
            status = ProductStatus.COOLING,
            coolingEndAt = now.minus(1, ChronoUnit.DAYS),
            updatedAt = now.minus(2, ChronoUnit.DAYS),
        )
        val product2 = createProduct(
            id = "newer",
            status = ProductStatus.COOLING,
            coolingEndAt = now.minus(1, ChronoUnit.DAYS),
            updatedAt = now,
        )
        val sections = getHomeSections(
            products = listOf(product1, product2),
            festivals = emptyList(),
            now = now,
        )
        assertEquals("newer", sections.thisWeekReview[0].id)
        assertEquals("older", sections.thisWeekReview[1].id)
    }

    // --- thisWeekDecision ---

    @Test
    fun `thisWeekDecision contains READY_TO_BUY products`() {
        val product = createProduct(
            status = ProductStatus.READY_TO_BUY,
            updatedAt = now,
        )
        val sections = getHomeSections(
            products = listOf(product),
            festivals = emptyList(),
            now = now,
        )
        assertEquals(1, sections.thisWeekDecision.size)
    }

    @Test
    fun `thisWeekDecision contains REVIEW_DUE products`() {
        val product = createProduct(
            status = ProductStatus.COOLING,
            coolingEndAt = now.minus(1, ChronoUnit.DAYS),
            updatedAt = now,
        )
        val sections = getHomeSections(
            products = listOf(product),
            festivals = emptyList(),
            now = now,
        )
        assertEquals(1, sections.thisWeekDecision.size)
    }

    // --- inCooling ---

    @Test
    fun `inCooling contains COOLING products`() {
        val product = createProduct(
            status = ProductStatus.COOLING,
            coolingEndAt = now.plus(3, ChronoUnit.DAYS),
            updatedAt = now,
        )
        val sections = getHomeSections(
            products = listOf(product),
            festivals = emptyList(),
            now = now,
        )
        assertEquals(1, sections.inCooling.size)
    }

    @Test
    fun `inCooling does not contain expired cooling`() {
        val product = createProduct(
            status = ProductStatus.COOLING,
            coolingEndAt = now.minus(1, ChronoUnit.DAYS),
            updatedAt = now,
        )
        val sections = getHomeSections(
            products = listOf(product),
            festivals = emptyList(),
            now = now,
        )
        assertEquals(0, sections.inCooling.size)
    }

    // --- recent ---

    @Test
    fun `recent contains non-terminal products updated within 7 days`() {
        val product = createProduct(
            status = ProductStatus.CAPTURED,
            updatedAt = now.minus(3, ChronoUnit.DAYS),
        )
        val sections = getHomeSections(
            products = listOf(product),
            festivals = emptyList(),
            now = now,
        )
        assertEquals(1, sections.recent.size)
    }

    @Test
    fun `recent does not contain terminal products`() {
        val product = createProduct(
            status = ProductStatus.BOUGHT,
            updatedAt = now.minus(3, ChronoUnit.DAYS),
        )
        val sections = getHomeSections(
            products = listOf(product),
            festivals = emptyList(),
            now = now,
        )
        assertEquals(0, sections.recent.size)
    }

    @Test
    fun `recent sorted by updatedAt descending`() {
        val product1 = createProduct(
            id = "older",
            status = ProductStatus.CAPTURED,
            updatedAt = now.minus(5, ChronoUnit.DAYS),
        )
        val product2 = createProduct(
            id = "newer",
            status = ProductStatus.CAPTURED,
            updatedAt = now.minus(1, ChronoUnit.DAYS),
        )
        val sections = getHomeSections(
            products = listOf(product1, product2),
            festivals = emptyList(),
            now = now,
        )
        assertEquals("newer", sections.recent[0].id)
        assertEquals("older", sections.recent[1].id)
    }

    // --- upcomingFestivals ---

    @Test
    fun `upcomingFestivals includes festivals within 7 days with products`() {
        val festival = createFestival(
            id = "near",
            name = "近购物节",
            date = "2026-07-09",
        )
        val product = createProduct(
            id = "p1",
            status = ProductStatus.CAPTURED,
            festivalId = "near",
            updatedAt = now,
        )
        val sections = getHomeSections(
            products = listOf(product),
            festivals = listOf(festival),
            now = now,
        )
        assertEquals(1, sections.upcomingFestivals.size)
        assertEquals("near", sections.upcomingFestivals[0].festival.id)
        assertEquals(1, sections.upcomingFestivals[0].totalCount)
        assertEquals("p1", sections.upcomingFestivals[0].products[0].id)
    }

    @Test
    fun `upcomingFestivals excludes festivals more than 7 days away`() {
        val festival = createFestival(
            id = "far",
            name = "远购物节",
            date = "2026-07-20",
        )
        val product = createProduct(
            festivalId = "far",
            updatedAt = now,
        )
        val sections = getHomeSections(
            products = listOf(product),
            festivals = listOf(festival),
            now = now,
        )
        assertEquals(0, sections.upcomingFestivals.size)
    }

    @Test
    fun `upcomingFestivals excludes festivals with no products`() {
        val festival = createFestival(
            id = "no-products",
            name = "无商品节",
            date = "2026-07-09",
        )
        val sections = getHomeSections(
            products = emptyList(),
            festivals = listOf(festival),
            now = now,
        )
        assertEquals(0, sections.upcomingFestivals.size)
    }

    @Test
    fun `upcomingFestivals includes today festival`() {
        val festival = createFestival(
            id = "today",
            name = "今天",
            date = "2026-07-04",
        )
        val product = createProduct(
            festivalId = "today",
            updatedAt = now,
        )
        val sections = getHomeSections(
            products = listOf(product),
            festivals = listOf(festival),
            now = now,
        )
        assertEquals(1, sections.upcomingFestivals.size)
    }

    @Test
    fun `upcomingFestivals excludes past festivals`() {
        val festival = createFestival(
            id = "past",
            name = "已过期购物节",
            date = "2026-07-01",
        )
        val product = createProduct(
            festivalId = "past",
            updatedAt = now,
        )
        val sections = getHomeSections(
            products = listOf(product),
            festivals = listOf(festival),
            now = now,
        )
        assertEquals(0, sections.upcomingFestivals.size)
    }

    @Test
    fun `upcomingFestivals sorted by festival date ascending`() {
        val festival1 = createFestival(
            id = "later",
            name = "后购物节",
            date = "2026-07-08",
        )
        val festival2 = createFestival(
            id = "sooner",
            name = "先购物节",
            date = "2026-07-05",
        )
        val product1 = createProduct(
            id = "p1",
            festivalId = "later",
            updatedAt = now,
        )
        val product2 = createProduct(
            id = "p2",
            festivalId = "sooner",
            updatedAt = now,
        )
        val sections = getHomeSections(
            products = listOf(product1, product2),
            festivals = listOf(festival1, festival2),
            now = now,
        )
        assertEquals("sooner", sections.upcomingFestivals[0].festival.id)
        assertEquals("later", sections.upcomingFestivals[1].festival.id)
    }

    @Test
    fun `upcomingFestivals products sorted by updatedAt descending`() {
        val festival = createFestival(
            id = "f1",
            name = "购物节",
            date = "2026-07-09",
        )
        val product1 = createProduct(
            id = "older",
            festivalId = "f1",
            updatedAt = now.minus(3, ChronoUnit.DAYS),
        )
        val product2 = createProduct(
            id = "newer",
            festivalId = "f1",
            updatedAt = now,
        )
        val sections = getHomeSections(
            products = listOf(product1, product2),
            festivals = listOf(festival),
            now = now,
        )
        assertEquals("newer", sections.upcomingFestivals[0].products[0].id)
        assertEquals("older", sections.upcomingFestivals[0].products[1].id)
    }

    // --- decisionReview ---

    @Test
    fun `decisionReview counts bought products`() {
        val product = createProduct(
            status = ProductStatus.BOUGHT,
            updatedAt = now,
        )
        val sections = getHomeSections(
            products = listOf(product),
            festivals = emptyList(),
            now = now,
        )
        assertEquals(1, sections.decisionReview.boughtCount)
        assertEquals(0, sections.decisionReview.abandonedCount)
        assertEquals(0, sections.decisionReview.stillWaitingCount)
    }

    @Test
    fun `decisionReview counts abandoned products`() {
        val product = createProduct(
            status = ProductStatus.ABANDONED,
            updatedAt = now,
        )
        val sections = getHomeSections(
            products = listOf(product),
            festivals = emptyList(),
            now = now,
        )
        assertEquals(0, sections.decisionReview.boughtCount)
        assertEquals(1, sections.decisionReview.abandonedCount)
        assertEquals(0, sections.decisionReview.stillWaitingCount)
    }

    @Test
    fun `decisionReview counts stillWaiting as non-terminal`() {
        val product = createProduct(
            status = ProductStatus.CAPTURED,
            updatedAt = now,
        )
        val sections = getHomeSections(
            products = listOf(product),
            festivals = emptyList(),
            now = now,
        )
        assertEquals(0, sections.decisionReview.boughtCount)
        assertEquals(0, sections.decisionReview.abandonedCount)
        assertEquals(1, sections.decisionReview.stillWaitingCount)
    }

    @Test
    fun `decisionReview counts all statuses correctly`() {
        val bought = createProduct(
            id = "bought",
            status = ProductStatus.BOUGHT,
        )
        val abandoned = createProduct(
            id = "abandoned",
            status = ProductStatus.ABANDONED,
        )
        val waiting1 = createProduct(
            id = "waiting1",
            status = ProductStatus.CAPTURED,
        )
        val waiting2 = createProduct(
            id = "waiting2",
            status = ProductStatus.COOLING,
            coolingEndAt = now.plus(3, ChronoUnit.DAYS),
        )
        val sections = getHomeSections(
            products = listOf(bought, abandoned, waiting1, waiting2),
            festivals = emptyList(),
            now = now,
        )
        assertEquals(1, sections.decisionReview.boughtCount)
        assertEquals(1, sections.decisionReview.abandonedCount)
        assertEquals(2, sections.decisionReview.stillWaitingCount)
    }

    // --- integration test ---

    @Test
    fun `integration test with multiple products and groups`() {
        val coolingProduct = createProduct(
            id = "cooling",
            status = ProductStatus.COOLING,
            coolingEndAt = now.plus(3, ChronoUnit.DAYS),
            updatedAt = now.minus(1, ChronoUnit.DAYS),
        )
        val reviewProduct = createProduct(
            id = "review",
            status = ProductStatus.COOLING,
            coolingEndAt = now.minus(1, ChronoUnit.DAYS),
            updatedAt = now,
        )
        val readyProduct = createProduct(
            id = "ready",
            status = ProductStatus.READY_TO_BUY,
            updatedAt = now.minus(2, ChronoUnit.DAYS),
        )
        val boughtProduct = createProduct(
            id = "bought",
            status = ProductStatus.BOUGHT,
            updatedAt = now,
        )
        val recentProduct = createProduct(
            id = "recent",
            status = ProductStatus.CAPTURED,
            updatedAt = now.minus(1, ChronoUnit.DAYS),
        )
        val festival = createFestival(
            id = "f1",
            name = "购物节",
            date = "2026-07-09",
        )
        val festivalProduct = createProduct(
            id = "festival",
            status = ProductStatus.CAPTURED,
            festivalId = "f1",
            updatedAt = now,
        )

        val sections = getHomeSections(
            products = listOf(
                coolingProduct,
                reviewProduct,
                readyProduct,
                boughtProduct,
                recentProduct,
                festivalProduct,
            ),
            festivals = listOf(festival),
            now = now,
        )

        // Header: thisWeekReview has 2 items (cooling ends this week + review), decision has 2 items (review + ready)
        assertEquals("有 2 件东西等你复盘", sections.headerTitle)

        // thisWeekReview: reviewProduct + coolingProduct (both in THIS_WEEK_REVIEW)
        assertEquals(2, sections.thisWeekReview.size)
        assertEquals("review", sections.thisWeekReview[0].id)
        assertEquals("cooling", sections.thisWeekReview[1].id)

        // thisWeekDecision: review + ready (2 items)
        assertEquals(2, sections.thisWeekDecision.size)

        // inCooling: coolingProduct only
        assertEquals(1, sections.inCooling.size)
        assertEquals("cooling", sections.inCooling[0].id)

        // recent: recent + festivalProduct + coolingProduct + reviewProduct + readyProduct (all non-terminal, updated within 7 days)
        assertEquals(5, sections.recent.size)

        // upcomingFestivals: 1 festival with 1 product
        assertEquals(1, sections.upcomingFestivals.size)
        assertEquals(1, sections.upcomingFestivals[0].totalCount)

        // decisionReview: 1 bought, 0 abandoned, 5 still waiting (all except boughtProduct)
        assertEquals(1, sections.decisionReview.boughtCount)
        assertEquals(0, sections.decisionReview.abandonedCount)
        assertEquals(5, sections.decisionReview.stillWaitingCount)
    }
}
