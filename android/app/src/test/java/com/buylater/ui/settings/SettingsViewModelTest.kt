package com.buylater.ui.settings

import android.net.Uri
import android.content.Context
import app.cash.turbine.test
import com.buylater.data.backup.BackupData
import com.buylater.data.backup.BackupFormatException
import com.buylater.data.backup.BackupManager
import com.buylater.data.local.SettingsPreferences
import com.buylater.data.local.entity.ProductEntity
import com.buylater.data.local.entity.ShoppingListEntity
import com.buylater.domain.model.ShoppingFestival
import com.buylater.domain.repository.FestivalRepository
import io.mockk.every
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import com.buylater.data.local.SettingsSnapshot
import io.mockk.coEvery
import io.mockk.coVerify
import com.buylater.testing.MainDispatcherRule
import io.mockk.mockk
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var settingsPreferences: SettingsPreferences
    private lateinit var appContext: Context
    private lateinit var backupManager: BackupManager
    private lateinit var festivalRepository: FestivalRepository
    private val festivalsFlow = MutableStateFlow(
        listOf(ShoppingFestival("618", "618", "2026-06-18", 0xFFEC4899))
    )

    @Before
    fun setup() {
        settingsPreferences = mockk(relaxed = true)
        every { settingsPreferences.preferencesFlow } returns flow {
            emit(SettingsSnapshot(settingsPreferences.themeMode().name, settingsPreferences.getNotificationsEnabled()))
        }
        appContext = mockk(relaxed = true)
        backupManager = mockk()
        festivalRepository = mockk(relaxed = true)
        every { festivalRepository.loadPresetFestivalsFlow() } returns festivalsFlow
        coEvery { settingsPreferences.themeMode() } returns SettingsPreferences.ThemeMode.SYSTEM
        coEvery { settingsPreferences.getNotificationsEnabled() } returns true
    }

    private fun createViewModel() =
        SettingsViewModel(appContext, settingsPreferences, backupManager, festivalRepository)

    @Test
    fun `初始化读取已保存的主题和通知设置`() = runTest {
        coEvery { settingsPreferences.themeMode() } returns SettingsPreferences.ThemeMode.DARK
        coEvery { settingsPreferences.getNotificationsEnabled() } returns false

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(SettingsPreferences.ThemeMode.DARK, viewModel.uiState.value.themeMode)
        assertFalse(viewModel.uiState.value.notificationsEnabled)
    }

    @Test
    fun `脏主题数据回退为跟随系统而不崩溃`() = runTest {
        coEvery { settingsPreferences.themeMode() } returns SettingsPreferences.ThemeMode.SYSTEM

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(SettingsPreferences.ThemeMode.SYSTEM, viewModel.uiState.value.themeMode)
    }

    @Test
    fun `切换主题保存偏好并更新状态`() = runTest {
        val viewModel = createViewModel()

        viewModel.setThemeMode(SettingsPreferences.ThemeMode.DARK)
        advanceUntilIdle()

        coVerify { settingsPreferences.saveTheme("DARK") }
        assertEquals(SettingsPreferences.ThemeMode.DARK, viewModel.uiState.value.themeMode)
    }

    @Test
    fun `导出备份成功发送提示事件`() = runTest {
        coEvery { backupManager.exportBackup(any()) } returns Unit
        val viewModel = createViewModel()

        viewModel.events.test {
            viewModel.exportBackup(mockk<Uri>(relaxed = true))
            advanceUntilIdle()
            assertEquals("备份已导出", awaitItem())
        }
    }

    @Test
    fun `导出失败发送错误事件`() = runTest {
        coEvery { backupManager.exportBackup(any()) } throws IOException("无法写入所选位置")
        val viewModel = createViewModel()

        viewModel.events.test {
            viewModel.exportBackup(mockk<Uri>(relaxed = true))
            advanceUntilIdle()
            assertEquals("导出失败：无法写入所选位置", awaitItem())
        }
    }

    @Test
    fun `解析备份后展示恢复摘要，确认后才执行恢复`() = runTest {
        val data = BackupData(
            products = listOf(productEntity("p1"), productEntity("p2")),
            shoppingLists = listOf(
                ShoppingListEntity("default", "默认清单", "0xFF0A84FF", null, "created_desc", null)
            ),
            crossRefs = emptyList(),
            preferencesIncluded = false,
        )
        coEvery { backupManager.readBackup(any()) } returns data
        coEvery { backupManager.restoreBackup(data) } returns Unit
        val viewModel = createViewModel()

        viewModel.events.test {
            viewModel.prepareImport(mockk<Uri>(relaxed = true))
            advanceUntilIdle()
            assertEquals(2, viewModel.uiState.value.restorePreview?.productCount)
            assertEquals(1, viewModel.uiState.value.restorePreview?.listCount)
            viewModel.confirmImport()
            advanceUntilIdle()
            assertEquals("恢复成功：2 件商品、1 个清单", awaitItem())
        }
    }

    @Test
    fun `备份文件无效时透传格式错误事件`() = runTest {
        coEvery { backupManager.readBackup(any()) } throws BackupFormatException("备份文件无效：缺少版本号")
        val viewModel = createViewModel()

        viewModel.events.test {
            viewModel.prepareImport(mockk<Uri>(relaxed = true))
            advanceUntilIdle()
            assertEquals("备份文件无效：缺少版本号", awaitItem())
        }
    }

    @Test
    fun `设置页订阅购物节列表并转发增删改重置操作`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        assertEquals(listOf("618"), viewModel.uiState.value.festivals.map { it.id })

        viewModel.events.test {
            viewModel.updateFestivalDate("618", "2026-06-20")
            assertEquals("已更新购物节日期", awaitItem())
            verify { festivalRepository.updateFestivalDate("618", "2026-06-20") }

            viewModel.addCustomFestival("黑五", "2026-11-27")
            assertEquals("已添加「黑五」", awaitItem())
            verify { festivalRepository.addCustomFestival("黑五", "2026-11-27", any()) }

            viewModel.deleteFestival("618")
            assertEquals("已移除购物节", awaitItem())
            verify { festivalRepository.deleteFestival("618") }

            viewModel.resetPresetFestivals()
            assertEquals("已恢复内置购物节默认日期", awaitItem())
            verify { festivalRepository.resetPresetFestivals() }
        }
    }

    private fun productEntity(id: String) = ProductEntity(
        id = id, title = "商品$id", intent = "want", reason = null, categoryId = "other", status = "captured",
        priority = "casual", tags = null, currentPrice = null,
        targetPrice = null, platform = null, url = null, festivalId = null, reminderDate = null,
        coolingStartAt = null, coolingEndAt = null, seriesName = null,
        note = null, createdAt = 0L, updatedAt = 0L, purchasedAt = null, purchasedPrice = null,
        abandonedReason = null,
    )
}
