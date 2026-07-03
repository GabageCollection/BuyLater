package com.buylater.ui.wishlist

import androidx.lifecycle.SavedStateHandle
import com.buylater.domain.model.*
import com.buylater.domain.usecase.DeleteListUseCase
import com.buylater.domain.usecase.GetListByIdUseCase
import com.buylater.domain.usecase.GetProductsByListUseCase
import com.buylater.domain.usecase.UpdateListUseCase
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ListDetailViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var getListByIdUseCase: GetListByIdUseCase
    private lateinit var getProductsByListUseCase: GetProductsByListUseCase
    private lateinit var updateListUseCase: UpdateListUseCase
    private lateinit var deleteListUseCase: DeleteListUseCase

    private val listFlow = MutableStateFlow<ShoppingList?>(null)
    private val productsFlow = MutableStateFlow<List<Product>>(emptyList())

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        getListByIdUseCase = mockk()
        getProductsByListUseCase = mockk()
        updateListUseCase = mockk(relaxed = true)
        deleteListUseCase = mockk(relaxed = true)

        every { getListByIdUseCase.invoke("l1") } returns listFlow
        every { getProductsByListUseCase.invoke("l1") } returns productsFlow
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `加载清单详情和商品`() = runTest {
        val list = ShoppingList(
            id = "l1", name = "测试清单", iconName = "list", colorHex = "0xFF0A84FF",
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
            id = "l1", name = "测试清单", iconName = "list", colorHex = "0xFF0A84FF",
            budgetCap = null, sortRule = ListSortRule.PRICE_ASC, description = null,
        )
        val productA = createProduct("p1", "A", 300.0)
        val productB = createProduct("p2", "B", 100.0)
        listFlow.value = list
        productsFlow.value = listOf(productA, productB)

        val viewModel = createViewModel()
        advanceUntilIdle()

        val sorted = viewModel.sortedProducts()
        assertEquals("p2", sorted[0].id)
        assertEquals("p1", sorted[1].id)
    }

    @Test
    fun `更新清单调用 UseCase`() = runTest {
        val list = ShoppingList(
            id = "l1", name = "原名称", iconName = "list", colorHex = "0xFF0A84FF",
            budgetCap = null, sortRule = ListSortRule.CREATED_DESC, description = null,
        )
        listFlow.value = list
        productsFlow.value = emptyList()

        val viewModel = createViewModel()
        advanceUntilIdle()
        val updated = list.copy(name = "新名称")
        viewModel.updateList(updated)
        advanceUntilIdle()

        coVerify { updateListUseCase.invoke(updated) }
    }

    private fun createViewModel(): ListDetailViewModel {
        return ListDetailViewModel(
            savedStateHandle = SavedStateHandle(mapOf("listId" to "l1")),
            getListByIdUseCase = getListByIdUseCase,
            getProductsByListUseCase = getProductsByListUseCase,
            updateListUseCase = updateListUseCase,
            deleteListUseCase = deleteListUseCase,
        )
    }

    private fun createProduct(id: String, title: String, price: Double): Product = Product(
        id = id, title = title, reason = null, categoryId = "digital", status = ProductStatus.WANT,
        priority = Priority.OPTIONAL, purchaseStrategy = emptyList(), tags = emptyList(),
        currentPrice = price, targetPrice = null, platform = null, url = null,
        festivalId = null, reminderDate = null, coolingStartAt = null, coolingEndAt = null,
        seriesName = null, budgetGroupId = null, listIds = listOf("l1"),
        note = null, createdAt = Instant.now(), updatedAt = Instant.now(),
        purchasedAt = null, purchasedPrice = null, abandonedReason = null,
    )
}
