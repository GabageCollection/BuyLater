package com.buylater.ui.detail

import app.cash.turbine.test
import com.buylater.data.repository.ProductRepository
import com.buylater.domain.model.Priority
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductAction
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.ShoppingList
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ProductDetailViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var productRepository: ProductRepository

    private val listsFlow = MutableStateFlow<List<ShoppingList>>(emptyList())
    private val productFlow = MutableStateFlow<Product?>(null)

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        productRepository = mockk(relaxed = true)

        every { productRepository.getAllLists() } returns listsFlow
        every { productRepository.getProductById(any()) } returns productFlow
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `加载商品成功`() = runTest {
        val product = createProduct("p1", "测试商品")
        productFlow.value = product

        val viewModel = createViewModel()
        viewModel.loadProduct("p1")
        advanceUntilIdle()

        assertEquals(product, viewModel.uiState.value.product)
        assertFalse(viewModel.uiState.value.isLoading)
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `加载商品失败显示错误信息`() = runTest {
        productFlow.value = null

        val viewModel = createViewModel()
        viewModel.loadProduct("p1")
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.product)
        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals("找不到该商品", viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `切换编辑模式`() = runTest {
        productFlow.value = createProduct("p1", "测试商品")

        val viewModel = createViewModel()
        viewModel.loadProduct("p1")
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.editMode)
        viewModel.toggleEditMode()
        assertTrue(viewModel.uiState.value.editMode)
    }

    @Test
    fun `标记已购买更新状态`() = runTest {
        val product = createProduct("p1", "测试商品", status = ProductStatus.CAPTURED, currentPrice = 99.0)
        productFlow.value = product

        val viewModel = createViewModel()
        viewModel.loadProduct("p1")
        advanceUntilIdle()
        viewModel.markAsBought(null)
        advanceUntilIdle()

        coVerify {
            productRepository.updateProduct(match {
                it.status == ProductStatus.BOUGHT && it.purchasedPrice == 99.0
            })
        }
    }

    @Test
    fun `标记已放弃并记录原因`() = runTest {
        val product = createProduct("p1", "测试商品", status = ProductStatus.CAPTURED)
        productFlow.value = product

        val viewModel = createViewModel()
        viewModel.loadProduct("p1")
        advanceUntilIdle()
        viewModel.markAbandoned("不急需")
        advanceUntilIdle()

        coVerify {
            productRepository.updateProduct(match {
                it.status == ProductStatus.ABANDONED && it.abandonedReason == "不急需"
            })
        }
    }

    @Test
    fun `重新想买恢复为已记录状态`() = runTest {
        val product = createProduct("p1", "测试商品", status = ProductStatus.BOUGHT)
        productFlow.value = product

        val viewModel = createViewModel()
        viewModel.loadProduct("p1")
        advanceUntilIdle()
        viewModel.reCapture()
        advanceUntilIdle()

        coVerify {
            productRepository.updateProduct(match {
                it.status == ProductStatus.CAPTURED &&
                    it.purchasedAt == null &&
                    it.purchasedPrice == null &&
                    it.abandonedReason == null
            })
        }
    }

    @Test
    fun `删除商品调用 Repository`() = runTest {
        val product = createProduct("p1", "测试商品")
        productFlow.value = product

        val viewModel = createViewModel()
        viewModel.loadProduct("p1")
        advanceUntilIdle()
        viewModel.toggleDeleteConfirm()
        assertTrue(viewModel.uiState.value.showDeleteConfirm)

        viewModel.deleteProduct()
        advanceUntilIdle()

        coVerify { productRepository.deleteProduct(product) }
        assertFalse(viewModel.uiState.value.showDeleteConfirm)
    }

    @Test
    fun `再冷静7天设置冷静期`() = runTest {
        val product = createProduct("p1", "测试商品", status = ProductStatus.CAPTURED)
        productFlow.value = product

        val viewModel = createViewModel()
        viewModel.loadProduct("p1")
        advanceUntilIdle()
        viewModel.coolAgain(7)
        advanceUntilIdle()

        coVerify {
            productRepository.updateProduct(match {
                it.status == ProductStatus.COOLING && it.coolingStartAt != null && it.coolingEndAt != null
            })
        }
    }

    @Test
    fun `继续等待回到已记录并清空条件`() = runTest {
        val now = Instant.now()
        val product = createProduct(
            "p1", "测试商品",
            status = ProductStatus.COOLING,
            coolingStartAt = now,
            coolingEndAt = now.plusSeconds(7 * 24 * 60 * 60L),
        )
        productFlow.value = product

        val viewModel = createViewModel()
        viewModel.loadProduct("p1")
        advanceUntilIdle()
        viewModel.continueWaiting()
        advanceUntilIdle()

        coVerify {
            productRepository.updateProduct(match {
                it.status == ProductStatus.CAPTURED &&
                    it.coolingStartAt == null &&
                    it.coolingEndAt == null
            })
        }
    }

    @Test
    fun `跳过冷静期进入待复盘`() = runTest {
        val now = Instant.now()
        val product = createProduct(
            "p1", "测试商品",
            status = ProductStatus.COOLING,
            coolingStartAt = now,
            coolingEndAt = now.plusSeconds(7 * 24 * 60 * 60L),
        )
        productFlow.value = product

        val viewModel = createViewModel()
        viewModel.loadProduct("p1")
        advanceUntilIdle()
        viewModel.skipCooling()
        advanceUntilIdle()

        coVerify {
            productRepository.updateProduct(match {
                it.status == ProductStatus.REVIEW_DUE &&
                    it.coolingStartAt == null &&
                    it.coolingEndAt == null
            })
        }
    }

    @Test
    fun `等降价切换到等待降价状态`() = runTest {
        val product = createProduct("p1", "测试商品", status = ProductStatus.REVIEW_DUE)
        productFlow.value = product

        val viewModel = createViewModel()
        viewModel.loadProduct("p1")
        advanceUntilIdle()
        viewModel.waitForPrice()
        advanceUntilIdle()

        coVerify {
            productRepository.updateProduct(match { it.status == ProductStatus.WAITING_PRICE })
        }
    }

    @Test
    fun `等购物节切换到等待购物节状态`() = runTest {
        val product = createProduct("p1", "测试商品", status = ProductStatus.REVIEW_DUE)
        productFlow.value = product

        val viewModel = createViewModel()
        viewModel.loadProduct("p1")
        advanceUntilIdle()
        viewModel.waitForFestival()
        advanceUntilIdle()

        coVerify {
            productRepository.updateProduct(match { it.status == ProductStatus.WAITING_FESTIVAL })
        }
    }

    @Test
    fun `设置目标购物节同时切换状态`() = runTest {
        val product = createProduct("p1", "测试商品")
        productFlow.value = product

        val viewModel = createViewModel()
        viewModel.loadProduct("p1")
        advanceUntilIdle()
        viewModel.setTargetFestival("double11")
        advanceUntilIdle()

        coVerify {
            productRepository.updateProduct(match {
                it.festivalId == "double11" && it.status == ProductStatus.WAITING_FESTIVAL
            })
        }
    }

    @Test
    fun `executeAction 根据操作分发`() = runTest {
        val product = createProduct("p1", "测试商品", status = ProductStatus.COOLING)
        productFlow.value = product

        val viewModel = createViewModel()
        viewModel.loadProduct("p1")
        advanceUntilIdle()

        viewModel.executeAction(ProductAction.SkipCooling)
        advanceUntilIdle()

        coVerify {
            productRepository.updateProduct(match { it.status == ProductStatus.REVIEW_DUE })
        }
    }

    @Test
    fun `可用操作列表根据商品状态生成`() = runTest {
        val product = createProduct("p1", "测试商品", status = ProductStatus.COOLING)
        productFlow.value = product

        val viewModel = createViewModel()
        viewModel.loadProduct("p1")
        advanceUntilIdle()

        val actions = viewModel.availableActions
        assertTrue(actions.isNotEmpty())
        assertEquals(ProductAction.ContinueWaiting, actions.first().action)
    }

    private fun createViewModel(): ProductDetailViewModel {
        return ProductDetailViewModel(productRepository = productRepository)
    }

    private fun createProduct(
        id: String,
        title: String,
        status: ProductStatus = ProductStatus.CAPTURED,
        currentPrice: Double? = null,
        coolingStartAt: Instant? = null,
        coolingEndAt: Instant? = null,
    ): Product = Product(
        id = id,
        title = title,
        reason = null,
        categoryId = "other",
        status = status,
        priority = Priority.OPTIONAL,
        purchaseStrategy = emptyList(),
        tags = emptyList(),
        currentPrice = currentPrice,
        targetPrice = null,
        platform = null,
        url = null,
        festivalId = null,
        reminderDate = null,
        coolingStartAt = coolingStartAt,
        coolingEndAt = coolingEndAt,
        seriesName = null,
        budgetGroupId = null,
        listIds = listOf("default"),
        note = null,
        createdAt = Instant.now(),
        updatedAt = Instant.now(),
        purchasedAt = if (status == ProductStatus.BOUGHT) Instant.now() else null,
        purchasedPrice = if (status == ProductStatus.BOUGHT) currentPrice else null,
        abandonedReason = if (status == ProductStatus.ABANDONED) "原因" else null,
    )
}
