package com.buylater.domain.usecase

import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductAction
import com.buylater.domain.model.ProductStatus
import com.buylater.testing.product
import org.junit.Assert.assertSame
import org.junit.Test
import java.time.Instant

/**
 * 补充 ExecuteProductActionUseCaseTest 未覆盖的 no-op 动作分支：
 * 编辑条件与删除商品原样返回，交由界面与 ViewModel 处理。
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
