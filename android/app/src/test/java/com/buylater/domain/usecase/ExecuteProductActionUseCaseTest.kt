package com.buylater.domain.usecase

import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductAction
import com.buylater.domain.model.ProductStatus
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
}
