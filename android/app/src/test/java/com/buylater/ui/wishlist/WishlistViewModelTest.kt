package com.buylater.ui.wishlist

import app.cash.turbine.test
import com.buylater.data.local.entity.ProductEntity
import com.buylater.data.repository.ProductRepository
import com.buylater.data.repository.toDomain
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.ProductStatus
import io.mockk.every
import io.mockk.mockk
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

// ============================================================
// 测试辅助工厂方法
// ============================================================

/** 创建一个 Product 领域对象（使用默认值） */
private fun testProduct(
    id: String = "1",
    name: String = "测试商品",
    category: ProductCategory = ProductCategory.OTHER,
    status: ProductStatus = ProductStatus.WANT_TO_BUY,
    currentPrice: Double? = null,
    targetPrice: Double? = null,
    tags: List<String> = emptyList(),
    festivalTags: List<String> = emptyList(),
    note: String? = null,
    priority: Int = 3,
    createdAt: Instant = Instant.now(),
    updatedAt: Instant = Instant.now(),
): Product = Product(
    id = id, name = name, category = category, status = status,
    currentPrice = currentPrice, targetPrice = targetPrice,
    tags = tags, festivalTags = festivalTags,
    targetDate = null, releaseDate = null,
    coolingDays = null, coolingStart = null,
    series = null, note = note, imagePath = null, link = null,
    priority = priority,
    actualPrice = null, purchasedAt = null,
    createdAt = createdAt, updatedAt = updatedAt,
)

/** 创建一个 ProductEntity（用于 mock Repository 返回） */
private fun productEntity(
    id: String = "1",
    name: String = "测试商品",
    category: String = "other",
    status: String = "want",
    currentPrice: Double? = null,
    targetPrice: Double? = null,
    tags: String? = "[]",
    festivalTags: String? = "[]",
    note: String? = null,
    priority: Int = 3,
    createdAt: Long = System.currentTimeMillis(),
    updatedAt: Long = System.currentTimeMillis(),
): ProductEntity = ProductEntity(
    id = id, name = name, category = category, status = status,
    currentPrice = currentPrice, targetPrice = targetPrice,
    tags = tags, festivalTags = festivalTags,
    targetDate = null, releaseDate = null,
    coolingDays = null, coolingStart = null,
    series = null, note = note, imagePath = null, link = null,
    priority = priority,
    actualPrice = null, purchasedAt = null,
    createdAt = createdAt, updatedAt = updatedAt,
)

// ============================================================
// WishlistUiState — 纯逻辑测试（不依赖 ViewModel / Repository）
// ============================================================

class WishlistUiStateFilteredProductsTest {

    private val now = Instant.now()

    // ---- 搜索过滤 ----

    @Test
    fun `搜索 空查询 应返回全部商品`() {
        val p1 = testProduct(id = "1", name = "塞尔达", createdAt = now.plusSeconds(10))
        val p2 = testProduct(id = "2", name = "手柄", createdAt = now)
        val state = WishlistUiState(allProducts = listOf(p1, p2), searchQuery = "")

        val result = state.filteredProducts

        assertEquals(2, result.size)
    }

    @Test
    fun `搜索 匹配名称 应过滤`() {
        val p1 = testProduct(id = "1", name = "塞尔达传说")
        val p2 = testProduct(id = "2", name = "手柄")
        val state = WishlistUiState(allProducts = listOf(p1, p2), searchQuery = "塞尔达")

        val result = state.filteredProducts

        assertEquals(1, result.size)
        assertEquals("塞尔达传说", result[0].name)
    }

    @Test
    fun `搜索 匹配备注 应过滤`() {
        val p1 = testProduct(id = "1", name = "某商品", note = "双11必买")
        val p2 = testProduct(id = "2", name = "另一商品", note = null)
        val state = WishlistUiState(allProducts = listOf(p1, p2), searchQuery = "双11")

        val result = state.filteredProducts

        assertEquals(1, result.size)
        assertEquals("某商品", result[0].name)
    }

    @Test
    fun `搜索 大小写不敏感`() {
        val p1 = testProduct(id = "1", name = "Zelda 塞尔达")
        val state = WishlistUiState(allProducts = listOf(p1), searchQuery = "zelda")

        val result = state.filteredProducts

        assertEquals(1, result.size)
    }

