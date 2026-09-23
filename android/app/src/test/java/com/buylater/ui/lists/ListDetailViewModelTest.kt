package com.buylater.ui.lists

import androidx.lifecycle.SavedStateHandle
import com.buylater.domain.model.*
import com.buylater.domain.repository.FestivalRepository
import com.buylater.domain.repository.ShoppingListRepository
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
    private lateinit var festivalRepository: FestivalRepository

    private val listFlow = MutableStateFlow<ShoppingList?>(null)
    private val productsFlow = MutableStateFlow<List<Product>>(emptyList())

    @Before
    fun setup() {
        shoppingListRepository = mockk(relaxed = true)
        festivalRepository = mockk()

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

    private fun createViewModel(): ListDetailViewModel {
        return ListDetailViewModel(
            savedStateHandle = SavedStateHandle(mapOf("listId" to "l1")),
            shoppingListRepository = shoppingListRepository,
            festivalRepository = festivalRepository,
        )
    }

    private fun createProduct(id: String, title: String, price: Double?): Product = product(
        id = id,
        title = title,
        categoryId = "digital",
        currentPrice = price,
        listIds = listOf("l1"),
        createdAt = Instant.now(),
        updatedAt = Instant.now(),
    )
}
