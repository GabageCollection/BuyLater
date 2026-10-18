package com.buylater.ui.lists

import com.buylater.core.notification.ExactReminderPlanner
import com.buylater.domain.model.DEFAULT_LIST_ID
import com.buylater.domain.model.ProductAction
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.ShoppingFestival
import com.buylater.domain.repository.FestivalRepository
import com.buylater.domain.usecase.ExecuteProductActionUseCase
import com.buylater.domain.usecase.SaveProductUseCase
import java.time.Instant
import com.buylater.domain.model.ListSortRule
import com.buylater.domain.model.Product
import com.buylater.domain.model.ShoppingList
import com.buylater.domain.model.isActive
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
    private lateinit var festivalRepository: FestivalRepository
    private lateinit var saveProductUseCase: SaveProductUseCase
    private lateinit var exactReminderPlanner: ExactReminderPlanner
    private val executeProductActionUseCase = ExecuteProductActionUseCase()

    private val listsFlow = MutableStateFlow<List<ShoppingList>>(emptyList())
    private val productsFlow = MutableStateFlow<List<Product>>(emptyList())
    private val festivalsFlow = MutableStateFlow<List<ShoppingFestival>>(emptyList())

    @Before
    fun setup() {
        shoppingListRepository = mockk(relaxed = true)
        productRepository = mockk()
        festivalRepository = mockk()
        createListUseCase = mockk(relaxed = true)
        saveProductUseCase = mockk(relaxed = true)
        exactReminderPlanner = mockk(relaxed = true)
        listsFlow.value = emptyList()
        productsFlow.value = emptyList()
        festivalsFlow.value = emptyList()

        every { shoppingListRepository.getAllLists() } returns listsFlow
        every { productRepository.getAllProducts() } returns productsFlow
        every { festivalRepository.loadPresetFestivalsFlow() } returns festivalsFlow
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
    fun `创建清单调用 UseCase`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.createList("新清单", "0xFF34C759", null, "created_desc", null)
        advanceUntilIdle()

        coVerify { createListUseCase.invoke("新清单", "0xFF34C759", null, ListSortRule.CREATED_DESC, null) }
    }

    @Test
    fun `创建清单成功后置为已保存`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.createList("新清单", "0xFF34C759", 500.0, "created_desc", null)
        advanceUntilIdle()

        assertTrue(viewModel.listSaveState.value.saved)
        assertFalse(viewModel.listSaveState.value.isSaving)
        assertNull(viewModel.listSaveState.value.error)
    }

    @Test
    fun `创建清单失败时给出错误而不是抛出`() = runTest {
        coEvery {
            createListUseCase.invoke(any(), any(), any(), any(), any())
        } throws IllegalStateException("db error")

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.createList("新清单", "0xFF34C759", null, "created_desc", null)
        advanceUntilIdle()

        assertFalse(viewModel.listSaveState.value.saved)
        assertFalse(viewModel.listSaveState.value.isSaving)
        assertEquals(ListSaveState.SAVE_ERROR, viewModel.listSaveState.value.error)
    }

    @Test
    fun `重置保存状态回到初始值`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.createList("新清单", "0xFF34C759", null, "created_desc", null)
        advanceUntilIdle()

        viewModel.resetListSaveState()

        assertEquals(ListSaveState(), viewModel.listSaveState.value)
    }

    @Test
    fun `默认清单为空时不进主页列表`() = runTest {
        listsFlow.value = listOf(
            shoppingList(id = DEFAULT_LIST_ID, name = "默认清单"),
            shoppingList(id = "l2", name = "第二个清单"),
        )
        productsFlow.value = listOf(product(id = "p1", listIds = listOf("l2")))

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(listOf("l2"), viewModel.uiState.value.lists.map { it.id })
    }

    @Test
    fun `默认清单有商品时正常展示`() = runTest {
        listsFlow.value = listOf(shoppingList(id = DEFAULT_LIST_ID, name = "默认清单"))
        productsFlow.value = listOf(product(id = "p1", listIds = listOf(DEFAULT_LIST_ID)))

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(listOf(DEFAULT_LIST_ID), viewModel.uiState.value.lists.map { it.id })
        assertEquals(1, viewModel.uiState.value.listProductCounts[DEFAULT_LIST_ID])
    }

    @Test
    fun `首页按状态分区并限定最近记录和决策数量`() = runTest {
        val now = Instant.parse("2026-09-29T12:00:00Z")
        val products = (1..5).map { index ->
            product(id = "d$index", status = ProductStatus.REVIEW_DUE,
                createdAt = now.minusSeconds(index * 86400L))
        } + listOf(
            product(id = "ready", status = ProductStatus.READY_TO_BUY, currentPrice = 100.0, targetPrice = 100.0, createdAt = now.minusSeconds(600000)),
            product(id = "waiting", status = ProductStatus.WAITING_PRICE, createdAt = now),
            product(id = "bought", status = ProductStatus.BOUGHT, createdAt = now.plusSeconds(100)),
        )
        val state = buildListsUiState(emptyList(), products, emptyList(), now)
        assertEquals(7, state.activeProductCount)
        assertEquals(6, state.decisionCount)
        assertEquals(listOf("ready", "d5", "d4"), state.decisionProducts.map { it.id })
        assertEquals(listOf("waiting"), state.waitingProducts.map { it.id })
        assertEquals(listOf("d1", "d2", "d3"), state.recentProducts.map { it.id })
    }

    @Test
    fun `购物节变更刷新倒计时和关联计划金额`() = runTest {
        val today = java.time.LocalDate.now()
        festivalsFlow.value = listOf(ShoppingFestival("old", "过期", today.minusDays(1).toString(), 0L))
        productsFlow.value = listOf(product(id = "p1", status = ProductStatus.WAITING_FESTIVAL,
            festivalId = "new", targetPrice = 120.0))
        val viewModel = createViewModel()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.upcomingFestival)

        festivalsFlow.value = listOf(ShoppingFestival("new", "活动", today.plusDays(2).toString(), 0L))
        advanceUntilIdle()
        assertEquals(2L, viewModel.uiState.value.upcomingFestival?.daysUntil)
        assertEquals(1, viewModel.uiState.value.upcomingFestival?.waitingCount)
        assertEquals(120.0, viewModel.uiState.value.upcomingFestival?.plannedAmount ?: 0.0, 0.01)
    }

    @Test
    fun `决策操作保存商品并重排提醒`() = runTest {
        val item = product(id = "p1", status = ProductStatus.REVIEW_DUE)
        productsFlow.value = listOf(item)
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.decide(item, ProductAction.CoolAgain)
        advanceUntilIdle()
        coVerify { saveProductUseCase.update(match { it.id == item.id && it.status == ProductStatus.COOLING }) }
        verify { exactReminderPlanner.planFor(match { it.id == item.id && it.status == ProductStatus.COOLING }) }
    }

    @Test
    fun `确认购买写入终态并取消原提醒`() = runTest {
        val item = product(id = "p1", status = ProductStatus.READY_TO_BUY, targetPrice = 150.0, currentPrice = 150.0)
        productsFlow.value = listOf(item)
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.decide(item, ProductAction.MarkAsBought)
        advanceUntilIdle()
        coVerify { saveProductUseCase.update(match {
            it.id == item.id && it.status == ProductStatus.BOUGHT && it.purchasedPrice == 150.0
        }) }
        verify { exactReminderPlanner.planFor(match { it.id == item.id && it.status == ProductStatus.BOUGHT }) }
    }

    @Test
    fun `list counts only count active products preserving duplicate memberships and empty lists`() {
        val lists = listOf(
            shoppingList(id = "l2"),
            shoppingList(id = "l1"),
            shoppingList(id = "empty"),
            shoppingList(id = "l1"),
        )
        val products = listOf(
            product(id = "p1", listIds = listOf("l1", "l1", "missing")),
            product(id = "p2", status = ProductStatus.BOUGHT, listIds = listOf("l1", "l2")),
            product(id = "p3", status = ProductStatus.ABANDONED, listIds = listOf("l2")),
        )
        val state = buildListsUiState(lists, products, emptyList())

        val active = products.filter { it.isActive() }
        assertEquals(lists.associate { list -> list.id to active.count { list.id in it.listIds } }, state.listProductCounts)
        assertEquals(listOf("l2", "l1", "empty"), state.listProductCounts.keys.toList())
        assertEquals(1, state.listProductCounts["l1"])
        assertEquals(0, state.listProductCounts["l2"])
        assertEquals(0, state.listProductCounts["empty"])
        assertEquals(1, state.activeProductCount)
    }

    private fun createViewModel(): ListsViewModel {
        return ListsViewModel(
            shoppingListRepository = shoppingListRepository,
            productRepository = productRepository,
            festivalRepository = festivalRepository,
            createListUseCase = createListUseCase,
            executeProductActionUseCase = executeProductActionUseCase,
            saveProductUseCase = saveProductUseCase,
            exactReminderPlanner = exactReminderPlanner,
        )
    }
}