    @Test
    fun `搜索 无匹配 应返回空列表`() {
        val p1 = testProduct(id = "1", name = "塞尔达")
        val state = WishlistUiState(allProducts = listOf(p1), searchQuery = "不存在的关键词")

        val result = state.filteredProducts

        assertTrue(result.isEmpty())
    }

    @Test
    fun `搜索 前后空白应 trim`() {
        val p1 = testProduct(id = "1", name = "塞尔达")
        val state = WishlistUiState(allProducts = listOf(p1), searchQuery = "  塞尔达  ")

        val result = state.filteredProducts

        assertEquals(1, result.size)
    }

    // ---- 状态过滤 ----

    @Test
    fun `状态筛选 空筛选 应返回全部`() {
        val p1 = testProduct(id = "1", name = "A", status = ProductStatus.WANT_TO_BUY)
        val p2 = testProduct(id = "2", name = "B", status = ProductStatus.PURCHASED)
        val state = WishlistUiState(allProducts = listOf(p1, p2), activeStatusFilter = null)

        val result = state.filteredProducts

        assertEquals(2, result.size)
    }

    @Test
    fun `状态筛选 选想买 应只返回想买商品`() {
        val p1 = testProduct(id = "1", name = "A", status = ProductStatus.WANT_TO_BUY)
        val p2 = testProduct(id = "2", name = "B", status = ProductStatus.PURCHASED)
        val state = WishlistUiState(allProducts = listOf(p1, p2), activeStatusFilter = ProductStatus.WANT_TO_BUY)

        val result = state.filteredProducts

        assertEquals(1, result.size)
        assertEquals(ProductStatus.WANT_TO_BUY, result[0].status)
    }

    // ---- 类型过滤 ----

    @Test
    fun `类型筛选 选游戏卡带 应只返回游戏卡带`() {
        val p1 = testProduct(id = "1", name = "A", category = ProductCategory.GAME_CART)
        val p2 = testProduct(id = "2", name = "B", category = ProductCategory.DIGITAL)
        val state = WishlistUiState(allProducts = listOf(p1, p2), activeCategoryFilter = ProductCategory.GAME_CART)

        val result = state.filteredProducts

        assertEquals(1, result.size)
        assertEquals(ProductCategory.GAME_CART, result[0].category)
    }

    // ---- 购物节过滤 ----

    @Test
    fun `购物节筛选 选双11 应只返回标记双11的商品`() {
        val p1 = testProduct(id = "1", name = "A", festivalTags = listOf("double11", "618"))
        val p2 = testProduct(id = "2", name = "B", festivalTags = listOf("618"))
        val state = WishlistUiState(allProducts = listOf(p1, p2), activeFestivalFilter = "double11")

        val result = state.filteredProducts

        assertEquals(1, result.size)
        assertEquals("A", result[0].name)
    }

    // ---- 排序 ----

    @Test
    fun `排序 最新添加`() {
        val p1 = testProduct(id = "1", name = "旧商品", createdAt = now.minusSeconds(100))
        val p2 = testProduct(id = "2", name = "新商品", createdAt = now)
        val state = WishlistUiState(allProducts = listOf(p1, p2), sortOption = SortOption.NEWEST)

        val result = state.filteredProducts

        assertEquals("新商品", result[0].name)
        assertEquals("旧商品", result[1].name)
    }

    @Test
    fun `排序 最早添加`() {
        val p1 = testProduct(id = "1", name = "旧商品", createdAt = now.minusSeconds(100))
        val p2 = testProduct(id = "2", name = "新商品", createdAt = now)
        val state = WishlistUiState(allProducts = listOf(p1, p2), sortOption = SortOption.OLDEST)

        val result = state.filteredProducts

        assertEquals("旧商品", result[0].name)
        assertEquals("新商品", result[1].name)
    }

