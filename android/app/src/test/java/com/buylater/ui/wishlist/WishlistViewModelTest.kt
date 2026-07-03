package com.buylater.ui.wishlist

import app.cash.turbine.test
import com.buylater.data.local.FilterPreferences
import com.buylater.data.repository.ProductRepository
import com.buylater.domain.model.*
import com.buylater.domain.usecase.CreateListUseCase
import com.buylater.domain.usecase.DeleteListUseCase
import com.buylater.domain.usecase.GetListsUseCase
import com.buylater.domain.usecase.UpdateListUseCase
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
class WishlistViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var getListsUseCase: GetListsUseCase
    private lateinit var productRepository: ProductRepository
    private lateinit var filterPreferences: FilterPreferences
    private lateinit var createListUseCase: CreateListUseCase
    private lateinit var updateListUseCase: UpdateListUseCase
    private lateinit var deleteListUseCase: DeleteListUseCase

    private val listsFlow = MutableStateFlow<List<ShoppingList>>(emptyList())
    private val productsFlow = MutableStateFlow<List<Product>>(emptyList())

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        getListsUseCase = mockk()
        productRepository = mockk()
        filterPreferences = mockk(relaxed = true)
        createListUseCase = mockk(relaxed = true)
        updateListUseCase = mockk(relaxed = true)
        deleteListUseCase = mockk(relaxed = true)

        every { getListsUseCase.invoke() } returns listsFlow
        every { productRepository.getAllProducts() } returns productsFlow
        every { filterPreferences.getSelectedTab() } returns "LISTS"
        every { filterPreferences.getQuickTag() } returns "ALL"
        every { filterPreferences.getSelectedListIds() } returns emptySet()
        every { filterPreferences.getActiveStatus() } returns null
        every { filterPreferences.getActivePriority() } returns null
        every { filterPreferences.getActivePriceRange() } returns "ALL"
        every { filterPreferences.getActiveFestival() } returns null
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `初始状态加载清单和商品`() = runTest {
        val list = ShoppingList(
            id = "l1", name = "测试清单", iconName = "list", colorHex = "0xFF0A84FF",
            budgetCap = null, sortRule = ListSortRule.CREATED_DESC, description = null,
        )
        val product = Product(
            id = "p1", title = "测试商品", reason = null, categoryId = "digital", status = ProductStatus.WANT,
            priority = Priority.OPTIONAL, purchaseStrategy = emptyList(), tags = emptyList(),
            currentPrice = 200.0, targetPrice = null, platform = null, url = null,
            festivalId = null, reminderDate = null, coolingStartAt = null, coolingEndAt = null,
            seriesName = null, budgetGroupId = null, listIds = listOf("l1"),
            note = null, createdAt = Instant.now(), updatedAt = Instant.now(),
            purchasedAt = null, purchasedPrice = null, abandonedReason = null,
        )
        listsFlow.value = listOf(list)
        productsFlow.value = listOf(product)

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.lists.size)
        assertEquals(1, viewModel.uiState.value.allProducts.size)
        assertEquals(1, viewModel.uiState.value.listProductCounts["l1"])
    }

    @Test
    fun `搜索过滤商品`() = runTest {
        val productA = createProduct("p1", "Switch 游戏", 300.0)
        val productB = createProduct("p2", "机械键盘", 500.0)
        productsFlow.value = listOf(productA, productB)
        listsFlow.value = emptyList()

        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onSearch("Switch")

        assertEquals(1, viewModel.uiState.value.filteredProducts.size)
        assertEquals("p1", viewModel.uiState.value.filteredProducts.first().id)
    }

    @Test
    fun `快速标签未分类过滤`() = runTest {
        val inDefault = createProduct("p1", "默认清单商品", 100.0, listIds = listOf("default"))
        val inCustom = createProduct("p2", "自定义清单商品", 200.0, listIds = listOf("custom"))
        productsFlow.value = listOf(inDefault, inCustom)
        listsFlow.value = emptyList()

        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onQuickTagSelected(QuickTag.UNLISTED)

        assertEquals(1, viewModel.uiState.value.filteredProducts.size)
        assertEquals("p1", viewModel.uiState.value.filteredProducts.first().id)
    }

    @Test
    fun `多清单筛选`() = runTest {
        val productA = createProduct("p1", "A", 100.0, listIds = listOf("l1"))
        val productB = createProduct("p2", "B", 200.0, listIds = listOf("l2"))
        productsFlow.value = listOf(productA, productB)
        listsFlow.value = emptyList()

        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.toggleListFilter("l2")

        assertEquals(1, viewModel.uiState.value.filteredProducts.size)
        assertEquals("p2", viewModel.uiState.value.filteredProducts.first().id)
    }

    @Test
    fun `创建清单调用 UseCase`() = runTest {
        listsFlow.value = emptyList()
        productsFlow.value = emptyList()

        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.createList("新清单", "0xFF34C759", null, "created_desc", null)
        advanceUntilIdle()

        coVerify { createListUseCase.invoke("新清单", "0xFF34C759", null, ListSortRule.CREATED_DESC, null) }
    }

    @Test
    fun `筛选状态改变时持久化`() = runTest {
        listsFlow.value = emptyList()
        productsFlow.value = emptyList()

        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onTabSelected(WishlistTab.ALL_PRODUCTS)

        verify { filterPreferences.saveSelectedTab("ALL_PRODUCTS") }
    }

    private fun createViewModel(): WishlistViewModel {
        return WishlistViewModel(
            getListsUseCase = getListsUseCase,
            productRepository = productRepository,
            filterPreferences = filterPreferences,
            createListUseCase = createListUseCase,
            updateListUseCase = updateListUseCase,
            deleteListUseCase = deleteListUseCase,
        )
    }

    private fun createProduct(
        id: String,
        title: String,
        price: Double,
        listIds: List<String> = emptyList(),
    ): Product = Product(
        id = id, title = title, reason = null, categoryId = "digital", status = ProductStatus.WANT,
        priority = Priority.OPTIONAL, purchaseStrategy = emptyList(), tags = emptyList(),
        currentPrice = price, targetPrice = null, platform = null, url = null,
        festivalId = null, reminderDate = null, coolingStartAt = null, coolingEndAt = null,
        seriesName = null, budgetGroupId = null, listIds = listIds,
        note = null, createdAt = Instant.now(), updatedAt = Instant.now(),
        purchasedAt = null, purchasedPrice = null, abandonedReason = null,
    )
}
