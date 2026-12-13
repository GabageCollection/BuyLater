package com.buylater.ui.lists

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.buylater.core.notification.ExactReminderPlanner
import com.buylater.domain.model.*
import com.buylater.domain.repository.FestivalRepository
import com.buylater.domain.repository.ProductRepository
import com.buylater.domain.repository.ShoppingListRepository
import com.buylater.domain.usecase.ExecuteProductActionUseCase
import com.buylater.testing.MainDispatcherRule
import com.buylater.testing.product
import io.mockk.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.Instant

class ListDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var shoppingListRepository: ShoppingListRepository
    private lateinit var productRepository: ProductRepository
    private lateinit var festivalRepository: FestivalRepository
    private lateinit var exactReminderPlanner: ExactReminderPlanner
    private val executeProductActionUseCase = ExecuteProductActionUseCase()

    private val listFlow = MutableStateFlow<ShoppingList?>(null)
    private val productsFlow = MutableStateFlow<List<Product>>(emptyList())

    @Before
    fun setup() {
        shoppingListRepository = mockk(relaxed = true)
        productRepository = mockk(relaxed = true)
        festivalRepository = mockk()
        exactReminderPlanner = mockk(relaxed = true)

        every { shoppingListRepository.getListById("l1") } returns listFlow
        every { shoppingListRepository.getProductsByListId("l1") } returns productsFlow
        every { festivalRepository.loadPresetFestivalsFlow() } returns MutableStateFlow(emptyList())
    }

    @Test
    fun `加载清单详情和商品`() = runTest {
        val list = ShoppingList(
            id = "l1", name = "测试清单", colorHex = "0xFF0A84FF",
            budgetCap = 1000.0, sortRule = ListSortRule.CREATED_DESC, description = null,
        )
        val product = createProduct("p1", "商品", 200.0)
        listFlow.value = list
        productsFlow.value = listOf(product)

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(list, viewModel.uiState.value.list)
        assertEquals(1, viewModel.uiState.value.products.size)
    }

    @Test
    fun `按清单排序规则排序商品`() = runTest {
        val list = ShoppingList(
            id = "l1", name = "测试清单", colorHex = "0xFF0A84FF",
            budgetCap = null, sortRule = ListSortRule.PRICE_ASC, description = null,
        )
        val productA = createProduct("p1", "A", 300.0)
        val productB = createProduct("p2", "B", 100.0)
        listFlow.value = list
        productsFlow.value = listOf(productA, productB)

        val viewModel = createViewModel()
        advanceUntilIdle()

        val sorted = viewModel.uiState.value.sortedProducts
        assertEquals("p2", sorted[0].id)
        assertEquals("p1", sorted[1].id)
    }

    @Test
    fun `更新清单调用 UseCase`() = runTest {
        val list = ShoppingList(
            id = "l1", name = "原名称", colorHex = "0xFF0A84FF",
            budgetCap = null, sortRule = ListSortRule.CREATED_DESC, description = null,
        )
        listFlow.value = list
        productsFlow.value = emptyList()

        val viewModel = createViewModel()
        advanceUntilIdle()
        val updated = list.copy(name = "新名称")
        viewModel.updateList(updated)
        advanceUntilIdle()

        coVerify { shoppingListRepository.updateList(updated) }
        assertTrue(viewModel.listSaveState.value.saved)
    }

    @Test
    fun `更新清单失败时给出错误且保留 sheet`() = runTest {
        val list = ShoppingList(
            id = "l1", name = "原名称", colorHex = "0xFF0A84FF",
            budgetCap = null, sortRule = ListSortRule.CREATED_DESC, description = null,
        )
        listFlow.value = list
        productsFlow.value = emptyList()
        coEvery { shoppingListRepository.updateList(any()) } throws IllegalStateException("db error")

        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.showEditSheet()
        viewModel.updateList(list.copy(name = "新名称"))
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.showEditSheet)
        assertFalse(viewModel.listSaveState.value.saved)
        assertEquals(ListSaveState.SAVE_ERROR, viewModel.listSaveState.value.error)
    }

    @Test
    fun `打开与关闭编辑弹窗都会清掉保存状态`() = runTest {
        listFlow.value = ShoppingList(
            id = "l1", name = "测试清单", colorHex = "0xFF0A84FF",
            budgetCap = null, sortRule = ListSortRule.CREATED_DESC, description = null,
        )
        productsFlow.value = emptyList()
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.updateList(viewModel.uiState.value.list!!)
        advanceUntilIdle()
        assertTrue(viewModel.listSaveState.value.saved)

        viewModel.showEditSheet()
        assertEquals(ListSaveState(), viewModel.listSaveState.value)

        viewModel.dismissSheet()
        assertEquals(ListSaveState(), viewModel.listSaveState.value)
    }

    @Test
    fun `编辑 sheet 打开期间数据更新不关闭 sheet`() = runTest {
        val list = ShoppingList(
            id = "l1", name = "测试清单", colorHex = "0xFF0A84FF",
            budgetCap = null, sortRule = ListSortRule.CREATED_DESC, description = null,
        )
        listFlow.value = list
        productsFlow.value = emptyList()

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.showEditSheet()
        assertTrue(viewModel.uiState.value.showEditSheet)

        // 模拟编辑 sheet 打开期间的 DB 更新
        listFlow.value = list.copy(name = "改名后")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.showEditSheet)
        assertEquals("改名后", viewModel.uiState.value.list?.name)
    }

    @Test
    fun `筛选面板只列出清单里已有的商品类型`() = runTest {
        listFlow.value = testList()
        productsFlow.value = listOf(
            createProduct("p1", "A", 100.0, categoryId = "digital"),
            createProduct("p2", "B", 200.0, categoryId = "custom_塞尔达系列"),
            createProduct("p3", "C", 300.0, categoryId = "game-cart"),
            createProduct("p4", "D", 400.0, categoryId = "custom_宿舍用品"),
            // 同一类型多个商品只出一个选项
            createProduct("p5", "E", 500.0, categoryId = "digital"),
        )
        val viewModel = createViewModel()
        advanceUntilIdle()

        // 枚举类型按枚举定义顺序，自定义类型去前缀后按名称排在其后
        assertEquals(
            listOf(
                "game-cart" to "游戏卡带",
                "digital" to "数码产品",
                "custom_塞尔达系列" to "塞尔达系列",
                "custom_宿舍用品" to "宿舍用品",
            ),
            viewModel.uiState.value.categories,
        )
    }

    @Test
    fun `按优先级筛选商品`() = runTest {
        listFlow.value = testList()
        productsFlow.value = listOf(
            createProduct("p1", "A", 100.0, priority = Priority.MUST_BUY),
            createProduct("p2", "B", 200.0, priority = Priority.OPTIONAL),
            createProduct("p3", "C", 300.0, priority = Priority.CASUAL),
        )
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onPriorityFilter(Priority.OPTIONAL)
        assertEquals(setOf("p2"), viewModel.uiState.value.sortedProducts.map { it.id }.toSet())
        assertEquals(1, viewModel.uiState.value.activeFilterCount)
        assertTrue(viewModel.uiState.value.hasFilter)

        viewModel.onPriorityFilter(null)
        assertEquals(3, viewModel.uiState.value.sortedProducts.size)
        assertFalse(viewModel.uiState.value.hasFilter)
    }

    @Test
    fun `按商品类型筛选商品且与优先级叠加`() = runTest {
        listFlow.value = testList()
        productsFlow.value = listOf(
            createProduct("p1", "A", 100.0, categoryId = "game-cart", priority = Priority.MUST_BUY),
            createProduct("p2", "B", 200.0, categoryId = "game-cart", priority = Priority.OPTIONAL),
            createProduct("p3", "C", 300.0, categoryId = "digital", priority = Priority.OPTIONAL),
        )
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onCategoryFilter("game-cart")
        assertEquals(setOf("p1", "p2"), viewModel.uiState.value.sortedProducts.map { it.id }.toSet())

        viewModel.onPriorityFilter(Priority.OPTIONAL)
        assertEquals(setOf("p2"), viewModel.uiState.value.sortedProducts.map { it.id }.toSet())
        assertEquals(2, viewModel.uiState.value.activeFilterCount)

        viewModel.clearFilters()
        assertNull(viewModel.uiState.value.activePriorityFilter)
        assertNull(viewModel.uiState.value.activeCategoryFilter)
        assertEquals(3, viewModel.uiState.value.sortedProducts.size)
    }

    @Test
    fun `筛选不改变清单商品数量与预算合计`() = runTest {
        listFlow.value = testList().copy(budgetCap = 1000.0)
        productsFlow.value = listOf(
            createProduct("p1", "A", 100.0, categoryId = "game-cart"),
            createProduct("p2", "B", 200.0, categoryId = "digital"),
        )
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onCategoryFilter("game-cart")

        assertEquals(listOf("p1"), viewModel.uiState.value.sortedProducts.map { it.id })
        assertEquals(2, viewModel.uiState.value.productCount)
        assertEquals(300.0, viewModel.uiState.value.totalCurrentPrice, 0.0)
    }

    @Test
    fun `清空筛选恢复全部商品`() = runTest {
        listFlow.value = testList()
        productsFlow.value = listOf(
            createProduct("p1", "A", 100.0, categoryId = "game-cart"),
            createProduct("p2", "B", 200.0, categoryId = "digital"),
        )
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onCategoryFilter("game-cart")
        assertEquals(1, viewModel.uiState.value.sortedProducts.size)

        viewModel.clearFilters()
        assertEquals(2, viewModel.uiState.value.sortedProducts.size)
    }

    @Test
    fun `数据更新时保留已选筛选条件`() = runTest {
        listFlow.value = testList()
        productsFlow.value = listOf(
            createProduct("p1", "A", 100.0, categoryId = "game-cart"),
            createProduct("p2", "B", 200.0, categoryId = "digital"),
        )
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onCategoryFilter("digital")
        productsFlow.value = productsFlow.value + createProduct("p3", "C", 300.0, categoryId = "digital")
        advanceUntilIdle()

        assertEquals("digital", viewModel.uiState.value.activeCategoryFilter)
        assertEquals(setOf("p2", "p3"), viewModel.uiState.value.sortedProducts.map { it.id }.toSet())
    }

    @Test
    fun `打开与关闭筛选面板`() = runTest {
        listFlow.value = testList()
        productsFlow.value = emptyList()
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.showFilterSheet()
        assertTrue(viewModel.uiState.value.showFilterSheet)
        viewModel.dismissFilterSheet()
        assertFalse(viewModel.uiState.value.showFilterSheet)
    }

    @Test
    fun `价格排序无价商品排最后`() {
        val withPrice = createProduct("p1", "有价", 100.0)
        val noPrice = createProduct("p2", "无价", null)

        val asc = ListSortRule.PRICE_ASC.sort(listOf(noPrice, withPrice))
        assertEquals("p1", asc[0].id)
        assertEquals("p2", asc[1].id)

        val desc = ListSortRule.PRICE_DESC.sort(listOf(noPrice, withPrice))
        assertEquals("p1", desc[0].id)
        assertEquals("p2", desc[1].id)
    }

    // region 终态商品不计入清单件数与预算

    @Test
    fun `已购买和已放弃的商品不进清单详情`() = runTest {
        // 清单只呈现活跃商品：终态商品属于历史记录，继续计数会让头部件数与列表行数不符，
        // 还会让预算进度条被历史金额撑满。
        listFlow.value = testList()
        productsFlow.value = listOf(
            createProduct("active", "想买", 200.0),
            createProduct("bought", "已买", 700.0).copy(status = ProductStatus.BOUGHT),
            createProduct("abandoned", "已放弃", 300.0).copy(status = ProductStatus.ABANDONED),
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(listOf("active"), state.products.map { it.id })
        assertEquals(1, state.productCount)
        // 预算只算活跃的 200，而不是 200+700+300
        assertEquals(200.0, state.totalCurrentPrice, 0.01)
    }

    @Test
    fun `清单内全是终态商品时件数为零且预算为空`() = runTest {
        listFlow.value = testList().copy(budgetCap = 1000.0)
        productsFlow.value = listOf(
            createProduct("bought", "已买", 700.0).copy(status = ProductStatus.BOUGHT),
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.products.isEmpty())
        assertTrue(state.sortedProducts.isEmpty())
        assertEquals(0, state.productCount)
        assertEquals(0.0, state.totalCurrentPrice, 0.01)
    }

    @Test
    fun `筛选面板的类型选项只来自活跃商品`() = runTest {
        listFlow.value = testList()
        productsFlow.value = listOf(
            createProduct("active", "想买", 200.0, categoryId = "digital"),
            createProduct("bought", "已买", 700.0, categoryId = "game_cart")
                .copy(status = ProductStatus.BOUGHT),
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        // 已购买商品的 game_cart 不应出现在筛选面板里（该清单没有活跃商品属于它）
        assertEquals(listOf("digital"), viewModel.uiState.value.categories.map { it.first })
    }

    @Test
    fun `ViewModel 预计算决策分区并沿用清单排序规则`() = runTest {
        listFlow.value = testList().copy(sortRule = ListSortRule.PRICE_ASC)
        productsFlow.value = listOf(
            createProduct("r2", "决策高价", 300.0).copy(status = ProductStatus.REVIEW_DUE),
            createProduct("r1", "决策低价", 100.0).copy(status = ProductStatus.REVIEW_DUE),
            createProduct("o1", "其余", 200.0).copy(status = ProductStatus.CAPTURED),
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(listOf("r1", "r2"), viewModel.uiState.value.decisionProducts.map { it.id })
        assertEquals(listOf("o1"), viewModel.uiState.value.restProducts.map { it.id })

        viewModel.setSort(ListSortRule.PRICE_DESC)
        assertEquals(listOf("r2", "r1"), viewModel.uiState.value.decisionProducts.map { it.id })
    }

    @Test
    fun `清单详情按双轨分区并支持刚需一键勾选与撤销`() = runTest {
        listFlow.value = testList()
        val need = createProduct("n1", "电动牙刷头", 49.0).copy(intent = PurchaseIntent.NEED)
        val wantDue = createProduct("w1", "耳机", 699.0).copy(intent = PurchaseIntent.WANT, status = ProductStatus.REVIEW_DUE)
        val wantWait = createProduct("w2", "键盘", 399.0).copy(intent = PurchaseIntent.WANT, status = ProductStatus.WAITING_PRICE)
        productsFlow.value = listOf(need, wantDue, wantWait)

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(listOf("n1"), viewModel.uiState.value.needProducts.map { it.id })
        assertEquals(listOf("w1"), viewModel.uiState.value.wantDecisionProducts.map { it.id })
        assertEquals(listOf("w2"), viewModel.uiState.value.wantWaitingProducts.map { it.id })

        viewModel.quickBoughtEvents.test {
            viewModel.quickMarkBought(need)
            advanceUntilIdle()
            val event = awaitItem()
            assertEquals("n1", event.originalProduct.id)
            coVerify { productRepository.saveProductWithLists(match { it.id == "n1" && it.status == ProductStatus.BOUGHT }) }

            viewModel.undoQuickBought(event.originalProduct)
            advanceUntilIdle()
            coVerify { productRepository.saveProductWithLists(match { it.id == "n1" && it.status == ProductStatus.CAPTURED }) }
            cancelAndIgnoreRemainingEvents()
        }
    }

    // endregion

    private fun createViewModel(): ListDetailViewModel {
        return ListDetailViewModel(
            savedStateHandle = SavedStateHandle(mapOf("listId" to "l1")),
            shoppingListRepository = shoppingListRepository,
            festivalRepository = festivalRepository,
            productRepository = productRepository,
            executeProductActionUseCase = executeProductActionUseCase,
            exactReminderPlanner = exactReminderPlanner,
        )
    }

    private fun testList(): ShoppingList = ShoppingList(
        id = "l1", name = "测试清单", colorHex = "0xFF0A84FF",
        budgetCap = null, sortRule = ListSortRule.CREATED_DESC, description = null,
    )

    private fun createProduct(
        id: String,
        title: String,
        price: Double?,
        categoryId: String = "digital",
        priority: Priority = Priority.OPTIONAL,
    ): Product = product(
        id = id,
        title = title,
        categoryId = categoryId,
        priority = priority,
        currentPrice = price,
        listIds = listOf("l1"),
        createdAt = Instant.now(),
        updatedAt = Instant.now(),
    )
}
