package com.buylater.domain.usecase

import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductAction
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.PurchaseIntent
import com.buylater.testing.product
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class ExecuteProductActionUseCaseTest {

    private val useCase = ExecuteProductActionUseCase()
    private val now = Instant.now()

    private fun makeProduct(status: ProductStatus): Product = product(
        id = "p1",
        title = "Test",
        status = status,
        currentPrice = 100.0,
        listIds = listOf("default"),
        createdAt = now,
        updatedAt = now,
    )

    @Test
    fun `标记已购买`() {
        val product = makeProduct(ProductStatus.READY_TO_BUY)
        val result = useCase(product, ProductAction.MarkAsBought, now, actualPrice = 88.0)
        assertEquals(ProductStatus.BOUGHT, result.status)
        assertEquals(88.0, result.purchasedPrice)
        assertNotNull(result.purchasedAt)
    }

    @Test
    fun `放弃`() {
        val product = makeProduct(ProductStatus.REVIEW_DUE)
        val result = useCase(product, ProductAction.Abandon, now, abandonReason = "太贵")
        assertEquals(ProductStatus.ABANDONED, result.status)
        assertEquals("太贵", result.abandonedReason)
    }

    @Test
    fun `再冷静`() {
        val product = makeProduct(ProductStatus.REVIEW_DUE)
        val result = useCase(product, ProductAction.CoolAgain, now)
        assertEquals(ProductStatus.COOLING, result.status)
        assertNotNull(result.coolingStartAt)
        assertNotNull(result.coolingEndAt)
    }

    @Test
    fun `重新想买`() {
        val bought = makeProduct(ProductStatus.BOUGHT).copy(purchasedAt = now, purchasedPrice = 100.0)
        val result = useCase(bought, ProductAction.ReCapture, now)
        assertEquals(ProductStatus.CAPTURED, result.status)
        assertNull(result.purchasedAt)
        assertNull(result.purchasedPrice)
    }

    @Test
    fun `需要买执行冷静或转入再想想自动切到 WANT 轨道`() {
        val needItem = makeProduct(ProductStatus.CAPTURED).copy(intent = PurchaseIntent.NEED)

        val cooled = useCase(needItem, ProductAction.CoolAgain, now)
        assertEquals(PurchaseIntent.WANT, cooled.intent)
        assertEquals(ProductStatus.COOLING, cooled.status)
        assertNotNull(cooled.coolingEndAt)

        val switched = useCase(needItem, ProductAction.SwitchToWant, now)
        assertEquals(PurchaseIntent.WANT, switched.intent)
        assertEquals(ProductStatus.COOLING, switched.status)
        assertNotNull(switched.coolingEndAt)
    }

    @Test
    fun `再想想转入需要买清空冷静期并切到 NEED 轨道`() {
        val coolingWant = makeProduct(ProductStatus.COOLING).copy(
            intent = PurchaseIntent.WANT,
            coolingStartAt = now,
            coolingEndAt = now.plusSeconds(86_400L),
        )
        val result = useCase(coolingWant, ProductAction.SwitchToNeed, now)
        assertEquals(PurchaseIntent.NEED, result.intent)
        assertEquals(ProductStatus.CAPTURED, result.status)
        assertNull(result.coolingStartAt)
        assertNull(result.coolingEndAt)
    }
}