    @Test
    fun `排序 价格从高到低`() {
        val p1 = testProduct(id = "1", name = "便宜", currentPrice = 100.0)
        val p2 = testProduct(id = "2", name = "贵", currentPrice = 500.0)
        val state = WishlistUiState(allProducts = listOf(p1, p2), sortOption = SortOption.PRICE_HIGH)

        val result = state.filteredProducts

        assertEquals("贵", result[0].name)
        assertEquals("便宜", result[1].name)
    }

    @Test
    fun `排序 价格从低到高`() {
        val p1 = testProduct(id = "1", name = "便宜", currentPrice = 100.0)
        val p2 = testProduct(id = "2", name = "贵", currentPrice = 500.0)
        val state = WishlistUiState(allProducts = listOf(p1, p2), sortOption = SortOption.PRICE_LOW)

        val result = state.filteredProducts

        assertEquals("便宜", result[0].name)
        assertEquals("贵", result[1].name)
    }

    @Test
    fun `排序 优先级`() {
        val p1 = testProduct(id = "1", name = "低优先级", priority = 2)
        val p2 = testProduct(id = "2", name = "高优先级", priority = 5)
        val state = WishlistUiState(allProducts = listOf(p1, p2), sortOption = SortOption.PRIORITY)

        val result = state.filteredProducts

        assertEquals("高优先级", result[0].name)
        assertEquals("低优先级", result[1].name)
    }

    @Test
    fun `排序 null价格 应视为0`() {
        val p1 = testProduct(id = "1", name = "无价", currentPrice = null)
        val p2 = testProduct(id = "2", name = "有价", currentPrice = 100.0)
        val state = WishlistUiState(allProducts = listOf(p1, p2), sortOption = SortOption.PRICE_LOW)

        val result = state.filteredProducts

        // null 被视为 0.0，所以"无价"应排在前面
        assertEquals("无价", result[0].name)
        assertEquals("有价", result[1].name)
    }

    // ---- 组合过滤 ----

    @Test
    fun `组合 搜索+状态+排序 应同时生效`() {
        val p1 = testProduct(id = "1", name = "塞尔达", status = ProductStatus.WANT_TO_BUY, currentPrice = 300.0)
        val p2 = testProduct(id = "2", name = "塞尔达攻略", status = ProductStatus.WANT_TO_BUY, currentPrice = 100.0)
        val p3 = testProduct(id = "3", name = "塞尔达", status = ProductStatus.PURCHASED, currentPrice = 200.0)
        val p4 = testProduct(id = "4", name = "手柄", status = ProductStatus.WANT_TO_BUY, currentPrice = 400.0)

        val state = WishlistUiState(
            allProducts = listOf(p1, p2, p3, p4),
            searchQuery = "塞尔达",
            activeStatusFilter = ProductStatus.WANT_TO_BUY,
            sortOption = SortOption.PRICE_LOW,
        )

        val result = state.filteredProducts

        // 应只返回"塞尔达"+"想买"状态，按价格从低到高
        assertEquals(2, result.size)
        assertEquals("塞尔达攻略", result[0].name) // ¥100
        assertEquals("塞尔达", result[1].name)       // ¥300
    }
}

// ============================================================
// WishlistViewModel — 状态管理测试（mock Repository）
// ============================================================

