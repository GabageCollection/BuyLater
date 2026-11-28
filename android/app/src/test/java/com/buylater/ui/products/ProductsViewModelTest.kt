package com.buylater.ui.products

import com.buylater.data.local.FilterPreferences
import com.buylater.data.local.FilterSnapshot
import com.buylater.domain.repository.FestivalRepository
import com.buylater.domain.repository.ProductRepository
import com.buylater.domain.repository.ShoppingListRepository
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.ShoppingFestival
import com.buylater.domain.model.ShoppingList
import com.buylater.testing.MainDispatcherRule
import com.buylater.testing.product
import io.mockk.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ProductsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var shoppingListRepository: ShoppingListRepository
    private lateinit var productRepository: ProductRepository
    private lateinit var festivalRepository: FestivalRepository
    private lateinit var filterPreferences: FilterPreferences

    private val listsFlow = MutableStateFlow<List<ShoppingList>>(emptyList())
    private val productsFlow = MutableStateFlow<List<Product>>(emptyList())
    private val festivalsFlow = MutableStateFlow(emptyList<ShoppingFestival>())

    @Before
    fun setup() {
        shoppingListRepository = mockk()
        productRepository = mockk()
        festivalRepository = mockk()
        filterPreferences = mockk(relaxed = true)

        every { shoppingListRepository.getAllLists() } returns listsFlow
        every { productRepository.getAllProducts() } returns productsFlow
        every { festivalRepository.loadPresetFestivalsFlow() } returns festivalsFlow
        coEvery { filterPreferences.load() } returns FilterSnapshot()
    }

    @Test
    fun `初始状态加载清单和商品`() = runTest {
        productsFlow.value = listOf(createProduct("p1", "测试商品", 200.0))

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.allProducts.size)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `无筛选时包含已购买和已放弃商品`() = runTest {
        productsFlow.value = listOf(
            createProduct("p1", "已购买", 100.0, status = ProductStatus.BOUGHT),
            createProduct("p2", "已放弃", 200.0, status = ProductStatus.ABANDONED),
            createProduct("p3", "记录中", 300.0, status = ProductStatus.CAPTURED),
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(setOf("p1", "p2", "p3"), viewModel.uiState.value.filteredProducts.map { it.id }.toSet())
        assertEquals(setOf("p1", "p2", "p3"), viewModel.uiState.value.restProducts.map { it.id }.toSet())
    }

    @Test
    fun `终态筛选只返回对应状态商品`() = runTest {
        productsFlow.value = listOf(
            createProduct("bought", "已购买", 100.0, status = ProductStatus.BOUGHT),
            createProduct("abandoned", "已放弃", 200.0, status = ProductStatus.ABANDONED),
            createProduct("active", "记录中", 300.0, status = ProductStatus.CAPTURED),
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onStatusGroupFilter(StatusGroupFilter.BOUGHT)
        assertEquals(listOf("bought"), viewModel.uiState.value.filteredProducts.map { it.id })

        viewModel.onStatusGroupFilter(StatusGroupFilter.ABANDONED)
        assertEquals(listOf("abandoned"), viewModel.uiState.value.filteredProducts.map { it.id })
    }

    @Test
    fun `统计眉题只统计活动商品和待决策商品`() = runTest {
        productsFlow.value = listOf(
            createProduct("decision", "待决策", 100.0, status = ProductStatus.READY_TO_BUY),
            createProduct("active", "记录中", 200.0, status = ProductStatus.CAPTURED),
            createProduct("bought", "已购买", 300.0, status = ProductStatus.BOUGHT),
            createProduct("abandoned", "已放弃", 400.0, status = ProductStatus.ABANDONED),
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.activeProductCount)
        assertEquals(1, viewModel.uiState.value.decisionProductCount)
    }

    @Test
    fun `未分类筛选排除清单商品`() = runTest {
        productsFlow.value = listOf(
            createProduct("p1", "清单商品", 100.0, listIds = listOf("default")),
            createProduct("p2", "未分类商品", 200.0, listIds = emptyList()),
        )

        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onUnlistedToggle()

        assertEquals(1, viewModel.uiState.value.filteredProducts.size)
        assertEquals("p2", viewModel.uiState.value.filteredProducts.first().id)
    }

    @Test
    fun `多清单筛选`() = runTest {
        listsFlow.value = listOf(com.buylater.testing.shoppingList(id = "l1"), com.buylater.testing.shoppingList(id = "l2"))
        productsFlow.value = listOf(
            createProduct("p1", "A", 100.0, listIds = listOf("l1")),
            createProduct("p2", "B", 200.0, listIds = listOf("l2")),
        )

        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.toggleListFilter("l2")

        assertEquals(1, viewModel.uiState.value.filteredProducts.size)
        assertEquals("p2", viewModel.uiState.value.filteredProducts.first().id)
    }

    @Test
    fun `筛选状态改变时持久化`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onUnlistedToggle()
        advanceUntilIdle()

        coVerify { filterPreferences.save(match { it.unlistedOnly }) }
    }

    @Test
    fun `状态分组筛选按组内状态过滤`() = runTest {
        productsFlow.value = listOf(
            createProduct("p1", "冷静中", 100.0, status = ProductStatus.COOLING),
            createProduct("p2", "等降价", 200.0, status = ProductStatus.WAITING_PRICE),
            createProduct("p3", "已记录", 300.0, status = ProductStatus.CAPTURED),
        )

        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onStatusGroupFilter(StatusGroupFilter.WAITING)

        assertEquals(listOf("p1", "p2"), viewModel.uiState.value.filteredProducts.map { it.id })
        assertEquals(StatusGroupFilter.WAITING, viewModel.uiState.value.activeStatusGroup)
    }

    @Test
    fun `该做决定了组只含 REVIEW_DUE 与 READY_TO_BUY`() = runTest {
        productsFlow.value = listOf(
            createProduct("p1", "待复盘", 100.0, status = ProductStatus.REVIEW_DUE),
            createProduct("p2", "可购买", 200.0, status = ProductStatus.READY_TO_BUY),
            createProduct("p3", "冷静中", 300.0, status = ProductStatus.COOLING),
        )

        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onStatusGroupFilter(StatusGroupFilter.DECIDABLE)

        assertEquals(listOf("p1", "p2"), viewModel.uiState.value.filteredProducts.map { it.id })
    }

    @Test
    fun `状态分组筛选持久化并存组名`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onStatusGroupFilter(StatusGroupFilter.DECIDABLE)
        advanceUntilIdle()

        coVerify { filterPreferences.save(match { it.activeStatus == "DECIDABLE" }) }
    }

    @Test
    fun `旧版状态 id 恢复时映射到对应分组`() = runTest {
        coEvery { filterPreferences.load() } returns FilterSnapshot(activeStatus = "cooling")

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(StatusGroupFilter.WAITING, viewModel.uiState.value.activeStatusGroup)
    }

    @Test
    fun `无法识别的状态筛选恢复时回退 null`() = runTest {
        coEvery { filterPreferences.load() } returns FilterSnapshot(activeStatus = "nonexistent")

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.activeStatusGroup)
    }

    @Test
    fun `派生数据按决策分区拆分且互斥`() = runTest {
        productsFlow.value = listOf(
            createProduct("p1", "可购买", 100.0, status = ProductStatus.READY_TO_BUY),
            createProduct("p2", "普通", 200.0, status = ProductStatus.CAPTURED),
            // 目标价 100 低于当前价 300，尚未达成 → 留在其余分区
            createProduct("p3", "未到目标价", 300.0, status = ProductStatus.CAPTURED, targetPrice = 100.0),
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(listOf("p1"), state.decisionProducts.map { it.id })
        assertEquals(listOf("p3", "p2"), state.restProducts.map { it.id })
        // 互斥：同一商品只出现一次
        val all = state.decisionProducts + state.restProducts
        assertEquals(all.size, all.map { it.id }.toSet().size)
    }

    @Test
    fun `条件已达成但尚未刷新入库的商品也进决策分区`() = runTest {
        // 列表页此前直接渲染数据库中的持久化状态，导致"已达成目标价但后台还没刷新"的
        // 商品在列表显示"记录中"、点进详情才显示"可购买"。这里断言两个页面口径一致。
        productsFlow.value = listOf(
            createProduct("p1", "已到目标价", 300.0, status = ProductStatus.CAPTURED, targetPrice = 500.0),
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(ProductStatus.READY_TO_BUY, state.allProducts.first().status)
        assertEquals(listOf("p1"), state.decisionProducts.map { it.id })
        assertTrue(state.restProducts.isEmpty())
    }

    @Test
    fun `未分类筛选计入筛选数量与高级筛选标记`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onUnlistedToggle()

        assertTrue(viewModel.uiState.value.hasAdvancedFilters)
        assertEquals(1, viewModel.uiState.value.activeFilterCount)
    }

    @Test
    fun `清空全部筛选连同未分类一起重置`() = runTest {
        productsFlow.value = listOf(
            createProduct("p1", "清单商品", 100.0, listIds = listOf("default")),
            createProduct("p2", "未分类商品", 200.0, listIds = emptyList()),
        )

        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onUnlistedToggle()
        viewModel.toggleListFilter("default")
        viewModel.onStatusGroupFilter(StatusGroupFilter.RECORDED)
        viewModel.clearAllFilters()

        val state = viewModel.uiState.value
        assertFalse(state.unlistedOnly)
        assertTrue(state.selectedListIds.isEmpty())
        assertNull(state.activeStatusGroup)
        assertFalse(state.hasAdvancedFilters)
        assertEquals(0, state.activeFilterCount)
        assertEquals(2, state.filteredProducts.size)
    }

    @Test
    fun `切换决策分区展开不触发持久化与重算`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.decisionExpanded)
        viewModel.toggleDecisionExpansion()

        assertFalse(viewModel.uiState.value.decisionExpanded)
        coVerify(exactly = 0) { filterPreferences.save(any()) }
    }

    @Test
    fun `开关筛选面板不触发持久化与重算`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.showFilterPanel()
        advanceUntilIdle()

        // 瞬态 UI 变化不写 DataStore
        coVerify(exactly = 0) { filterPreferences.save(any()) }
        assertTrue(viewModel.uiState.value.showFilterPanel)
    }

    @Test
    fun `价格区间边界值只命中一个区间`() = runTest {
        productsFlow.value = listOf(
            createProduct("p1", "四百九十九", 499.0),
            createProduct("p2", "五百", 500.0),
            createProduct("p3", "两千", 2000.0),
            createProduct("p4", "两千零一", 2001.0),
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onPriceRangeFilter(PriceRangeFilter.UNDER_500)
        assertEquals(listOf("p1"), viewModel.uiState.value.filteredProducts.map { it.id })

        viewModel.onPriceRangeFilter(PriceRangeFilter.BETWEEN_500_2000)
        assertEquals(listOf("p2", "p3"), viewModel.uiState.value.filteredProducts.map { it.id })

        viewModel.onPriceRangeFilter(PriceRangeFilter.OVER_2000)
        assertEquals(listOf("p4"), viewModel.uiState.value.filteredProducts.map { it.id })
    }

    @Test
    fun `combined filters preserve order price semantics and global counts`() = runTest {
        listsFlow.value = listOf(com.buylater.testing.shoppingList(id = "l1"), com.buylater.testing.shoppingList(id = "l2"))
        festivalsFlow.value = listOf(com.buylater.testing.festival(id = "f1"), com.buylater.testing.festival(id = "f2"))
        productsFlow.value = listOf(
            product(id = "match1", listIds = listOf("l1", "l1"), status = ProductStatus.READY_TO_BUY,
                currentPrice = 500.0, targetPrice = 500.0, festivalId = "f1"),
            product(id = "match2", listIds = listOf("l2"), status = ProductStatus.REVIEW_DUE,
                currentPrice = 2000.0, festivalId = "f1"),
            product(id = "wrongFestival", listIds = listOf("l1"), status = ProductStatus.READY_TO_BUY,
                currentPrice = 600.0, targetPrice = 600.0, festivalId = "f2"),
            product(id = "noPrice", listIds = listOf("l1"), status = ProductStatus.REVIEW_DUE,
                festivalId = "f1"),
            product(id = "nan", listIds = listOf("l1"), status = ProductStatus.REVIEW_DUE,
                currentPrice = Double.NaN, festivalId = "f1"),
            product(id = "bought", listIds = listOf("l1"), status = ProductStatus.BOUGHT,
                currentPrice = 600.0, festivalId = "f1"),
        )
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.toggleListFilter("l1")
        viewModel.toggleListFilter("l2")
        viewModel.onStatusGroupFilter(StatusGroupFilter.DECIDABLE)
        viewModel.onPriorityFilter(com.buylater.domain.model.Priority.OPTIONAL)
        viewModel.onPriceRangeFilter(PriceRangeFilter.BETWEEN_500_2000)
        viewModel.onFestivalFilter("f1")

        assertEquals(listOf("match1", "match2"), viewModel.uiState.value.filteredProducts.map { it.id })
        assertEquals(5, viewModel.uiState.value.activeProductCount)
        assertEquals(5, viewModel.uiState.value.decisionProductCount)

        viewModel.onUnlistedToggle()
        assertEquals(listOf("match1", "match2"), viewModel.uiState.value.filteredProducts.map { it.id })
        viewModel.clearAllFilters()
        assertEquals(productsFlow.value, viewModel.uiState.value.filteredProducts)
        assertEquals(5, viewModel.uiState.value.decisionProducts.size)
        assertEquals(listOf("bought"), viewModel.uiState.value.restProducts.map { it.id })
    }

    @Test
    fun `初始化 load 完成前的手动筛选不会被异步旧快照覆盖`() = runTest {
        val loadGate = kotlinx.coroutines.CompletableDeferred<FilterSnapshot>()
        coEvery { filterPreferences.load() } coAnswers { loadGate.await() }
        productsFlow.value = listOf(
            createProduct("p1", "已购买", 100.0, status = ProductStatus.BOUGHT),
            createProduct("p2", "记录中", 200.0, status = ProductStatus.CAPTURED),
        )

        val viewModel = createViewModel()
        viewModel.onStatusGroupFilter(StatusGroupFilter.BOUGHT)
        loadGate.complete(FilterSnapshot(activeStatus = "RECORDED"))
        advanceUntilIdle()

        assertEquals(StatusGroupFilter.BOUGHT, viewModel.uiState.value.activeStatusGroup)
        assertEquals(listOf("p1"), viewModel.uiState.value.filteredProducts.map { it.id })
    }

    private fun createViewModel(): ProductsViewModel {
        return ProductsViewModel(
            shoppingListRepository = shoppingListRepository,
            productRepository = productRepository,
            festivalRepository = festivalRepository,
            filterPreferences = filterPreferences,
        )
    }

    private fun createProduct(
        id: String,
        title: String,
        price: Double,
        status: ProductStatus = ProductStatus.CAPTURED,
        listIds: List<String> = emptyList(),
        targetPrice: Double? = null,
    ): Product = product(
        id = id,
        title = title,
        categoryId = "digital",
        status = status,
        currentPrice = price,
        targetPrice = targetPrice ?: price.takeIf { status == ProductStatus.READY_TO_BUY },
        coolingEndAt = Instant.now().plusSeconds(86_400L).takeIf { status == ProductStatus.COOLING },
        listIds = listIds,
        createdAt = Instant.now(),
        updatedAt = Instant.now(),
    )
}
