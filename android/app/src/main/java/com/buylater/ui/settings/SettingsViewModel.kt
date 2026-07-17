package com.buylater.ui.settings

import android.net.Uri
import com.buylater.data.backup.BackupFormatException
import com.buylater.data.backup.BackupManager
import com.buylater.data.local.FilterPreferences
import com.buylater.data.local.SettingsPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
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
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsPreferences: SettingsPreferences,
    private val filterPreferences: FilterPreferences,
    private val backupManager: BackupManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    /** 一次性提示事件（设置页用 Toast 展示） */
    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val events: SharedFlow<String> = _events.asSharedFlow()

    init {
        _uiState.update {
            it.copy(
                // 读取失败/脏数据回退默认值（防枚举重命名后崩溃），同 WishlistViewModel 的写法
                themeMode = runCatching { SettingsPreferences.ThemeMode.valueOf(settingsPreferences.getTheme()) }
                    .getOrDefault(SettingsPreferences.ThemeMode.SYSTEM),
                notificationsEnabled = settingsPreferences.getNotificationsEnabled(),
            )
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

    /** 从 JSON 备份全量恢复（先清后插，单事务） */
    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            runCatching { backupManager.importBackup(uri) }
                .onSuccess { data ->
                    _events.emit("恢复成功：${data.products.size} 件商品、${data.shoppingLists.size} 个清单")
                }
                .onFailure { e ->
                    _events.emit(
                        if (e is BackupFormatException) e.message ?: "备份文件无效"
                        else "恢复失败：${e.message ?: "未知错误"}"
                    )
                }
        }
    }
}
