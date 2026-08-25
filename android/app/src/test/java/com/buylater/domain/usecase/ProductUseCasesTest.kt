package com.buylater.domain.usecase

import com.buylater.domain.repository.ProductRepository
import com.buylater.domain.repository.ShoppingListRepository
import com.buylater.domain.model.Priority
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductStatus
import io.mockk.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class DetermineProductStatusUseCaseTest {

    private val useCase = DetermineProductStatusUseCase()

    private fun makeProduct(
        status: ProductStatus = ProductStatus.CAPTURED,
        currentPrice: Double? = null,
        targetPrice: Double? = null,
        coolingEndAt: Instant? = null,
        festivalId: String? = null,
    ): Product = Product(
        id = "p1", title = "Test", reason = null, categoryId = "other", status = status,
        priority = Priority.OPTIONAL, purchaseStrategy = emptyList(), tags = emptyList(),
        currentPrice = currentPrice, targetPrice = targetPrice, platform = null, url = null,
        festivalId = festivalId, reminderDate = null,
        coolingStartAt = null, coolingEndAt = coolingEndAt,
        seriesName = null, budgetGroupId = null, listIds = listOf("default"), note = null,
        createdAt = Instant.now(), updatedAt = Instant.now(),
        purchasedAt = null, purchasedPrice = null, abandonedReason = null,
    )

    @Test
    fun `目标价未达成返回 WAITING_PRICE`() {
        val product = makeProduct(currentPrice = 200.0, targetPrice = 100.0)
        assertEquals(ProductStatus.WAITING_PRICE, useCase(product))
    }

    @Test
    fun `目标价达成返回 READY_TO_BUY`() {
        val product = makeProduct(currentPrice = 80.0, targetPrice = 100.0)
        assertEquals(ProductStatus.READY_TO_BUY, useCase(product))
    }

    @Test
    fun `设置未来购物节返回 WAITING_FESTIVAL`() {
        val product = makeProduct(festivalId = "double11")
        assertEquals(ProductStatus.WAITING_FESTIVAL, useCase(product))
    }

    @Test
    fun `设置冷静期返回 COOLING`() {
        val product = makeProduct(coolingEndAt = Instant.now().plusSeconds(86400))
        assertEquals(ProductStatus.COOLING, useCase(product))
    }

    @Test
    fun `终态保持不变`() {
        val bought = makeProduct(status = ProductStatus.BOUGHT)
        val abandoned = makeProduct(status = ProductStatus.ABANDONED)
        assertEquals(ProductStatus.BOUGHT, useCase(bought))
        assertEquals(ProductStatus.ABANDONED, useCase(abandoned))
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class UpdateProductStatusUseCaseTest {

    @Test
    fun `刷新将冷静期到期商品更新为 READY_TO_BUY`() = runTest {
        val now = Instant.now()
        val product = Product(
            id = "p1", title = "Test", reason = null, categoryId = "other", status = ProductStatus.COOLING,
            priority = Priority.OPTIONAL, purchaseStrategy = emptyList(), tags = emptyList(),
            currentPrice = null, targetPrice = null, platform = null, url = null,
            festivalId = null, reminderDate = null,
            coolingStartAt = now, coolingEndAt = now.minusSeconds(1),
            seriesName = null, budgetGroupId = null, listIds = listOf("default"), note = null,
            createdAt = now, updatedAt = now,
            purchasedAt = null, purchasedPrice = null, abandonedReason = null,
        )
        val repository = mockk<ProductRepository>(relaxed = true)
        every { repository.getAllProducts() } returns flowOf(listOf(product))

        val useCase = UpdateProductStatusUseCase(repository)
        useCase(now)

        coVerify {
            repository.updateProductStatus("p1", ProductStatus.REVIEW_DUE, now)
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ExecuteProductActionUseCaseTest {

    private val useCase = ExecuteProductActionUseCase()
    private val now = Instant.now()

    private fun makeProduct(status: ProductStatus): Product = Product(
        id = "p1", title = "Test", reason = null, categoryId = "other", status = status,
        priority = Priority.OPTIONAL, purchaseStrategy = emptyList(), tags = emptyList(),
        currentPrice = 100.0, targetPrice = null, platform = null, url = null,
        festivalId = null, reminderDate = null,
        coolingStartAt = null, coolingEndAt = null,
        seriesName = null, budgetGroupId = null, listIds = listOf("default"), note = null,
        createdAt = now, updatedAt = now,
        purchasedAt = null, purchasedPrice = null, abandonedReason = null,
    )

    @Test
    fun `标记已购买`() {
        val product = makeProduct(ProductStatus.READY_TO_BUY)
        val result = useCase(product, com.buylater.domain.model.ProductAction.MarkAsBought, now, actualPrice = 88.0)
        assertEquals(ProductStatus.BOUGHT, result.status)
        assertEquals(88.0, result.purchasedPrice)
        assertNotNull(result.purchasedAt)
    }

    @Test
    fun `放弃`() {
        val product = makeProduct(ProductStatus.REVIEW_DUE)
        val result = useCase(product, com.buylater.domain.model.ProductAction.Abandon, now, abandonReason = "太贵")
        assertEquals(ProductStatus.ABANDONED, result.status)
        assertEquals("太贵", result.abandonedReason)
    }

    @Test
    fun `再冷静`() {
        val product = makeProduct(ProductStatus.REVIEW_DUE)
        val result = useCase(product, com.buylater.domain.model.ProductAction.CoolAgain, now)
        assertEquals(ProductStatus.COOLING, result.status)
        assertNotNull(result.coolingStartAt)
        assertNotNull(result.coolingEndAt)
    }

    @Test
    fun `继续等待保留购买条件`() {
        val product = makeProduct(ProductStatus.WAITING_PRICE).copy(
            targetPrice = 80.0,
            festivalId = "double11",
            reminderDate = now.plusSeconds(86400),
        )
        val result = useCase(product, com.buylater.domain.model.ProductAction.ContinueWaiting, now)
        assertEquals(ProductStatus.WAITING_PRICE, result.status)
        assertEquals(80.0, result.targetPrice)
        assertEquals("double11", result.festivalId)
        assertEquals(product.reminderDate, result.reminderDate)
    }

    @Test
    fun `重新想买`() {
        val bought = makeProduct(ProductStatus.BOUGHT).copy(purchasedAt = now, purchasedPrice = 100.0)
        val result = useCase(bought, com.buylater.domain.model.ProductAction.ReCapture, now)
        assertEquals(ProductStatus.CAPTURED, result.status)
        assertNull(result.purchasedAt)
        assertNull(result.purchasedPrice)
    }
}
