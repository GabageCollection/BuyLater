package com.buylater.ui.add

import app.cash.turbine.test
import com.buylater.data.repository.ProductRepository
import com.buylater.domain.model.ListSortRule
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.PurchaseStrategy
import com.buylater.domain.model.ShoppingList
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
class AddProductViewModelTest {

    private lateinit var viewModel: AddProductViewModel
    private lateinit var productRepository: ProductRepository
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        productRepository = mockk(relaxed = true)
        every { productRepository.getAllLists() } returns MutableStateFlow(
            listOf(
                ShoppingList("default", "默认", "list", "#0071E3", null, ListSortRule.CREATED_DESC, null)
            )
        )
        viewModel = AddProductViewModel(productRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initialState coolingDays defaults to 7`() {
        assertEquals(7, viewModel.uiState.value.coolingDays)
    }

    @Test
    fun `save with targetPrice only and no currentPrice sets WAITING_PRICE`() = runTest {
        viewModel.onNameChange("Test Product")
        viewModel.onTargetPriceChange("100")
        viewModel.save()
        advanceUntilIdle()

        val captured = slot<Product>()
        coVerify { productRepository.insertProduct(capture(captured)) }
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
        coVerify { productRepository.insertProduct(capture(captured)) }
        assertEquals(ProductStatus.WAITING_PRICE, captured.captured.status)
    }

    @Test
    fun `save with targetPrice and lower currentPrice sets COOLING`() = runTest {
        viewModel.onNameChange("Test Product")
        viewModel.onCurrentPriceChange("80")
        viewModel.onTargetPriceChange("100")
        viewModel.save()
        advanceUntilIdle()

        val captured = slot<Product>()
        coVerify { productRepository.insertProduct(capture(captured)) }
        assertEquals(ProductStatus.COOLING, captured.captured.status)
    }

    @Test
    fun `save with festivalId sets WAITING_FESTIVAL`() = runTest {
        viewModel.onNameChange("Test Product")
        viewModel.onTargetFestivalChange("festival_1")
        viewModel.save()
        advanceUntilIdle()

        val captured = slot<Product>()
        coVerify { productRepository.insertProduct(capture(captured)) }
        assertEquals(ProductStatus.WAITING_FESTIVAL, captured.captured.status)
    }

    @Test
    fun `save with coolingDays sets COOLING`() = runTest {
        viewModel.onNameChange("Test Product")
        viewModel.onCoolingDaysChange(7)
        viewModel.save()
        advanceUntilIdle()

        val captured = slot<Product>()
        coVerify { productRepository.insertProduct(capture(captured)) }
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
        coVerify { productRepository.insertProduct(capture(captured)) }
        assertEquals(ProductStatus.CAPTURED, captured.captured.status)
        assertNull(captured.captured.coolingStartAt)
        assertNull(captured.captured.coolingEndAt)
    }

    @Test
    fun `save with reminderDate sets CAPTURED`() = runTest {
        viewModel.onNameChange("Test Product")
        viewModel.onReminderDateChange("2026-07-10")
        viewModel.onCoolingDaysChange(null)
        viewModel.save()
        advanceUntilIdle()

        val captured = slot<Product>()
        coVerify { productRepository.insertProduct(capture(captured)) }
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
        coVerify { productRepository.insertProduct(capture(captured)) }
        assertEquals(ProductStatus.CAPTURED, captured.captured.status)
    }

    @Test
    fun `targetPrice takes priority over festivalId`() = runTest {
        viewModel.onNameChange("Test Product")
        viewModel.onTargetPriceChange("100")
        viewModel.onTargetFestivalChange("festival_1")
        viewModel.save()
        advanceUntilIdle()

        val captured = slot<Product>()
        coVerify { productRepository.insertProduct(capture(captured)) }
        assertEquals(ProductStatus.WAITING_PRICE, captured.captured.status)
    }

    @Test
    fun `festivalId takes priority over coolingDays`() = runTest {
        viewModel.onNameChange("Test Product")
        viewModel.onTargetFestivalChange("festival_1")
        viewModel.onCoolingDaysChange(7)
        viewModel.save()
        advanceUntilIdle()

        val captured = slot<Product>()
        coVerify { productRepository.insertProduct(capture(captured)) }
        assertEquals(ProductStatus.WAITING_FESTIVAL, captured.captured.status)
    }

    @Test
    fun `coolingDays takes priority over reminderDate`() = runTest {
        viewModel.onNameChange("Test Product")
        viewModel.onCoolingDaysChange(7)
        viewModel.onReminderDateChange("2026-07-10")
        viewModel.save()
        advanceUntilIdle()

        val captured = slot<Product>()
        coVerify { productRepository.insertProduct(capture(captured)) }
        assertEquals(ProductStatus.COOLING, captured.captured.status)
    }

    @Test
    fun `save sets correct purchaseStrategy`() = runTest {
        viewModel.onNameChange("Test Product")
        viewModel.onTargetPriceChange("100")
        viewModel.onTargetFestivalChange("festival_1")
        viewModel.onReminderDateChange("2026-07-10")
        viewModel.onSeriesNameChange("Series X")
        viewModel.save()
        advanceUntilIdle()

        val captured = slot<Product>()
        coVerify { productRepository.insertProduct(capture(captured)) }
        val strategies = captured.captured.purchaseStrategy
        assertTrue(PurchaseStrategy.WAIT_PRICE_DROP in strategies)
        assertTrue(PurchaseStrategy.WAIT_FESTIVAL in strategies)
        assertTrue(PurchaseStrategy.REMINDER_DATE in strategies)
        assertTrue(PurchaseStrategy.SERIES_COMPLETE in strategies)
    }

    @Test
    fun `save with blank name does nothing`() = runTest {
        viewModel.save()
        advanceUntilIdle()
        coVerify(exactly = 0) { productRepository.insertProduct(any()) }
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
        assertEquals(7, state.coolingDays)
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
    fun `canGoForward requires reason in REASON step`() = runTest {
        viewModel.onNameChange("Test")
        viewModel.goForward()

        viewModel.onReasonChange("")
        assertFalse(viewModel.canGoForward())

        viewModel.onReasonChange("Because")
        assertTrue(viewModel.canGoForward())
    }
}