@OptIn(ExperimentalCoroutinesApi::class)
class WishlistViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)
    private lateinit var repository: ProductRepository
    private lateinit var viewModel: WishlistViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // ---- ViewModel 初始化后应从 Repository 加载数据 ----

    @Test
    fun `初始化后 uiState allProducts 应为空(Repository为空时)`() = testScope.runTest {
        every { repository.getAllProducts() } returns flowOf(emptyList())
        viewModel = WishlistViewModel(repository)

        viewModel.uiState.test {
            val initial = awaitItem()
            assertTrue(initial.allProducts.isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `初始化后 应从Repository加载商品到allProducts`() = testScope.runTest {
        val now = System.currentTimeMillis()
        val entities = listOf(
            productEntity(id = "1", name = "塞尔达", createdAt = now),
            productEntity(id = "2", name = "手柄", createdAt = now - 1000),
        )
        every { repository.getAllProducts() } returns flowOf(entities)
        viewModel = WishlistViewModel(repository)

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(2, state.allProducts.size)
            assertEquals("塞尔达", state.allProducts[0].name)
            assertEquals("手柄", state.allProducts[1].name)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `Repository数据更新时 uiState应自动刷新`() = testScope.runTest {
        val now = System.currentTimeMillis()
        val productFlow = MutableStateFlow(
            listOf(productEntity(id = "1", name = "初始商品", createdAt = now))
        )
        every { repository.getAllProducts() } returns productFlow
        viewModel = WishlistViewModel(repository)

        viewModel.uiState.test {
            // 初始状态
            var state = awaitItem()
            assertEquals(1, state.allProducts.size)
            assertEquals("初始商品", state.allProducts[0].name)

            // Repository 新增数据
            productFlow.value = listOf(
                productEntity(id = "1", name = "初始商品", createdAt = now),
                productEntity(id = "2", name = "新商品", createdAt = now + 1000),
            )

            state = awaitItem()
            assertEquals(2, state.allProducts.size)
            cancelAndIgnoreRemainingEvents()
        }
    }

    // ---- onSearch ----

    @Test
    fun `onSearch 应更新searchQuery`() = testScope.runTest {
        every { repository.getAllProducts() } returns flowOf(emptyList())
        viewModel = WishlistViewModel(repository)

        viewModel.uiState.test {
            awaitItem() // 初始状态
            viewModel.onSearch("塞尔达")
            val state = awaitItem()
            assertEquals("塞尔达", state.searchQuery)
            cancelAndIgnoreRemainingEvents()
        }
    }

    // ---- onStatusFilter ----

    @Test
    fun `onStatusFilter 应更新activeStatusFilter`() = testScope.runTest {
        every { repository.getAllProducts() } returns flowOf(emptyList())
        viewModel = WishlistViewModel(repository)

        viewModel.uiState.test {
            awaitItem() // 初始: null
            viewModel.onStatusFilter(ProductStatus.WANT_TO_BUY)
            assertEquals(ProductStatus.WANT_TO_BUY, awaitItem().activeStatusFilter)

            viewModel.onStatusFilter(null)
            assertNull(awaitItem().activeStatusFilter)
            cancelAndIgnoreRemainingEvents()
        }
    }

    // ---- onCategoryFilter ----

    @Test
    fun `onCategoryFilter 应更新activeCategoryFilter`() = testScope.runTest {
        every { repository.getAllProducts() } returns flowOf(emptyList())
        viewModel = WishlistViewModel(repository)

        viewModel.uiState.test {
            awaitItem()
            viewModel.onCategoryFilter(ProductCategory.GAME_CART)
            assertEquals(ProductCategory.GAME_CART, awaitItem().activeCategoryFilter)
            cancelAndIgnoreRemainingEvents()
        }
    }

    // ---- onFestivalFilter ----

    @Test
    fun `onFestivalFilter 应更新activeFestivalFilter`() = testScope.runTest {
        every { repository.getAllProducts() } returns flowOf(emptyList())
        viewModel = WishlistViewModel(repository)

        viewModel.uiState.test {
            awaitItem()
            viewModel.onFestivalFilter("double11")
            assertEquals("double11", awaitItem().activeFestivalFilter)
            cancelAndIgnoreRemainingEvents()
        }
    }

    // ---- onSortChange ----

    @Test
    fun `onSortChange 应更新sortOption`() = testScope.runTest {
        every { repository.getAllProducts() } returns flowOf(emptyList())
        viewModel = WishlistViewModel(repository)

        viewModel.uiState.test {
            awaitItem() // 默认 NEWEST
            viewModel.onSortChange(SortOption.PRICE_LOW)
            assertEquals(SortOption.PRICE_LOW, awaitItem().sortOption)
            cancelAndIgnoreRemainingEvents()
        }
    }

    // ---- 默认值 ----

    @Test
    fun `uiState 初始默认值应正确`() = testScope.runTest {
        every { repository.getAllProducts() } returns flowOf(emptyList())
        viewModel = WishlistViewModel(repository)

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals("", state.searchQuery)
            assertNull(state.activeStatusFilter)
            assertNull(state.activeCategoryFilter)
            assertNull(state.activeFestivalFilter)
            assertEquals(SortOption.NEWEST, state.sortOption)
            assertTrue(state.allProducts.isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }
}
