package com.buylater.ui

import com.buylater.core.notification.ExactReminderPlanner
import com.buylater.core.util.AppClock
import com.buylater.data.local.*
import com.buylater.domain.model.*
import com.buylater.domain.repository.*
import com.buylater.domain.usecase.*
import com.buylater.testing.*
import com.buylater.ui.detail.*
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

    private fun detail(item: Product): ProductDetailViewModel {
        every { productRepo.getProductById(item.id) } returns MutableStateFlow(item)
        return ProductDetailViewModel(
            productRepo, listRepo, festivalRepo, ExecuteProductActionUseCase(),
            mockk<ExactReminderPlanner>(relaxed = true), clock,
        )
    }

    @Test fun `删除成功前不发出离开状态且不重复提交`() = runTest {
        val gate = CompletableDeferred<Unit>()
        coEvery { productRepo.deleteProduct(any()) } coAnswers { gate.await() }
        val vm = detail(product())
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
        val vm = detail(product())
        vm.loadProduct("p1"); advanceUntilIdle()
        vm.deleteProduct(); advanceUntilIdle()
        assertFalse(vm.uiState.value.deleted)
        assertNotNull(vm.uiState.value.actionError)
        assertFalse(vm.uiState.value.isActionRunning)
    }

    @Test fun `购买提交中再次点击不会产生第二次写入`() = runTest {
        val gate = CompletableDeferred<Unit>()
        coEvery { productRepo.saveProductWithLists(any()) } coAnswers { gate.await() }
        val vm = detail(product())
        vm.loadProduct("p1"); advanceUntilIdle()
        vm.markAsBought(9.99); vm.markAsBought(8.88); runCurrent()
        coVerify(exactly = 1) { productRepo.saveProductWithLists(any()) }
        gate.complete(Unit); advanceUntilIdle()
        assertFalse(vm.uiState.value.isActionRunning)
    }

    @Test fun `新绑定购物节保存具体发生日期`() = runTest {
        val original = product(createdAt = Instant.parse("2025-01-01T00:00:00Z"))
        val vm = detail(original)
        vm.loadProduct("p1"); advanceUntilIdle()
        vm.updateProduct(original.copy(festivalId = "f")); advanceUntilIdle()
        coVerify { productRepo.saveProductWithLists(match { it.festivalDate == "2027-06-18" && it.status == ProductStatus.WAITING_FESTIVAL }) }
    }

    @Test fun `需要买商品主操作为标记已购买`() {
        val actions = getAvailableActions(product(intent = PurchaseIntent.NEED, status = ProductStatus.CAPTURED), now)
        assertEquals(ProductAction.MarkAsBought, actions.first { it.isPrimary }.action)
    }

    @Test fun `设置订阅变化恢复后不保留旧主题选择`() = runTest {
        val settings = MutableStateFlow(SettingsSnapshot(theme = "LIGHT"))
        val store = mockk<SettingsPreferences> { every { preferencesFlow } returns settings }
        val vm = SettingsViewModel(mockk(relaxed = true), store, mockk(relaxed = true), festivalRepo)
        advanceUntilIdle()
        settings.value = SettingsSnapshot(theme = "DARK", notificationsEnabled = true); advanceUntilIdle()
        assertEquals(SettingsPreferences.ThemeMode.DARK, vm.uiState.value.themeMode)
        assertTrue(vm.uiState.value.notificationsEnabled)
    }
}
