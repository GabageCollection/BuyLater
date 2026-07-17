package com.buylater.domain.usecase

import com.buylater.domain.model.Priority
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductAction
import com.buylater.domain.model.ProductStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import java.time.Instant

/**
 * 补充 ProductUseCasesTest 中 ExecuteProductActionUseCaseTest 未覆盖的分支：
 * 裸等待动作（WaitForPrice / WaitForFestival）与编辑条件 / 删除商品的 no-op 行为。
 *
 * 类名刻意避开 ProductUseCasesTest.kt 中已有的 ExecuteProductActionUseCaseTest，
 * 防止同包类重声明。
 */
class ExecuteProductActionUseCaseWaitTest {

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
    fun `等降价只切换状态不补条件`() {
        val product = makeProduct(ProductStatus.REVIEW_DUE)
        val result = useCase(product, ProductAction.WaitForPrice, now)
        assertEquals(ProductStatus.WAITING_PRICE, result.status)
        // 不伪造购买条件；无目标价时的自持由 computePersistentStatus 的裸等待分支保证
        assertNull(result.targetPrice)
        assertNull(result.festivalId)
        assertEquals(now, result.lastActionAt)
    }

    @Test
    fun `等购物节只切换状态不补条件`() {
        val product = makeProduct(ProductStatus.REVIEW_DUE)
        val result = useCase(product, ProductAction.WaitForFestival, now)
        assertEquals(ProductStatus.WAITING_FESTIVAL, result.status)
        assertNull(result.festivalId)
        assertNull(result.targetPrice)
        assertEquals(now, result.lastActionAt)
    }

    @Test
    fun `编辑条件原样返回商品（由 UI 打开编辑入口）`() {
        val product = makeProduct(ProductStatus.CAPTURED)
        val result = useCase(product, ProductAction.EditConditions, now)
        assertSame(product, result)
    }

    @Test
    fun `删除商品原样返回商品（由 ViewModel 走删除流程）`() {
        val product = makeProduct(ProductStatus.CAPTURED)
        val result = useCase(product, ProductAction.DeleteProduct, now)
        assertSame(product, result)
    }
}
