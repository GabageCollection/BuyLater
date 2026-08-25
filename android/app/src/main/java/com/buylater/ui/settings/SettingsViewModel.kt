package com.buylater.ui.settings

import android.net.Uri
import android.content.Context
import com.buylater.core.notification.ReminderScheduler
import com.buylater.data.backup.BackupData
import com.buylater.data.backup.BackupFormatException
import com.buylater.data.backup.BackupManager
import com.buylater.data.local.FilterPreferences
import com.buylater.data.local.SettingsPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import javax.inject.Inject
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

/**
 * 设置页 UI 状态
 */
data class SettingsUiState(
    val themeMode: SettingsPreferences.ThemeMode = SettingsPreferences.ThemeMode.SYSTEM,
    val notificationsEnabled: Boolean = true,
    val versionName: String = "1.0.0",
    val restorePreview: BackupRestorePreview? = null,
)

data class BackupRestorePreview(
    val productCount: Int,
    val listCount: Int,
    val festivalCount: Int,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val settingsPreferences: SettingsPreferences,
    private val filterPreferences: FilterPreferences,
    private val backupManager: BackupManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    /** 一次性提示事件（设置页用 Toast 展示） */
    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val events: SharedFlow<String> = _events.asSharedFlow()
    private var pendingRestore: BackupData? = null

    init {
        // DataStore 为异步读取：先展示默认值，读取完成后刷新状态
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    // 读取失败/脏数据回退默认值（防枚举重命名后崩溃），同 WishlistViewModel 的写法
                    themeMode = runCatching { SettingsPreferences.ThemeMode.valueOf(settingsPreferences.getTheme()) }
                        .getOrDefault(SettingsPreferences.ThemeMode.SYSTEM),
                    notificationsEnabled = settingsPreferences.getNotificationsEnabled(),
                )
            }
        }
    }

    fun setThemeMode(mode: SettingsPreferences.ThemeMode) {
        viewModelScope.launch {
            settingsPreferences.saveTheme(mode.name)
            _uiState.update { it.copy(themeMode = mode) }
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsPreferences.saveNotificationsEnabled(enabled)
            ReminderScheduler.setEnabled(appContext, enabled)
            _uiState.update { it.copy(notificationsEnabled = enabled) }
        }
    }

    /** 只重置清单页筛选偏好（wishlist_filter_prefs），不动主题/通知等应用设置 */
    fun clearFilterPreferences() {
        viewModelScope.launch {
            filterPreferences.clearAll()
            _events.emit("筛选偏好已重置")
        }
    }

    /** 导出三张表到用户选择的 JSON 文件 */
    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            runCatching { backupManager.exportBackup(uri) }
                .onSuccess { _events.emit("备份已导出") }
                .onFailure { _events.emit("导出失败：${it.message ?: "未知错误"}") }
        }
    }

    /** 先解析并展示恢复摘要；用户二次确认后才替换本地数据。 */
    fun prepareImport(uri: Uri) {
        viewModelScope.launch {
            runCatching { backupManager.readBackup(uri) }
                .onSuccess { data ->
                    pendingRestore = data
                    _uiState.update {
                        it.copy(
                            restorePreview = BackupRestorePreview(
                                productCount = data.products.size,
                                listCount = data.shoppingLists.size,
                                festivalCount = data.festivalDates.customFestivals.size,
                            ),
                        )
                    }
                }
                .onFailure { e ->
                    _events.emit(
                        if (e is BackupFormatException) e.message ?: "备份文件无效"
                        else "恢复失败：${e.message ?: "未知错误"}"
                    )
                }
        }
    }

    fun confirmImport() {
        val data = pendingRestore ?: return
        viewModelScope.launch {
            runCatching { backupManager.restoreBackup(data) }
                .onSuccess {
                    pendingRestore = null
                    if (data.preferencesIncluded) {
                        ReminderScheduler.setEnabled(appContext, data.settings.notificationsEnabled)
                    }
                    _uiState.update { it.copy(restorePreview = null) }
                    _events.emit("恢复成功：${data.products.size} 件商品、${data.shoppingLists.size} 个清单")
                }
                .onFailure { e ->
                    _events.emit("恢复失败：${e.message ?: "未知错误"}")
                }
        }
    }

    fun cancelImport() {
        pendingRestore = null
        _uiState.update { it.copy(restorePreview = null) }
    }
}
