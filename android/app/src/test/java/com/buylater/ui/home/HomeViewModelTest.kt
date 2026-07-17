package com.buylater.ui.home

import app.cash.turbine.test
import com.buylater.domain.repository.FestivalRepository
import com.buylater.domain.repository.ProductRepository
import com.buylater.domain.repository.ShoppingListRepository
import com.buylater.domain.model.Priority
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.ShoppingFestival
import com.buylater.domain.usecase.ExecuteProductActionUseCase
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var productRepository: ProductRepository
    private lateinit var shoppingListRepository: ShoppingListRepository
    private lateinit var festivalRepository: FestivalRepository

    private val productsFlow = MutableStateFlow<List<Product>>(emptyList())

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        productRepository = mockk(relaxed = true)
        shoppingListRepository = mockk(relaxed = true)
        festivalRepository = mockk()

        every { productRepository.getAllProducts() } returns productsFlow
        every { festivalRepository.loadPresetFestivalsFlow() } returns flowOf(emptyList())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `初始状态加载商品并计算复盘统计`() = runTest {
        productsFlow.value = listOf(
            createProduct("p1", "A", status = ProductStatus.BOUGHT, purchasedPrice = 100.0),
            createProduct("p2", "B", status = ProductStatus.ABANDONED, currentPrice = 50.0),
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.reviewStats.purchasedCount)
        assertEquals(100.0, viewModel.uiState.value.reviewStats.purchasedTotal, 0.01)
        assertEquals(1, viewModel.uiState.value.reviewStats.abandonedCount)
        assertEquals(50.0, viewModel.uiState.value.reviewStats.abandonedTotalSaved, 0.01)
    }

    @Test
    fun `本周需决策包含目标价已达成商品`() = runTest {
        val product = createProduct(
            id = "p1",
            title = "降价商品",
            currentPrice = 80.0,
            targetPrice = 100.0,
            status = ProductStatus.WAITING_PRICE,
        )
        productsFlow.value = listOf(product)

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.thisWeekDecision.size)
        assertEquals("p1", viewModel.uiState.value.thisWeekDecision.first().id)
    }

    @Test
    fun `本周待复盘包含冷静期本周结束商品`() = runTest {
        val now = Instant.now()
        val product = createProduct(
            id = "p1",
            title = "冷静期将结束",
            status = ProductStatus.COOLING,
            coolingEndAt = now.plus(2, ChronoUnit.DAYS),
        )
        productsFlow.value = listOf(product)

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.thisWeekReview.size)
    }

    @Test
    fun `本周需决策包含本周提醒商品`() = runTest {
        val now = Instant.now()
        val product = createProduct(
            id = "p1",
            title = "本周提醒",
            status = ProductStatus.CAPTURED,
            reminderDate = now.plus(3, ChronoUnit.DAYS),
        )
        productsFlow.value = listOf(product)

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.thisWeekDecision.size)
    }

    @Test
    fun `已购买和已放弃商品不计入决策和冷静期`() = runTest {
        productsFlow.value = listOf(
            createProduct("p1", "已购", status = ProductStatus.BOUGHT),
            createProduct("p2", "已放弃", status = ProductStatus.ABANDONED),
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(0, viewModel.uiState.value.thisWeekDecision.size)
        assertEquals(0, viewModel.uiState.value.thisWeekReview.size)
        assertEquals(0, viewModel.uiState.value.inCooling.size)
    }

    @Test
    fun `冷静期商品出现在冷静期区块`() = runTest {
        val now = Instant.now()
        productsFlow.value = listOf(
            createProduct("p1", "冷静中", status = ProductStatus.COOLING, coolingEndAt = now.plus(5, ChronoUnit.DAYS)),
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.inCooling.size)
        assertEquals("p1", viewModel.uiState.value.inCooling.first().id)
    }

    @Test
    fun `即将到来的购物节只显示7天内有关联商品的购物节`() = runTest {
        val festival = ShoppingFestival(
            id = "double11",
            name = "双11",
            date = Instant.now().plus(5, ChronoUnit.DAYS).toString().substring(0, 10),
            color = 0xFFF59E0B,
        )
        every { festivalRepository.loadPresetFestivalsFlow() } returns flowOf(listOf(festival))

        productsFlow.value = listOf(
            createProduct("p1", "双11商品", status = ProductStatus.CAPTURED, festivalId = "double11", currentPrice = 200.0),
            createProduct("p2", "无节日商品", status = ProductStatus.CAPTURED, currentPrice = 100.0),
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.upcomingFestivals.size)
        assertEquals("double11", viewModel.uiState.value.upcomingFestivals.first().festival.id)
        assertEquals(1, viewModel.uiState.value.upcomingFestivals.first().totalCount)
    }

    @Test
    fun `快速记录后清空输入框`() = runTest {
        productsFlow.value = emptyList()

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onQuickInputChange("想买的东西")
        advanceUntilIdle()
        assertEquals("想买的东西", viewModel.uiState.value.quickInput)

        viewModel.quickRecord()
        advanceUntilIdle()

        assertEquals("", viewModel.uiState.value.quickInput)
        coVerify { productRepository.insertProduct(any()) }
        coVerify { shoppingListRepository.addProductToList(any(), eq("default")) }
    }

    @Test
    fun `保存中重复调用快速记录只插入一次`() = runTest {
        productsFlow.value = emptyList()

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onQuickInputChange("想买的东西")
        viewModel.quickRecord()
        // 第一次调用已进入 isSaving，第二次应被直接忽略
        viewModel.quickRecord()
        advanceUntilIdle()

        coVerify(exactly = 1) { productRepository.insertProduct(any()) }
    }

    @Test
    fun `标记已购买更新商品状态`() = runTest {
        val product = createProduct("p1", "商品", status = ProductStatus.CAPTURED, currentPrice = 99.0)
        productsFlow.value = listOf(product)
        every { productRepository.getProductById("p1") } returns flowOf(product)

        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.markAsBought("p1")
        advanceUntilIdle()

        val captured = slot<Product>()
        coVerify { productRepository.updateProduct(capture(captured)) }
        assertEquals(ProductStatus.BOUGHT, captured.captured.status)
        assertEquals(99.0, captured.captured.purchasedPrice!!, 0.01)
        assertNotNull(captured.captured.purchasedAt)
        assertNotNull(captured.captured.lastActionAt)
    }

    @Test
    fun `标记已放弃更新商品状态`() = runTest {
        val product = createProduct("p1", "商品", status = ProductStatus.CAPTURED)
        productsFlow.value = listOf(product)
        every { productRepository.getProductById("p1") } returns flowOf(product)

        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.markAbandoned("p1")
        advanceUntilIdle()

        coVerify { productRepository.updateProduct(match { it.status == ProductStatus.ABANDONED }) }
    }

    private fun createViewModel(): HomeViewModel {
        return HomeViewModel(
            productRepository = productRepository,
            shoppingListRepository = shoppingListRepository,
            festivalRepository = festivalRepository,
            executeProductActionUseCase = ExecuteProductActionUseCase(),
        )
    }

    private fun createProduct(
        id: String,
        title: String,
        currentPrice: Double? = null,
        targetPrice: Double? = null,
        status: ProductStatus = ProductStatus.CAPTURED,
        coolingEndAt: Instant? = null,
        reminderDate: Instant? = null,
        festivalId: String? = null,
        purchasedPrice: Double? = null,
    ): Product = Product(
        id = id,
        title = title,
        reason = null,
        categoryId = "other",
        status = status,
        priority = Priority.OPTIONAL,
        purchaseStrategy = emptyList(),
        tags = emptyList(),
        currentPrice = currentPrice,
        targetPrice = targetPrice,
        platform = null,
        url = null,
        festivalId = festivalId,
        reminderDate = reminderDate,
        coolingStartAt = if (coolingEndAt != null) Instant.now() else null,
        coolingEndAt = coolingEndAt,
        seriesName = null,
        budgetGroupId = null,
        listIds = listOf("default"),
        note = null,
        createdAt = Instant.now(),
        updatedAt = Instant.now(),
        purchasedAt = if (status == ProductStatus.BOUGHT) Instant.now() else null,
        purchasedPrice = purchasedPrice,
        abandonedReason = if (status == ProductStatus.ABANDONED) "太贵" else null,
    )
}
