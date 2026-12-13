package com.buylater.ui.products

import com.buylater.core.util.AppClock
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.ShoppingFestival
import com.buylater.domain.model.ShoppingList
import com.buylater.domain.repository.FestivalRepository
import com.buylater.domain.repository.ProductRepository
import com.buylater.domain.repository.ShoppingListRepository
import com.buylater.testing.MainDispatcherRule
import com.buylater.testing.product
import io.mockk.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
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

    private val listsFlow = MutableStateFlow<List<ShoppingList>>(emptyList())
    private val productsFlow = MutableStateFlow<List<Product>>(emptyList())
    private val festivalsFlow = MutableStateFlow(emptyList<ShoppingFestival>())

    @Before
    fun setup() {
        shoppingListRepository = mockk()
        productRepository = mockk()
        festivalRepository = mockk()

        every { shoppingListRepository.getAllLists() } returns listsFlow
        every { productRepository.getAllProducts() } returns productsFlow
        every { festivalRepository.loadPresetFestivalsFlow() } returns festivalsFlow
    }

    @Test
    fun `记录页仅展示终态历史并按时间倒序排列`() = runTest {
        val t1 = Instant.parse("2026-05-01T10:00:00Z")
        val t2 = Instant.parse("2026-05-02T10:00:00Z")
        productsFlow.value = listOf(
            product(id = "active", title = "活跃", status = ProductStatus.CAPTURED),
            product(id = "bought", title = "已买", status = ProductStatus.BOUGHT, purchasedAt = t1, purchasedPrice = 120.0),
            product(id = "abandoned", title = "已放弃", status = ProductStatus.ABANDONED, updatedAt = t2, targetPrice = 300.0),
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(1, state.activeProductCount)
        assertEquals(2, state.historyProductCount)
        assertEquals(listOf("abandoned", "bought"), state.historyProducts.map { it.id })
    }

    @Test
    fun `按已买下与已放弃和关键词筛选历史记录`() = runTest {
        productsFlow.value = listOf(
            product(id = "b1", title = "电动牙刷头", status = ProductStatus.BOUGHT, purchasedPrice = 49.0),
            product(id = "a1", title = "机械键盘", status = ProductStatus.ABANDONED, abandonedReason = "桌子放不下"),
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.selectFilter(RecordFilter.BOUGHT)
        advanceUntilIdle()
        assertEquals(listOf("b1"), viewModel.uiState.value.historyProducts.map { it.id })

        viewModel.selectFilter(RecordFilter.ABANDONED)
        advanceUntilIdle()
        assertEquals(listOf("a1"), viewModel.uiState.value.historyProducts.map { it.id })

        viewModel.selectFilter(RecordFilter.ALL)
        viewModel.toggleSearch()
        viewModel.onSearchQueryChange("桌子")
        advanceUntilIdle()
        assertEquals(listOf("a1"), viewModel.uiState.value.historyProducts.map { it.id })
    }

    @Test
    fun `派生状态包含理性消费复盘统计`() = runTest {
        val now = Instant.now()
        productsFlow.value = listOf(
            product(
                id = "a1",
                status = ProductStatus.ABANDONED,
                targetPrice = 300.0,
                coolingStartAt = now.minusSeconds(86_400L),
            ),
            product(
                id = "b1",
                status = ProductStatus.BOUGHT,
                purchasedPrice = 200.0,
                coolingStartAt = now.minusSeconds(86_400L),
            ),
        )
        val viewModel = createViewModel()
        advanceUntilIdle()

        val summary = viewModel.uiState.value.reviewSummary
        assertTrue(summary.hasHistory)
        assertEquals(1, summary.abandonedCount)
        assertEquals(300.0, summary.savedAmount, 0.01)
        assertEquals(1, summary.boughtCount)
        assertEquals(200.0, summary.spentAmount, 0.01)
        assertEquals(50, summary.cooledAbandonRatePercent)
    }

    @Test
    fun `按本月今年全部切换时间范围并按月分组历史记录`() = runTest {
        val fixedNow = Instant.parse("2026-12-08T10:00:00Z")
        productsFlow.value = listOf(
            product(id = "dec", title = "12月买下", status = ProductStatus.BOUGHT, purchasedAt = Instant.parse("2026-12-05T10:00:00Z"), purchasedPrice = 100.0),
            product(id = "nov", title = "11月放弃", status = ProductStatus.ABANDONED, updatedAt = Instant.parse("2026-11-20T10:00:00Z"), targetPrice = 250.0),
            product(id = "lastYear", title = "去年买下", status = ProductStatus.BOUGHT, purchasedAt = Instant.parse("2025-08-01T10:00:00Z"), purchasedPrice = 500.0),
        )
        val viewModel = ProductsViewModel(
            shoppingListRepository = shoppingListRepository,
            productRepository = productRepository,
            festivalRepository = festivalRepository,
            clock = AppClock().apply { refresh(fixedNow) },
        )
        advanceUntilIdle()

        // 默认全部：3 条分 3 个月
        assertEquals(3, viewModel.uiState.value.historyMonthGroups.size)
        assertEquals("2026年12月", viewModel.uiState.value.historyMonthGroups[0].label)
        assertEquals(3, viewModel.uiState.value.totalHistoryCount)

        // 切换到本月：仅保留 12 月，totalHistoryCount 保持 3 以便顶部切换条继续可见
        viewModel.selectPeriod(ReviewPeriod.THIS_MONTH)
        advanceUntilIdle()
        assertEquals(listOf("dec"), viewModel.uiState.value.historyProducts.map { it.id })
        assertEquals(100.0, viewModel.uiState.value.reviewSummary.spentAmount, 0.01)
        assertEquals(0.0, viewModel.uiState.value.reviewSummary.savedAmount, 0.01)
        assertTrue(viewModel.uiState.value.hasAnyHistory)

        // 切换到今年：包含 12 月与 11 月，不包含 2025 年
        viewModel.selectPeriod(ReviewPeriod.THIS_YEAR)
        advanceUntilIdle()
        assertEquals(listOf("dec", "nov"), viewModel.uiState.value.historyProducts.map { it.id })
        assertEquals(2, viewModel.uiState.value.historyMonthGroups.size)
    }

    private fun createViewModel() = ProductsViewModel(
        shoppingListRepository = shoppingListRepository,
        productRepository = productRepository,
        festivalRepository = festivalRepository,
    )
}
