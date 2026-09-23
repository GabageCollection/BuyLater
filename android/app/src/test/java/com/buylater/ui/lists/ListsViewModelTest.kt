package com.buylater.ui.lists

import com.buylater.domain.model.ListSortRule
import com.buylater.domain.model.Product
import com.buylater.domain.model.ShoppingList
import com.buylater.domain.repository.ProductRepository
import com.buylater.domain.repository.ShoppingListRepository
import com.buylater.domain.usecase.CreateListUseCase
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
class ListsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var shoppingListRepository: ShoppingListRepository
    private lateinit var productRepository: ProductRepository
    private lateinit var createListUseCase: CreateListUseCase

    private val listsFlow = MutableStateFlow<List<ShoppingList>>(emptyList())
    private val productsFlow = MutableStateFlow<List<Product>>(emptyList())

    @Before
    fun setup() {
        shoppingListRepository = mockk(relaxed = true)
        productRepository = mockk()
        createListUseCase = mockk(relaxed = true)

        every { shoppingListRepository.getAllLists() } returns listsFlow
        every { productRepository.getAllProducts() } returns productsFlow
    }

    @Test
    fun `初始状态加载清单和商品数量`() = runTest {
        listsFlow.value = listOf(shoppingList(id = "l1"), shoppingList(id = "l2", name = "第二个清单"))
        productsFlow.value = listOf(
            product(id = "p1", listIds = listOf("l1")),
            product(id = "p2", listIds = listOf("l1", "l2")),
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.lists.size)
        assertEquals(2, viewModel.uiState.value.listProductCounts["l1"])
        assertEquals(1, viewModel.uiState.value.listProductCounts["l2"])
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `创建清单调用 UseCase 并关闭弹窗`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.showAddSheet()
        assertTrue(viewModel.uiState.value.showAddSheet)

        viewModel.createList("新清单", "0xFF34C759", null, "created_desc", null)
        advanceUntilIdle()

        coVerify { createListUseCase.invoke("新清单", "0xFF34C759", null, ListSortRule.CREATED_DESC, null) }
        assertFalse(viewModel.uiState.value.showAddSheet)
    }

    @Test
    fun `编辑清单调用 Repository 更新`() = runTest {
        val list = shoppingList(id = "l1")
        listsFlow.value = listOf(list)
        val viewModel = createViewModel()
        advanceUntilIdle()

        val updated = list.copy(name = "改名了")
        viewModel.updateList(updated)
        advanceUntilIdle()

        coVerify { shoppingListRepository.updateList(updated) }
        assertFalse(viewModel.uiState.value.showAddSheet)
    }

    @Test
    fun `删除清单调用 Repository 删除`() = runTest {
        val list = shoppingList(id = "l1")
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.deleteList(list)
        advanceUntilIdle()

        coVerify { shoppingListRepository.deleteList(list) }
    }

    @Test
    fun `数据更新不关闭编辑弹窗`() = runTest {
        val list = shoppingList(id = "l1")
        listsFlow.value = listOf(list)
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.showEditSheet(list)
        listsFlow.value = listOf(list.copy(name = "新名字"))
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.showAddSheet)
        assertEquals(list, viewModel.uiState.value.editingList)
    }

    private fun createViewModel(): ListsViewModel {
        return ListsViewModel(
            shoppingListRepository = shoppingListRepository,
            productRepository = productRepository,
            createListUseCase = createListUseCase,
        )
    }
}
