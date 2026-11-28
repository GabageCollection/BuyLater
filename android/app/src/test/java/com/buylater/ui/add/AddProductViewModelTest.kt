package com.buylater.ui.add

import com.buylater.domain.repository.ShoppingListRepository
import com.buylater.domain.model.DEFAULT_LIST_ID
import com.buylater.domain.model.ListSortRule
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.Priority
import com.buylater.domain.model.ShoppingList
import com.buylater.core.notification.ExactReminderPlanner
import com.buylater.domain.usecase.CreateListUseCase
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
    private lateinit var shoppingListRepository: ShoppingListRepository
    private lateinit var createListUseCase: CreateListUseCase
    private lateinit var saveProductUseCase: SaveProductUseCase
    private lateinit var exactReminderPlanner: ExactReminderPlanner
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        shoppingListRepository = mockk(relaxed = true)
        createListUseCase = mockk(relaxed = true)
        saveProductUseCase = mockk(relaxed = true)
        exactReminderPlanner = mockk(relaxed = true)
        every { shoppingListRepository.getAllLists() } returns MutableStateFlow(
            listOf(
                ShoppingList("default", "默认", "0xFF0A84FF", null, ListSortRule.CREATED_DESC, null)
            )
        )
        viewModel = AddProductViewModel(
            shoppingListRepository = shoppingListRepository,
            createListUseCase = createListUseCase,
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
        assertNull(captured.captured.currentPrice)
        assertNotNull(captured.captured.targetPrice)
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
    fun `save with future reminderDate sets WAITING_DATE`() = runTest {
        viewModel.onNameChange("Test Product")
        viewModel.onReminderDateChange("2099-07-10")
        viewModel.onCoolingDaysChange(null)
        viewModel.save()
        advanceUntilIdle()

        val captured = slot<Product>()
        coVerify { saveProductUseCase.insert(capture(captured)) }
        assertEquals(ProductStatus.WAITING_DATE, captured.captured.status)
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
    fun `save with reminderDate keeps reminder and planner is called`() = runTest {
        viewModel.onNameChange("Test Product")
        viewModel.onReminderDateChange("2099-07-10")
        viewModel.save()
        advanceUntilIdle()

        val captured = slot<Product>()
        coVerify { saveProductUseCase.insert(capture(captured)) }
        assertNotNull(captured.captured.reminderDate)
        coVerify { exactReminderPlanner.planFor(captured.captured) }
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
        assertFalse(state.saved)
    }

    @Test
    fun `reset 后重新默认选中默认清单并保留可选清单`() = runTest {
        advanceUntilIdle()
        viewModel.onNameChange("Test Product")
        viewModel.selectList("l2")

        viewModel.reset()

        val state = viewModel.uiState.value
        assertEquals("", state.name)
        // 每次打开添加页都从默认清单开始
        assertEquals(listOf(DEFAULT_LIST_ID), state.selectedListIds)
        // 可选清单来自仓库 Flow，重置后不会再发一次，必须保留，否则「加入清单」区块消失
        assertEquals(listOf(DEFAULT_LIST_ID), state.availableLists.map { it.id })
    }

    @Test
    fun `save with name and reason saves both`() = runTest {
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
        viewModel.selectList("l2")
        assertTrue(viewModel.uiState.value.hasInput())
    }

    @Test
    fun `加入清单为单选 选中新清单会替换当前选择`() {
        viewModel.selectList("l2")
        assertEquals(listOf("l2"), viewModel.uiState.value.selectedListIds)

        viewModel.selectList("l3")
        assertEquals(listOf("l3"), viewModel.uiState.value.selectedListIds)

        // 重复点击已选清单仍保留该项（至少一个清单）
        viewModel.selectList("l3")
        assertEquals(listOf("l3"), viewModel.uiState.value.selectedListIds)
    }

    @Test
    fun `hasInput 从清单详情进入带来的默认清单不算输入`() {
        viewModel.setDefaultListId("l1")
        assertFalse(viewModel.uiState.value.hasInput())

        // 在来源清单基础上再改动清单选择则算输入
        viewModel.selectList("default")
        assertTrue(viewModel.uiState.value.hasInput())
    }

    @Test
    fun `保存进行中忽略切换清单`() = runTest {
        val gate = kotlinx.coroutines.CompletableDeferred<Unit>()
        coEvery { saveProductUseCase.insert(any()) } coAnswers { gate.await() }
        viewModel.onNameChange("Test Product")
        viewModel.save()
        runCurrent()

        viewModel.selectList("l2")
        assertEquals(listOf(DEFAULT_LIST_ID), viewModel.uiState.value.selectedListIds)

        gate.complete(Unit)
        advanceUntilIdle()
    }
}
