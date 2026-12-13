package com.buylater.ui.add

import com.buylater.core.notification.ExactReminderPlanner
import com.buylater.core.util.ParsedShareProduct
import com.buylater.domain.model.DEFAULT_LIST_ID
import com.buylater.domain.model.ListSortRule
import com.buylater.domain.model.Priority
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.PurchaseIntent
import com.buylater.domain.model.ShoppingFestival
import com.buylater.domain.model.ShoppingList
import com.buylater.domain.repository.FestivalRepository
import com.buylater.domain.repository.ProductRepository
import com.buylater.domain.repository.ShoppingListRepository
import com.buylater.domain.usecase.CreateListUseCase
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AddProductViewModelTest {

    private lateinit var viewModel: AddProductViewModel
    private lateinit var shoppingListRepository: ShoppingListRepository
    private lateinit var festivalRepository: FestivalRepository
    private lateinit var productRepository: ProductRepository
    private lateinit var createListUseCase: CreateListUseCase
    private lateinit var exactReminderPlanner: ExactReminderPlanner
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        shoppingListRepository = mockk(relaxed = true)
        festivalRepository = mockk(relaxed = true)
        productRepository = mockk(relaxed = true)
        createListUseCase = mockk(relaxed = true)
        exactReminderPlanner = mockk(relaxed = true)
        every { shoppingListRepository.getAllLists() } returns MutableStateFlow(
            listOf(
                ShoppingList("default", "默认", "0xFF2E6F5E", null, ListSortRule.CREATED_DESC, null)
            )
        )
        every { festivalRepository.loadPresetFestivalsFlow() } returns MutableStateFlow(
            listOf(
                ShoppingFestival("f_618", "618", "2099-06-18", 0xFFD96B38)
            )
        )
        viewModel = AddProductViewModel(
            shoppingListRepository = shoppingListRepository,
            festivalRepository = festivalRepository,
            productRepository = productRepository,
            createListUseCase = createListUseCase,
            exactReminderPlanner = exactReminderPlanner,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `默认进入需要买轨道且不强制冷静期`() {
        val state = viewModel.uiState.value
        assertEquals(PurchaseIntent.NEED, state.intent)
        assertNull(state.coolingDays)
        assertFalse(state.hasInput())
    }

    @Test
    fun `需要买保存预估价到 currentPrice 且状态为 CAPTURED`() = runTest {
        viewModel.onNameChange("电动牙刷头")
        viewModel.onTargetPriceChange("49.5")
        viewModel.save()
        advanceUntilIdle()

        val captured = slot<Product>()
        coVerify { productRepository.saveProductWithLists(capture(captured)) }
        assertEquals(PurchaseIntent.NEED, captured.captured.intent)
        assertEquals(ProductStatus.CAPTURED, captured.captured.status)
        assertEquals(49.5, captured.captured.currentPrice ?: 0.0, 0.01)
        assertNull(captured.captured.targetPrice)
        assertNull(captured.captured.coolingEndAt)
    }

    @Test
    fun `切换再想想自动带出7天冷静期并保存目标价`() = runTest {
        viewModel.onIntentChange(PurchaseIntent.WANT)
        assertEquals(7, viewModel.uiState.value.coolingDays)

        viewModel.onNameChange("降噪耳机")
        viewModel.onTargetPriceChange("999")
        viewModel.save()
        advanceUntilIdle()

        val captured = slot<Product>()
        coVerify { productRepository.saveProductWithLists(capture(captured)) }
        assertEquals(PurchaseIntent.WANT, captured.captured.intent)
        assertEquals(ProductStatus.COOLING, captured.captured.status)
        assertNull(captured.captured.currentPrice)
        assertEquals(999.0, captured.captured.targetPrice ?: 0.0, 0.01)
        assertNotNull(captured.captured.coolingEndAt)
    }

    @Test
    fun `再想想关闭冷静期仅设目标价时状态为 WAITING_PRICE`() = runTest {
        viewModel.onIntentChange(PurchaseIntent.WANT)
        viewModel.onCoolingDaysChange(null)
        viewModel.onNameChange("机械键盘")
        viewModel.onTargetPriceChange("399")
        viewModel.save()
        advanceUntilIdle()

        val captured = slot<Product>()
        coVerify { productRepository.saveProductWithLists(capture(captured)) }
        assertEquals(ProductStatus.WAITING_PRICE, captured.captured.status)
        assertEquals(399.0, captured.captured.targetPrice ?: 0.0, 0.01)
    }

    @Test
    fun `setInitialIntent 设置初始轨道不误判为用户输入`() {
        viewModel.setInitialIntent(PurchaseIntent.WANT)
        assertEquals(PurchaseIntent.WANT, viewModel.uiState.value.intent)
        assertEquals(7, viewModel.uiState.value.coolingDays)
        assertFalse(viewModel.uiState.value.hasInput())
    }

    @Test
    fun `save with future reminderDate sets WAITING_DATE and plans reminder`() = runTest {
        viewModel.onNameChange("Test Product")
        viewModel.onReminderDateChange("2099-07-10")
        viewModel.save()
        advanceUntilIdle()

        val captured = slot<Product>()
        coVerify { productRepository.saveProductWithLists(capture(captured)) }
        assertEquals(ProductStatus.WAITING_DATE, captured.captured.status)
        coVerify { exactReminderPlanner.planFor(captured.captured) }
    }

    @Test
    fun `save with blank name does nothing`() = runTest {
        viewModel.save()
        advanceUntilIdle()
        coVerify(exactly = 0) { productRepository.saveProductWithLists(any()) }
    }

    @Test
    fun `reset 后重新默认选中默认清单并保留可选清单`() = runTest {
        advanceUntilIdle()
        viewModel.onNameChange("Test Product")
        viewModel.selectList("l2")
        viewModel.reset()

        val state = viewModel.uiState.value
        assertEquals("", state.name)
        assertEquals(listOf(DEFAULT_LIST_ID), state.selectedListIds)
        assertEquals(listOf(DEFAULT_LIST_ID), state.availableLists.map { it.id })
    }

    @Test
    fun `hasInput 仅修改分类优先级或清单选择也算有输入`() {
        viewModel.onCategoryChange(ProductCategory.DIGITAL)
        assertTrue(viewModel.uiState.value.hasInput())

        viewModel.reset()
        viewModel.onPriorityChange(Priority.MUST_BUY)
        assertTrue(viewModel.uiState.value.hasInput())

        viewModel.reset()
        viewModel.selectList("l2")
        assertTrue(viewModel.uiState.value.hasInput())
    }

    @Test
    fun `hasInput 从清单详情进入带来的默认清单不算输入`() {
        viewModel.setDefaultListId("l1")
        assertFalse(viewModel.uiState.value.hasInput())

        viewModel.selectList("default")
        assertTrue(viewModel.uiState.value.hasInput())
    }

    @Test
    fun `保存进行中忽略切换清单`() = runTest {
        val gate = kotlinx.coroutines.CompletableDeferred<Unit>()
        coEvery { productRepository.saveProductWithLists(any()) } coAnswers { gate.await() }
        viewModel.onNameChange("Test Product")
        viewModel.save()
        runCurrent()

        viewModel.selectList("l2")
        assertEquals(listOf(DEFAULT_LIST_ID), viewModel.uiState.value.selectedListIds)

        gate.complete(Unit)
        advanceUntilIdle()
    }

    @Test
    fun `prefillFromShare 预填标题平台链接并默认归入再想想7天冷静期`() = runTest {
        viewModel.prefillFromShare(
            ParsedShareProduct(
                title = "索尼 WH-1000XM5",
                url = "https://item.jd.com/10001234.html",
                platform = "京东",
            )
        )
        val state = viewModel.uiState.value
        assertEquals(PurchaseIntent.WANT, state.intent)
        assertEquals("索尼 WH-1000XM5", state.name)
        assertEquals("https://item.jd.com/10001234.html", state.url)
        assertEquals("京东", state.platform)
        assertEquals(7, state.coolingDays)
        assertTrue(state.fromShare)

        viewModel.save()
        advanceUntilIdle()

        val captured = slot<Product>()
        coVerify { productRepository.saveProductWithLists(capture(captured)) }
        assertEquals(PurchaseIntent.WANT, captured.captured.intent)
        assertEquals(ProductStatus.COOLING, captured.captured.status)
        assertEquals("京东", captured.captured.platform)
        assertEquals("https://item.jd.com/10001234.html", captured.captured.url)
    }

    @Test
    fun `非法商品链接阻止保存并给出提示`() = runTest {
        viewModel.onNameChange("测试商品")
        viewModel.onUrlChange("not-a-valid-url")
        assertNotNull(viewModel.uiState.value.urlError)

        viewModel.save()
        advanceUntilIdle()
        coVerify(exactly = 0) { productRepository.saveProductWithLists(any()) }
    }

    @Test
    fun `再想想快记绑定购物节时固定保存发生日期并进入 WAITING_FESTIVAL`() = runTest {
        advanceUntilIdle()
        viewModel.onIntentChange(PurchaseIntent.WANT)
        viewModel.onCoolingDaysChange(null)
        viewModel.onNameChange("显示器")
        viewModel.onFestivalChange("f_618")
        assertTrue(viewModel.uiState.value.hasInput())

        viewModel.save()
        advanceUntilIdle()

        val captured = slot<Product>()
        coVerify { productRepository.saveProductWithLists(capture(captured)) }
        assertEquals("f_618", captured.captured.festivalId)
        assertEquals("2099-06-18", captured.captured.festivalDate)
        assertEquals(ProductStatus.WAITING_FESTIVAL, captured.captured.status)
    }

    @Test
    fun `切回需要买时自动清空已选购物节`() = runTest {
        advanceUntilIdle()
        viewModel.onIntentChange(PurchaseIntent.WANT)
        viewModel.onFestivalChange("f_618")
        assertEquals("f_618", viewModel.uiState.value.selectedFestivalId)

        viewModel.onIntentChange(PurchaseIntent.NEED)
        assertNull(viewModel.uiState.value.selectedFestivalId)
    }
}
