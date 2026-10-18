package com.buylater.ui.search

import com.buylater.data.local.SearchHistoryStore
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.ShoppingList
import com.buylater.domain.repository.ProductRepository
import com.buylater.domain.repository.ShoppingListRepository
import com.buylater.testing.MainDispatcherRule
import com.buylater.testing.product
import com.buylater.testing.shoppingList
import io.mockk.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var productRepository: ProductRepository
    private lateinit var shoppingListRepository: ShoppingListRepository
    private lateinit var searchHistoryStore: SearchHistoryStore

    private val productsFlow = MutableStateFlow<List<Product>>(emptyList())
    private val listsFlow = MutableStateFlow<List<ShoppingList>>(emptyList())

    @Before
    fun setup() {
        productRepository = mockk()
        shoppingListRepository = mockk()
        searchHistoryStore = mockk()

        every { productRepository.getAllProducts() } returns productsFlow
        every { shoppingListRepository.getAllLists() } returns listsFlow
        every { searchHistoryStore.load() } returns emptyList()
        every { searchHistoryStore.save(any()) } returns Unit
    }

    @Test
    fun `空查询返回空结果`() = runTest {
        productsFlow.value = listOf(product(id = "p1", title = "Switch"))
        listsFlow.value = listOf(shoppingList(id = "l1", name = "游戏清单"))

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.matchedProducts.isEmpty())
        assertTrue(viewModel.uiState.value.matchedLists.isEmpty())
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `初始化时加载搜索历史`() = runTest {
        every { searchHistoryStore.load() } returns listOf("键盘", "Switch")

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(listOf("键盘", "Switch"), viewModel.uiState.value.history)
    }

    @Test
    fun `输入查询后历史仍然保留`() = runTest {
        every { searchHistoryStore.load() } returns listOf("键盘")

        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onQueryChange("Switch")
        advanceUntilIdle()

        assertEquals(listOf("键盘"), viewModel.uiState.value.history)
    }

    @Test
    fun `保存当前搜索词写入历史并持久化`() = runTest {
        every { searchHistoryStore.load() } returns listOf("键盘")

        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onQueryChange("Switch")
        advanceUntilIdle()
        viewModel.saveCurrentQuery()
        advanceUntilIdle()

        assertEquals(listOf("Switch", "键盘"), viewModel.uiState.value.history)
        verify { searchHistoryStore.save(listOf("Switch", "键盘")) }
    }

    @Test
    fun `空白搜索词不保存历史`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onQueryChange("   ")
        advanceUntilIdle()
        viewModel.saveCurrentQuery()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.history.isEmpty())
        verify(exactly = 0) { searchHistoryStore.save(any()) }
    }

    @Test
    fun `清空历史更新状态并持久化空列表`() = runTest {
        every { searchHistoryStore.load() } returns listOf("键盘", "Switch")

        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.clearHistory()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.history.isEmpty())
        verify { searchHistoryStore.save(emptyList()) }
    }

    @Test
    fun `按标题匹配商品`() = runTest {
        productsFlow.value = listOf(
            product(id = "p1", title = "Switch 游戏"),
            product(id = "p2", title = "机械键盘"),
        )

        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onQueryChange("Switch")
        advanceUntilIdle()

        assertEquals(listOf("p1"), viewModel.uiState.value.matchedProducts.map { it.id })
    }

    @Test
    fun `按备注和理由匹配商品`() = runTest {
        productsFlow.value = listOf(
            product(id = "p1", title = "A", note = "等双11再买"),
            product(id = "p2", title = "B", reason = "朋友推荐的键盘"),
            product(id = "p3", title = "C"),
        )

        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onQueryChange("双11")
        advanceUntilIdle()
        assertEquals(listOf("p1"), viewModel.uiState.value.matchedProducts.map { it.id })

        viewModel.onQueryChange("朋友")
        advanceUntilIdle()
        assertEquals(listOf("p2"), viewModel.uiState.value.matchedProducts.map { it.id })
    }

    @Test
    fun `搜索覆盖已购和已放弃状态`() = runTest {
        productsFlow.value = listOf(
            product(id = "p1", title = "键盘 A", status = ProductStatus.BOUGHT),
            product(id = "p2", title = "键盘 B", status = ProductStatus.ABANDONED),
        )

        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onQueryChange("键盘")
        advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.matchedProducts.size)
    }

    @Test
    fun `按名称和描述匹配清单并统计商品数`() = runTest {
        listsFlow.value = listOf(
            shoppingList(id = "l1", name = "游戏愿望单"),
            shoppingList(id = "l2", name = "数码", description = "游戏机与外设"),
            shoppingList(id = "l3", name = "日用"),
        )
        productsFlow.value = listOf(
            product(id = "p1", listIds = listOf("l1")),
            product(id = "p2", listIds = listOf("l1", "l2")),
        )

        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onQueryChange("游戏")
        advanceUntilIdle()

        assertEquals(listOf("l1", "l2"), viewModel.uiState.value.matchedLists.map { it.id })
        assertEquals(2, viewModel.uiState.value.listProductCounts["l1"])
    }

    @Test
    fun `无匹配时结果为空`() = runTest {
        productsFlow.value = listOf(product(id = "p1", title = "Switch"))
        listsFlow.value = listOf(shoppingList(id = "l1", name = "游戏清单"))

        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onQueryChange("不存在的东西")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.matchedProducts.isEmpty())
        assertTrue(viewModel.uiState.value.matchedLists.isEmpty())
    }

    private fun createViewModel(): SearchViewModel {
        return SearchViewModel(
            productRepository = productRepository,
            shoppingListRepository = shoppingListRepository,
            searchHistoryStore = searchHistoryStore,
            festivalRepository = mockk { every { loadPresetFestivalsFlow() } returns kotlinx.coroutines.flow.flowOf(emptyList()) },
        )
    }
}

