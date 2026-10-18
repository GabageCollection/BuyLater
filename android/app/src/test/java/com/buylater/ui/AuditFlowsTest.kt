package com.buylater.ui

import com.buylater.core.notification.ExactReminderPlanner
import com.buylater.core.util.AppClock
import com.buylater.data.local.*
import com.buylater.domain.model.*
import com.buylater.domain.repository.*
import com.buylater.domain.usecase.*
import com.buylater.testing.*
import com.buylater.ui.products.*
import com.buylater.ui.detail.*
import com.buylater.ui.search.SearchViewModel
import com.buylater.ui.settings.SettingsViewModel
import io.mockk.*
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.time.Instant

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class AuditFlowsTest {
    @get:Rule val main = MainDispatcherRule()
    private val now = Instant.parse("2026-10-16T12:00:00Z")
    private val clock get() = AppClock().apply { refresh(this@AuditFlowsTest.now) }
    private val products = MutableStateFlow<List<Product>>(emptyList())
    private val festivals = MutableStateFlow(listOf(festival(id = "f", date = "2027-06-18")))
    private val lists = MutableStateFlow(listOf(shoppingList(id = "l")))
    private val productRepo = mockk<ProductRepository>(relaxed = true) {
        every { getAllProducts() } returns products
    }
    private val listRepo = mockk<ShoppingListRepository>(relaxed = true) {
        every { getAllLists() } returns lists
    }
    private val festivalRepo = mockk<FestivalRepository> {
        every { loadPresetFestivalsFlow() } returns festivals
    }
    private val preferences = mockk<FilterPreferences>(relaxed = true) {
        coEvery { load() } returns FilterSnapshot()
    }

    @Test fun `未分类与清单选择按并集合并`() = runTest {
        products.value = listOf(product(id = "in", listIds = listOf("l")), product(id = "out"))
        val vm = ProductsViewModel(listRepo, productRepo, festivalRepo, preferences, clock)
        advanceUntilIdle()
        vm.toggleListFilter("l"); vm.onUnlistedToggle()
        assertEquals(listOf("in", "out"), vm.uiState.value.filteredProducts.map { it.id })
    }
    @Test fun `概览跳转明确清空旧筛选而不是继承历史过滤`() = runTest {
        coEvery { preferences.load() } returns FilterSnapshot(activeStatus = "BOUGHT", activePriceRange = "OVER_2000")
        products.value = listOf(product(status = ProductStatus.REVIEW_DUE))
        val vm = ProductsViewModel(listRepo, productRepo, festivalRepo, preferences, clock)
        vm.showOverviewGroup(StatusGroupFilter.DECIDABLE)
        advanceUntilIdle()
        assertEquals(PriceRangeFilter.ALL, vm.uiState.value.activePriceRange)
        assertEquals(1, vm.uiState.value.filteredProducts.size)
    }
    @Test fun `从持久偏好恢复的失效ID会被清理`() = runTest {
        coEvery { preferences.load() } returns FilterSnapshot(selectedListIds = setOf("deleted"), activeFestival = "deleted")
        val vm = ProductsViewModel(listRepo, productRepo, festivalRepo, preferences, clock)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.selectedListIds.isEmpty())
        assertNull(vm.uiState.value.activeFestivalFilter)
    }

    @Test fun `搜索响应时钟到期且清单件数只算活跃`() = runTest {
        val ticker = clock
        products.value = listOf(product(title = "相机", reminderDate = now.plusSeconds(60), listIds = listOf("l")),
            product(id = "old", title = "旧相机", status = ProductStatus.BOUGHT, listIds = listOf("l")))
        val history = mockk<SearchHistoryStore>(relaxed = true) { every { load() } returns emptyList() }
        val vm = SearchViewModel(productRepo, listRepo, history, festivalRepo, ticker)
        vm.onQueryChange("相机"); advanceUntilIdle()
        assertEquals(ProductStatus.WAITING_DATE, vm.uiState.value.matchedProducts.first().status)
        assertEquals(1, vm.uiState.value.listProductCounts["l"])
        ticker.refresh(now.plusSeconds(61)); advanceUntilIdle()
        assertEquals(ProductStatus.READY_TO_BUY, vm.uiState.value.matchedProducts.first().status)
        assertEquals(2, vm.uiState.value.matchedProducts.size)
    }
    private fun detail(save: SaveProductUseCase, item: Product): ProductDetailViewModel {
        every { productRepo.getProductById(item.id) } returns MutableStateFlow(item)
        return ProductDetailViewModel(productRepo, listRepo, festivalRepo, ExecuteProductActionUseCase(), save,
            mockk<ExactReminderPlanner>(relaxed = true), clock)
    }
    @Test fun `删除成功前不发出离开状态且不重复提交`() = runTest {
        val gate = CompletableDeferred<Unit>()
        coEvery { productRepo.deleteProduct(any()) } coAnswers { gate.await() }
        val vm = detail(mockk(relaxed = true), product())
        vm.loadProduct("p1"); advanceUntilIdle()
        vm.deleteProduct(); vm.deleteProduct(); runCurrent()
        assertFalse(vm.uiState.value.deleted)
        assertTrue(vm.uiState.value.isActionRunning)
        coVerify(exactly = 1) { productRepo.deleteProduct(any()) }
        gate.complete(Unit); advanceUntilIdle()
        assertTrue(vm.uiState.value.deleted)
        assertFalse(vm.uiState.value.isActionRunning)
    }
    @Test fun `删除失败保留当前页并显示可重试错误`() = runTest {
        coEvery { productRepo.deleteProduct(any()) } throws IllegalStateException("disk")
        val vm = detail(mockk(relaxed = true), product())
        vm.loadProduct("p1"); advanceUntilIdle()
        vm.deleteProduct(); advanceUntilIdle()
        assertFalse(vm.uiState.value.deleted)
        assertNotNull(vm.uiState.value.actionError)
        assertFalse(vm.uiState.value.isActionRunning)
    }
    @Test fun `购买提交中再次点击不会产生第二次写入`() = runTest {
        val gate = CompletableDeferred<Unit>()
        val save = mockk<SaveProductUseCase> { coEvery { update(any()) } coAnswers { gate.await() } }
        val vm = detail(save, product())
        vm.loadProduct("p1"); advanceUntilIdle()
        vm.markAsBought(9.99); vm.markAsBought(8.88); runCurrent()
        coVerify(exactly = 1) { save.update(any()) }
        gate.complete(Unit); advanceUntilIdle()
        assertFalse(vm.uiState.value.isActionRunning)
    }
    @Test fun `新绑定购物节保存具体发生日期`() = runTest {
        val save = mockk<SaveProductUseCase>(relaxed = true)
        val original = product(createdAt = Instant.parse("2025-01-01T00:00:00Z"))
        val vm = detail(save, original)
        vm.loadProduct("p1"); advanceUntilIdle()
        vm.updateProduct(original.copy(festivalId = "f")); advanceUntilIdle()
        coVerify { save.update(match { it.festivalDate == "2027-06-18" && it.status == ProductStatus.WAITING_FESTIVAL }) }
    }
    @Test fun `设置订阅变化恢复后不保留旧主题选择`() = runTest {
        val settings = MutableStateFlow(SettingsSnapshot(theme = "LIGHT"))
        val store = mockk<SettingsPreferences> { every { preferencesFlow } returns settings }
        val vm = SettingsViewModel(mockk(relaxed = true), store, mockk(relaxed = true))
        advanceUntilIdle()
        settings.value = SettingsSnapshot(theme = "DARK", notificationsEnabled = true); advanceUntilIdle()
        assertEquals(SettingsPreferences.ThemeMode.DARK, vm.uiState.value.themeMode)
        assertTrue(vm.uiState.value.notificationsEnabled)
    }
}
