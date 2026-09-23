package com.buylater.domain.usecase

import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductAction
import com.buylater.domain.model.ProductStatus
import com.buylater.testing.product
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import java.time.Instant

/**
 * 补充 ExecuteProductActionUseCaseTest 未覆盖的分支：
 * 裸等待动作（WaitForPrice / WaitForFestival）与编辑条件 / 删除商品的 no-op 行为。
 */
class ExecuteProductActionUseCaseWaitTest {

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
    fun `等降价只切换状态不补条件`() {
        val product = makeProduct(ProductStatus.REVIEW_DUE)
        val result = useCase(product, ProductAction.WaitForPrice, now)
        assertEquals(ProductStatus.WAITING_PRICE, result.status)
        // 不伪造购买条件；无目标价时的自持由 computePersistentStatus 的裸等待分支保证
        assertNull(result.targetPrice)
        assertNull(result.festivalId)
    }

    @Test
    fun `等购物节只切换状态不补条件`() {
        val product = makeProduct(ProductStatus.REVIEW_DUE)
        val result = useCase(product, ProductAction.WaitForFestival, now)
        assertEquals(ProductStatus.WAITING_FESTIVAL, result.status)
        assertNull(result.festivalId)
        assertNull(result.targetPrice)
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
