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
            createProduct("p3", "达目标价", 300.0, status = ProductStatus.CAPTURED, targetPrice = 500.0),
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        // updatedAt 均取当前时间，倒序相对顺序不稳定，这里用集合断言
        assertEquals(setOf("p1", "p3"), state.decisionProducts.map { it.id }.toSet())
        assertEquals(listOf("p2"), state.restProducts.map { it.id })
        // 互斥：同一商品只出现一次
        val all = state.decisionProducts + state.restProducts
        assertEquals(all.size, all.map { it.id }.toSet().size)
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
            createProduct("p1", "九十九", 99.0),
            createProduct("p2", "一百", 100.0),
            createProduct("p3", "五百", 500.0),
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        // 上限为开区间：100 不属于"100元以下"
        viewModel.onPriceRangeFilter(PriceRangeFilter.UNDER_100)
        assertEquals(listOf("p1"), viewModel.uiState.value.filteredProducts.map { it.id })

        // 100 命中"100-500元"，500 不命中
        viewModel.onPriceRangeFilter(PriceRangeFilter.BETWEEN_100_500)
        assertEquals(listOf("p2"), viewModel.uiState.value.filteredProducts.map { it.id })

        viewModel.onPriceRangeFilter(PriceRangeFilter.BETWEEN_500_1000)
        assertEquals(listOf("p3"), viewModel.uiState.value.filteredProducts.map { it.id })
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
        targetPrice = targetPrice,
        listIds = listIds,
        createdAt = Instant.now(),
        updatedAt = Instant.now(),
    )
}
