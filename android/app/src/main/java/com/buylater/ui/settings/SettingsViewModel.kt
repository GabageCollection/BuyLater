package com.buylater.ui.settings

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import com.buylater.core.notification.ReminderScheduler
import com.buylater.data.backup.BackupData
import com.buylater.data.backup.BackupFormatException
import com.buylater.data.backup.BackupManager
import com.buylater.data.local.SettingsPreferences
import com.buylater.domain.model.ShoppingFestival
import com.buylater.domain.repository.FestivalRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import javax.inject.Inject
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * 设置页 UI 状态
 */
data class SettingsUiState(
    val themeMode: SettingsPreferences.ThemeMode = SettingsPreferences.ThemeMode.SYSTEM,
    val notificationsEnabled: Boolean = false,
    val isBusy: Boolean = false,
    val systemNotificationsEnabled: Boolean = false,
    val restorePreview: BackupRestorePreview? = null,
    val festivals: List<ShoppingFestival> = emptyList(),
)

data class BackupRestorePreview(
    val productCount: Int,
    val listCount: Int,
    val festivalCount: Int,
    val preferencesIncluded: Boolean = false,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val settingsPreferences: SettingsPreferences,
    private val backupManager: BackupManager,
    private val festivalRepository: FestivalRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    /** 一次性提示事件（设置页用 Snackbar 展示） */
    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val events: SharedFlow<String> = _events.asSharedFlow()
    private var pendingRestore: BackupData? = null

    init {
        viewModelScope.launch {
            settingsPreferences.preferencesFlow.collect { prefs ->
                _uiState.update {
                    it.copy(themeMode = SettingsPreferences.ThemeMode.valueOf(prefs.theme),
                        notificationsEnabled = prefs.notificationsEnabled)
                }
            }
        }
        viewModelScope.launch {
            festivalRepository.loadPresetFestivalsFlow().collect { festivals ->
                _uiState.update { it.copy(festivals = festivals) }
            }
        }
    }

    fun refreshNotificationAccess() {
        val channel = appContext.getSystemService(android.app.NotificationManager::class.java)
            ?.getNotificationChannel(com.buylater.BuyLaterApplication.CHANNEL_ID)
        _uiState.update {
            it.copy(
                systemNotificationsEnabled = androidx.core.app.NotificationManagerCompat.from(appContext)
                    .areNotificationsEnabled() &&
                    channel?.importance != android.app.NotificationManager.IMPORTANCE_NONE,
            )
        }
    }

    fun setThemeMode(mode: SettingsPreferences.ThemeMode) {
        if (_uiState.value.isBusy) return
        viewModelScope.launch {
            settingsPreferences.saveTheme(mode.name)
            _uiState.update { it.copy(themeMode = mode) }
        }
    }

    /** 是否还需要向系统申请通知权限（Android 13+ 且尚未授权） */
    fun shouldRequestNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        return ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        if (_uiState.value.isBusy) return
        viewModelScope.launch {
            settingsPreferences.saveNotificationsEnabled(enabled)
            ReminderScheduler.setEnabled(appContext, enabled)
            _uiState.update { it.copy(notificationsEnabled = enabled) }
        }
    }

    /** 导出三张表到用户选择的 JSON 文件 */
    fun exportBackup(uri: Uri) {
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            try {
                backupManager.exportBackup(uri)
                _events.emit("备份已导出")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.emit("导出失败：${e.message ?: "未知错误"}")
            } finally {
                _uiState.update { it.copy(isBusy = false) }
            }
        }
    }

    /** 先解析并展示恢复摘要；用户二次确认后才替换本地数据。 */
    fun prepareImport(uri: Uri) {
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            try {
                val data = backupManager.readBackup(uri)
                pendingRestore = data
                _uiState.update {
                    it.copy(
                        restorePreview = BackupRestorePreview(
                            productCount = data.products.size,
                            listCount = data.shoppingLists.size,
                            festivalCount = data.festivalDates.customFestivals.size,
                            preferencesIncluded = data.preferencesIncluded,
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.emit(
                    if (e is BackupFormatException) e.message ?: "备份文件无效"
                    else "恢复失败：${e.message ?: "未知错误"}"
                )
            } finally {
                _uiState.update { it.copy(isBusy = false) }
            }
        }
    }

    fun confirmImport() {
        if (_uiState.value.isBusy) return
        val data = pendingRestore ?: return
        _uiState.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            try {
                backupManager.restoreBackup(data)
                pendingRestore = null
                if (data.preferencesIncluded) {
                    ReminderScheduler.setEnabled(appContext, data.settings.notificationsEnabled)
                }
                _uiState.update { it.copy(restorePreview = null) }
                _events.emit("恢复成功：${data.products.size} 件商品、${data.shoppingLists.size} 个清单")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.emit("恢复失败：${e.message ?: "未知错误"}")
            } finally {
                _uiState.update { it.copy(isBusy = false) }
            }
        }
    }

    fun cancelImport() {
        if (_uiState.value.isBusy) return
        pendingRestore = null
        _uiState.update { it.copy(restorePreview = null) }
    }

    fun updateFestivalDate(festivalId: String, date: String) {
        if (_uiState.value.isBusy) return
        runCatching { festivalRepository.updateFestivalDate(festivalId, date) }
            .onSuccess { _events.tryEmit("已更新购物节日期") }
            .onFailure { _events.tryEmit("日期格式无效，请重试") }
    }

    fun addCustomFestival(name: String, date: String) {
        if (_uiState.value.isBusy) return
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        runCatching { festivalRepository.addCustomFestival(trimmed, date) }
            .onSuccess { _events.tryEmit("已添加「$trimmed」") }
            .onFailure { _events.tryEmit("添加失败，请检查名称与日期") }
    }

    fun deleteFestival(festivalId: String) {
        if (_uiState.value.isBusy) return
        runCatching { festivalRepository.deleteFestival(festivalId) }
            .onSuccess { _events.tryEmit("已移除购物节") }
            .onFailure { _events.tryEmit("移除失败，请重试") }
    }

    fun resetPresetFestivals() {
        if (_uiState.value.isBusy) return
        runCatching { festivalRepository.resetPresetFestivals() }
            .onSuccess { _events.tryEmit("已恢复内置购物节默认日期") }
            .onFailure { _events.tryEmit("恢复失败，请重试") }
    }
}
