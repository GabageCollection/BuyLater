package com.buylater.ui.settings

import android.net.Uri
import android.content.Context
import app.cash.turbine.test
import com.buylater.data.backup.BackupData
import com.buylater.data.backup.BackupFormatException
import com.buylater.data.backup.BackupManager
import com.buylater.data.local.FilterPreferences
import com.buylater.data.local.SettingsPreferences
import com.buylater.data.local.entity.ProductEntity
import com.buylater.data.local.entity.ShoppingListEntity
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var settingsPreferences: SettingsPreferences
    private lateinit var appContext: Context
    private lateinit var filterPreferences: FilterPreferences
    private lateinit var backupManager: BackupManager

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        settingsPreferences = mockk(relaxed = true)
        appContext = mockk(relaxed = true)
        filterPreferences = mockk(relaxed = true)
        backupManager = mockk()
        coEvery { settingsPreferences.getTheme() } returns "SYSTEM"
        coEvery { settingsPreferences.getNotificationsEnabled() } returns true
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() =
        SettingsViewModel(appContext, settingsPreferences, filterPreferences, backupManager)

    @Test
    fun `初始化读取已保存的主题和通知设置`() = runTest {
        coEvery { settingsPreferences.getTheme() } returns "DARK"
        coEvery { settingsPreferences.getNotificationsEnabled() } returns false

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(SettingsPreferences.ThemeMode.DARK, viewModel.uiState.value.themeMode)
        assertFalse(viewModel.uiState.value.notificationsEnabled)
    }

    @Test
    fun `脏主题数据回退为跟随系统而不崩溃`() = runTest {
        coEvery { settingsPreferences.getTheme() } returns "BROKEN_LEGACY_VALUE"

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
    fun `重置筛选偏好只清筛选偏好不动应用设置`() = runTest {
        val viewModel = createViewModel()

        viewModel.clearFilterPreferences()
        advanceUntilIdle()

        coVerify { filterPreferences.clearAll() }
        // 不能误清主题/通知所在的应用设置
        coVerify(exactly = 0) { settingsPreferences.clearPreferences() }
        assertEquals(SettingsPreferences.ThemeMode.SYSTEM, viewModel.uiState.value.themeMode)
        assertTrue(viewModel.uiState.value.notificationsEnabled)
    }

    @Test
    fun `重置筛选偏好发送提示事件`() = runTest {
        val viewModel = createViewModel()

        viewModel.events.test {
            viewModel.clearFilterPreferences()
            advanceUntilIdle()
            assertEquals("筛选偏好已重置", awaitItem())
        }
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

    private fun productEntity(id: String) = ProductEntity(
        id = id, title = "商品$id", reason = null, categoryId = "other", status = "captured",
        priority = "casual", purchaseStrategy = null, tags = null, currentPrice = null,
        targetPrice = null, platform = null, url = null, festivalId = null, reminderDate = null,
        coolingStartAt = null, coolingEndAt = null, seriesName = null, budgetGroupId = null,
        note = null, createdAt = 0L, updatedAt = 0L, purchasedAt = null, purchasedPrice = null,
        abandonedReason = null, lastActionAt = null,
    )
}
