package com.buylater.ui.add

import com.buylater.domain.repository.FestivalRepository
import com.buylater.domain.repository.ProductRepository
import com.buylater.domain.repository.ShoppingListRepository
import com.buylater.domain.model.ListSortRule
import com.buylater.domain.model.PRESET_FESTIVALS
import com.buylater.domain.model.Priority
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.ShoppingList
import com.buylater.core.notification.ExactReminderPlanner
import com.buylater.domain.usecase.SaveProductUseCase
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
    private lateinit var productRepository: ProductRepository
    private lateinit var shoppingListRepository: ShoppingListRepository
    private lateinit var festivalRepository: FestivalRepository
    private lateinit var saveProductUseCase: SaveProductUseCase
    private lateinit var exactReminderPlanner: ExactReminderPlanner
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        productRepository = mockk(relaxed = true)
        shoppingListRepository = mockk(relaxed = true)
        festivalRepository = mockk(relaxed = true)
        saveProductUseCase = mockk(relaxed = true)
        exactReminderPlanner = mockk(relaxed = true)
        every { shoppingListRepository.getAllLists() } returns MutableStateFlow(
            listOf(
                ShoppingList("default", "默认", "0xFF0A84FF", null, ListSortRule.CREATED_DESC, null)
            )
        )
        // 购物节合并列表：测试中用内置预设列表
        every { festivalRepository.loadPresetFestivals() } returns PRESET_FESTIVALS
        every { festivalRepository.loadPresetFestivalsFlow() } returns MutableStateFlow(PRESET_FESTIVALS)
        viewModel = AddProductViewModel(
            productRepository = productRepository,
            shoppingListRepository = shoppingListRepository,
            festivalRepository = festivalRepository,
            saveProductUseCase = saveProductUseCase,
            exactReminderPlanner = exactReminderPlanner,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initialState coolingDays defaults to null`() {
        assertNull(viewModel.uiState.value.coolingDays)
    }

    @Test
    fun `save with targetPrice only and no currentPrice sets WAITING_PRICE`() = runTest {
        viewModel.onNameChange("Test Product")
        viewModel.onTargetPriceChange("100")
        viewModel.save()
        advanceUntilIdle()

        val captured = slot<Product>()
        coVerify { saveProductUseCase.insert(capture(captured)) }
        assertEquals(ProductStatus.WAITING_PRICE, captured.captured.status)
    }

    @Test
    fun `save with targetPrice and higher currentPrice sets WAITING_PRICE`() = runTest {
        viewModel.onNameChange("Test Product")
        viewModel.onCurrentPriceChange("150")
        viewModel.onTargetPriceChange("100")
        viewModel.save()
        advanceUntilIdle()

        val captured = slot<Product>()
        coVerify { saveProductUseCase.insert(capture(captured)) }
        assertEquals(ProductStatus.WAITING_PRICE, captured.captured.status)
    }

    @Test
    fun `save with targetPrice and lower currentPrice sets READY_TO_BUY`() = runTest {
        viewModel.onNameChange("Test Product")
        viewModel.onCurrentPriceChange("80")
        viewModel.onTargetPriceChange("100")
        viewModel.save()
        advanceUntilIdle()

        val captured = slot<Product>()
        coVerify { saveProductUseCase.insert(capture(captured)) }
        assertEquals(ProductStatus.READY_TO_BUY, captured.captured.status)
    }

    @Test
    fun `save with future festivalId sets WAITING_FESTIVAL`() = runTest {
        viewModel.onNameChange("Test Product")
        viewModel.onTargetFestivalChange("double11")
        viewModel.save()
        advanceUntilIdle()

        val captured = slot<Product>()
        coVerify { saveProductUseCase.insert(capture(captured)) }
        assertEquals(ProductStatus.WAITING_FESTIVAL, captured.captured.status)
    }

    @Test
    fun `save with coolingDays sets COOLING`() = runTest {
        viewModel.onNameChange("Test Product")
        viewModel.onCoolingDaysChange(7)
        viewModel.save()
        advanceUntilIdle()

        val captured = slot<Product>()
        coVerify { saveProductUseCase.insert(capture(captured)) }
        assertEquals(ProductStatus.COOLING, captured.captured.status)
        assertNotNull(captured.captured.coolingStartAt)
        assertNotNull(captured.captured.coolingEndAt)
    }

    @Test
    fun `save with coolingDays null sets CAPTURED`() = runTest {
        viewModel.onNameChange("Test Product")
        viewModel.onCoolingDaysChange(null)
        viewModel.save()
        advanceUntilIdle()

        val captured = slot<Product>()
        coVerify { saveProductUseCase.insert(capture(captured)) }
        assertEquals(ProductStatus.CAPTURED, captured.captured.status)
        assertNull(captured.captured.coolingStartAt)
        assertNull(captured.captured.coolingEndAt)
    }

    @Test
    fun `save with future reminderDate sets CAPTURED`() = runTest {
        viewModel.onNameChange("Test Product")
        viewModel.onReminderDateChange("2099-07-10")
        viewModel.onCoolingDaysChange(null)
        viewModel.save()
        advanceUntilIdle()

        val captured = slot<Product>()
        coVerify { saveProductUseCase.insert(capture(captured)) }
        assertEquals(ProductStatus.CAPTURED, captured.captured.status)
        assertNotNull(captured.captured.reminderDate)
    }

    @Test
    fun `save with no conditions sets CAPTURED`() = runTest {
        viewModel.onNameChange("Test Product")
        viewModel.onCoolingDaysChange(null)
        viewModel.save()
        advanceUntilIdle()

        val captured = slot<Product>()
        coVerify { saveProductUseCase.insert(capture(captured)) }
        assertEquals(ProductStatus.CAPTURED, captured.captured.status)
    }

    @Test
    fun `save sets correct purchaseStrategy`() = runTest {
        viewModel.onNameChange("Test Product")
        viewModel.onTargetPriceChange("100")
        viewModel.onTargetFestivalChange("double11")
        viewModel.onReminderDateChange("2099-07-10")
        viewModel.onSeriesNameChange("Series X")
        viewModel.save()
        advanceUntilIdle()

        val captured = slot<Product>()
        coVerify { saveProductUseCase.insert(capture(captured)) }
        // purchaseStrategy 已从领域模型移除（可由下列条件推导），改为断言真正的购买条件
        val saved = captured.captured
        assertNotNull(saved.targetPrice)
        assertNotNull(saved.festivalId)
        assertNotNull(saved.reminderDate)
        assertEquals("Series X", saved.seriesName)
    }

    @Test
    fun `save with blank name does nothing`() = runTest {
        viewModel.save()
        advanceUntilIdle()
        coVerify(exactly = 0) { saveProductUseCase.insert(any()) }
    }

    @Test
    fun `reset clears state to defaults`() = runTest {
        viewModel.onNameChange("Test Product")
        viewModel.onTargetPriceChange("100")
        viewModel.onCoolingDaysChange(14)
        viewModel.reset()

        val state = viewModel.uiState.value
        assertEquals("", state.name)
        assertEquals("", state.targetPrice)
        assertNull(state.coolingDays)
        assertEquals(AddProductStep.NAME, state.currentStep)
        assertFalse(state.saved)
    }

    @Test
    fun `canGoForward requires name in NAME step`() = runTest {
        viewModel.onNameChange("")
        assertFalse(viewModel.canGoForward())

        viewModel.onNameChange("Test")
        assertTrue(viewModel.canGoForward())
    }

    @Test
    fun `navigation walks NAME to CONDITION to OPTIONS and back`() = runTest {
        viewModel.onNameChange("Test")

        viewModel.goForward()
        assertEquals(AddProductStep.CONDITION, viewModel.uiState.value.currentStep)

        viewModel.goForward()
        assertEquals(AddProductStep.OPTIONS, viewModel.uiState.value.currentStep)

        // OPTIONS 步再前进仍停在 OPTIONS
        viewModel.goForward()
        assertEquals(AddProductStep.OPTIONS, viewModel.uiState.value.currentStep)

        viewModel.goBack()
        assertEquals(AddProductStep.CONDITION, viewModel.uiState.value.currentStep)

        viewModel.goBack()
        assertEquals(AddProductStep.NAME, viewModel.uiState.value.currentStep)

        // NAME 步再后退仍停在 NAME
        viewModel.goBack()
        assertEquals(AddProductStep.NAME, viewModel.uiState.value.currentStep)
    }

    @Test
    fun `goForward blocked when name blank`() = runTest {
        viewModel.onNameChange("")
        viewModel.goForward()
        assertEquals(AddProductStep.NAME, viewModel.uiState.value.currentStep)
    }

    @Test
    fun `save in NAME step saves name and reason`() = runTest {
        viewModel.onNameChange("Test Product")
        viewModel.onReasonChange("旧键盘坏了")
        viewModel.save()
        advanceUntilIdle()

        val captured = slot<Product>()
        coVerify { saveProductUseCase.insert(capture(captured)) }
        assertEquals("Test Product", captured.captured.title)
        assertEquals("旧键盘坏了", captured.captured.reason)
        assertEquals(ProductStatus.CAPTURED, captured.captured.status)
    }

    @Test
    fun `hasInput 初始状态为 false`() {
        assertFalse(viewModel.uiState.value.hasInput())
    }

    @Test
    fun `hasInput 仅修改分类优先级或清单选择也算有输入`() {
        viewModel.onCategoryChange(ProductCategory.DIGITAL)
        assertTrue(viewModel.uiState.value.hasInput())

        viewModel.reset()
        viewModel.onPriorityChange(Priority.MUST_BUY)
        assertTrue(viewModel.uiState.value.hasInput())

        viewModel.reset()
        viewModel.toggleListSelection("l2")
        assertTrue(viewModel.uiState.value.hasInput())
    }

    @Test
    fun `hasInput 从清单详情进入带来的默认清单不算输入`() {
        viewModel.setDefaultListId("l1")
        assertFalse(viewModel.uiState.value.hasInput())

        // 在来源清单基础上再改动清单选择则算输入
        viewModel.toggleListSelection("default")
        assertTrue(viewModel.uiState.value.hasInput())
    }
}
