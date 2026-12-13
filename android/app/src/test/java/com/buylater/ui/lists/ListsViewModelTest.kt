package com.buylater.ui.lists

import app.cash.turbine.test
import com.buylater.core.notification.ExactReminderPlanner
import com.buylater.domain.model.DEFAULT_LIST_ID
import com.buylater.domain.model.ListSortRule
import com.buylater.domain.model.Priority
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductAction
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.PurchaseIntent
import com.buylater.domain.model.ShoppingFestival
import com.buylater.domain.model.ShoppingList
import com.buylater.domain.model.isActive
import com.buylater.domain.repository.FestivalRepository
import com.buylater.domain.repository.ProductRepository
import com.buylater.domain.repository.ShoppingListRepository
import com.buylater.domain.usecase.ExecuteProductActionUseCase
import com.buylater.testing.MainDispatcherRule
import com.buylater.testing.product
import com.buylater.testing.shoppingList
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
class ListsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var shoppingListRepository: ShoppingListRepository
    private lateinit var productRepository: ProductRepository
    private lateinit var festivalRepository: FestivalRepository
    private lateinit var exactReminderPlanner: ExactReminderPlanner
    private val executeProductActionUseCase = ExecuteProductActionUseCase()

    private val listsFlow = MutableStateFlow<List<ShoppingList>>(emptyList())
    private val productsFlow = MutableStateFlow<List<Product>>(emptyList())
    private val festivalsFlow = MutableStateFlow<List<ShoppingFestival>>(emptyList())

    @Before
    fun setup() {
        shoppingListRepository = mockk(relaxed = true)
        productRepository = mockk(relaxed = true)
        festivalRepository = mockk()
        exactReminderPlanner = mockk(relaxed = true)
        listsFlow.value = emptyList()
        productsFlow.value = emptyList()
        festivalsFlow.value = emptyList()

        every { shoppingListRepository.getAllLists() } returns listsFlow
        every { productRepository.getAllProducts() } returns productsFlow
        every { festivalRepository.loadPresetFestivalsFlow() } returns festivalsFlow
    }

    @Test
    fun `初始状态按需要买与再想想双轨拆分汇总`() = runTest {
        listsFlow.value = listOf(shoppingList(id = "l1", name = "日用"), shoppingList(id = "l2", name = "数码"))
        productsFlow.value = listOf(
            product(id = "n1", title = "牙刷头", intent = PurchaseIntent.NEED, currentPrice = 50.0, listIds = listOf("l1")),
            product(id = "n2", title = "抽纸", intent = PurchaseIntent.NEED, listIds = listOf("l1")),
            product(id = "w1", title = "耳机", intent = PurchaseIntent.WANT, status = ProductStatus.REVIEW_DUE, targetPrice = 800.0, listIds = listOf("l2")),
            product(id = "w2", title = "键盘", intent = PurchaseIntent.WANT, status = ProductStatus.WAITING_PRICE, targetPrice = 400.0, listIds = listOf("l2")),
            product(id = "done", title = "已买", intent = PurchaseIntent.NEED, status = ProductStatus.BOUGHT),
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(PurchaseIntent.NEED, state.selectedIntent)
        assertEquals(2, state.needSummary.count)
        assertEquals(50.0, state.needSummary.plannedAmount, 0.01)
        assertEquals(1, state.needSummary.unknownPriceCount)
        assertEquals(2, state.wantSummary.count)
        assertEquals(1, state.wantSummary.dueCount)
        assertEquals(1200.0, state.wantSummary.plannedAmount, 0.01)
        assertEquals(listOf("n1", "n2"), state.needProducts.map { it.id })
        assertEquals(listOf("w1"), state.wantDecisionProducts.map { it.id })
        assertEquals(listOf("w2"), state.wantWaitingProducts.map { it.id })
        assertEquals(1, state.historyCount)
    }

    @Test
    fun `切换双轨与清单筛选与原地搜索互不污染汇总`() = runTest {
        listsFlow.value = listOf(shoppingList(id = "l1", name = "日用"), shoppingList(id = "l2", name = "数码"))
        productsFlow.value = listOf(
            product(id = "n1", title = "牙刷头", intent = PurchaseIntent.NEED, listIds = listOf("l1")),
            product(id = "n2", title = "充电线", intent = PurchaseIntent.NEED, listIds = listOf("l2")),
            product(id = "w1", title = "机械键盘", intent = PurchaseIntent.WANT, listIds = listOf("l2")),
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.selectListFilter("l1")
        advanceUntilIdle()
        assertEquals(listOf("n1"), viewModel.uiState.value.needProducts.map { it.id })
        // 顶部总账保持全局活跃统计
        assertEquals(2, viewModel.uiState.value.needSummary.count)

        viewModel.selectListFilter("l1") // 再次点击取消筛选
        viewModel.toggleSearch()
        viewModel.onSearchQueryChange("充电")
        advanceUntilIdle()
        assertEquals(listOf("n2"), viewModel.uiState.value.needProducts.map { it.id })

        viewModel.selectIntent(PurchaseIntent.WANT)
        viewModel.onSearchQueryChange("键盘")
        advanceUntilIdle()
        assertEquals(PurchaseIntent.WANT, viewModel.uiState.value.selectedIntent)
        assertEquals(listOf("w1"), viewModel.uiState.value.wantWaitingProducts.map { it.id })
    }

    @Test
    fun `默认清单为空时不进入场景胶囊列表`() = runTest {
        listsFlow.value = listOf(
            shoppingList(id = DEFAULT_LIST_ID, name = "默认清单"),
            shoppingList(id = "l2", name = "数码"),
        )
        productsFlow.value = listOf(product(id = "p1", listIds = listOf("l2")))

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(listOf("l2"), viewModel.uiState.value.lists.map { it.id })
    }

    @Test
    fun `需要买一键勾选买下并支持撤销还原`() = runTest {
        val item = product(id = "n1", title = "牙刷头", intent = PurchaseIntent.NEED, currentPrice = 39.0)
        productsFlow.value = listOf(item)
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.quickBoughtEvents.test {
            viewModel.quickMarkBought(item)
            advanceUntilIdle()

            val event = awaitItem()
            assertEquals("已买下「牙刷头」", event.message)
            coVerify {
                productRepository.saveProductWithLists(match {
                    it.id == "n1" && it.status == ProductStatus.BOUGHT && it.purchasedPrice == 39.0
                })
            }

            viewModel.undoQuickBought(event.originalProduct)
            advanceUntilIdle()
            coVerify {
                productRepository.saveProductWithLists(match {
                    it.id == "n1" && it.status == ProductStatus.CAPTURED && it.purchasedAt == null
                })
            }
        }
    }

    @Test
    fun `购物节变更刷新倒计时与关联计划金额并支持点击筛选`() = runTest {
        val today = java.time.LocalDate.now()
        festivalsFlow.value = listOf(ShoppingFestival("old", "过期", today.minusDays(1).toString(), 0L))
        productsFlow.value = listOf(
            product(id = "p1", intent = PurchaseIntent.WANT, status = ProductStatus.WAITING_FESTIVAL, festivalId = "new", targetPrice = 120.0),
            product(id = "p2", intent = PurchaseIntent.WANT, status = ProductStatus.CAPTURED),
        )
        val viewModel = createViewModel()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.upcomingFestival)

        festivalsFlow.value = listOf(ShoppingFestival("new", "活动", today.plusDays(2).toString(), 0L))
        advanceUntilIdle()
        assertEquals(2L, viewModel.uiState.value.upcomingFestival?.daysUntil)
        assertEquals(1, viewModel.uiState.value.upcomingFestival?.waitingCount)
        assertEquals(120.0, viewModel.uiState.value.upcomingFestival?.plannedAmount ?: 0.0, 0.01)

        viewModel.toggleFestivalFilter("new")
        advanceUntilIdle()
        assertEquals(PurchaseIntent.WANT, viewModel.uiState.value.selectedIntent)
        assertEquals(listOf("p1"), viewModel.uiState.value.wantWaitingProducts.map { it.id })
    }

    @Test
    fun `再想想决策操作保存商品并重排提醒`() = runTest {
        val item = product(id = "p1", intent = PurchaseIntent.WANT, status = ProductStatus.REVIEW_DUE)
        productsFlow.value = listOf(item)
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.decide(item, ProductAction.CoolAgain)
        advanceUntilIdle()
        coVerify { productRepository.saveProductWithLists(match { it.id == item.id && it.status == ProductStatus.COOLING }) }
        verify { exactReminderPlanner.planFor(match { it.id == item.id && it.status == ProductStatus.COOLING }) }
    }

    @Test
    fun `确认放弃保存可选放弃原因并更新提醒同时发射省钱反馈`() = runTest {
        val item = product(id = "p1", title = "机械键盘", intent = PurchaseIntent.WANT, status = ProductStatus.REVIEW_DUE, targetPrice = 599.0)
        productsFlow.value = listOf(item)
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.decisionFeedbackEvents.test {
            viewModel.decide(item, ProductAction.Abandon, abandonReason = "不急需了")
            advanceUntilIdle()
            val message = awaitItem()
            assertTrue(message.contains("理性省下 ¥599"))
            cancelAndIgnoreRemainingEvents()
        }
        coVerify {
            productRepository.saveProductWithLists(match {
                it.id == item.id && it.status == ProductStatus.ABANDONED && it.abandonedReason == "不急需了"
            })
        }
        verify { exactReminderPlanner.planFor(match { it.id == item.id && it.status == ProductStatus.ABANDONED }) }
    }

    @Test
    fun `选中清单时遵循清单默认排序规则且全部视图下刚需按优先级排序`() = runTest {
        val listPriceAsc = shoppingList(id = "l1", name = "日用", sortRule = ListSortRule.PRICE_ASC)
        listsFlow.value = listOf(listPriceAsc)
        val t1 = Instant.parse("2026-12-01T10:00:00Z")
        val t2 = Instant.parse("2026-12-02T10:00:00Z")
        productsFlow.value = listOf(
            product(id = "low_new", intent = PurchaseIntent.NEED, priority = Priority.CASUAL, currentPrice = 20.0, listIds = listOf("l1"), createdAt = t2),
            product(id = "high_old", intent = PurchaseIntent.NEED, priority = Priority.MUST_BUY, currentPrice = 200.0, listIds = listOf("l1"), createdAt = t1),
        )
        val viewModel = createViewModel()
        advanceUntilIdle()

        // 全部视图下，高优先级刚需排在前面
        assertEquals(listOf("high_old", "low_new"), viewModel.uiState.value.needProducts.map { it.id })

        // 选中按价格升序的清单后，遵循该清单的 PRICE_ASC 排序
        viewModel.selectListFilter("l1")
        advanceUntilIdle()
        assertEquals(listOf("low_new", "high_old"), viewModel.uiState.value.needProducts.map { it.id })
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
        assertEquals(1, state.activeProductCount)
    }

    private fun createViewModel(): ListsViewModel {
        return ListsViewModel(
            shoppingListRepository = shoppingListRepository,
            productRepository = productRepository,
            festivalRepository = festivalRepository,
            executeProductActionUseCase = executeProductActionUseCase,
            exactReminderPlanner = exactReminderPlanner,
        )
    }
}
