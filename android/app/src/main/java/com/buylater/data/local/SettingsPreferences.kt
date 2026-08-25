package com.buylater.data.local

import android.content.Context
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

data class SettingsSnapshot(
    val theme: String = SettingsPreferences.ThemeMode.SYSTEM.name,
    val notificationsEnabled: Boolean = true,
    val onboardingCompleted: Boolean = false,
)

/** 旧版 SharedPreferences 文件名，用于一次性迁移到 DataStore */
private const val LEGACY_PREFS_NAME = "buylater_settings_prefs"

private val Context.settingsDataStore by preferencesDataStore(
    name = "buylater_settings",
    produceMigrations = { context ->
        listOf(SharedPreferencesMigration(context, LEGACY_PREFS_NAME))
    },
)

/**
 * 应用设置持久化（DataStore）：主题、通知开关、引导完成标记。
 * 首次读取时自动从旧版 SharedPreferences（buylater_settings_prefs）迁移已有值。
 */
class SettingsPreferences(private val context: Context) {
    private val dataStore get() = context.settingsDataStore

    suspend fun saveTheme(theme: String) {
        dataStore.edit { it[KEY_THEME] = theme }
    }

    suspend fun getTheme(): String = dataStore.data.first()[KEY_THEME] ?: ThemeMode.SYSTEM.name

    /** 解析当前主题偏好；脏数据（旧枚举名/损坏值）回退 SYSTEM 而不是抛异常 */
    suspend fun themeMode(): ThemeMode =
        runCatching { ThemeMode.valueOf(getTheme()) }.getOrDefault(ThemeMode.SYSTEM)

    /** 主题偏好变化流：先发射当前值，之后每次修改发射新值（供 MainActivity 重组主题） */
    val themeFlow: Flow<ThemeMode>
        get() = dataStore.data
            .map { prefs ->
                runCatching { ThemeMode.valueOf(prefs[KEY_THEME] ?: ThemeMode.SYSTEM.name) }
                    .getOrDefault(ThemeMode.SYSTEM)
            }
            .distinctUntilChanged()

    suspend fun saveNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_NOTIFICATIONS] = enabled }
    }

    suspend fun getNotificationsEnabled(): Boolean = dataStore.data.first()[KEY_NOTIFICATIONS] ?: true

    suspend fun saveOnboardingCompleted(completed: Boolean) {
        dataStore.edit { it[KEY_ONBOARDING] = completed }
    }

    suspend fun getOnboardingCompleted(): Boolean = dataStore.data.first()[KEY_ONBOARDING] ?: false

    /** 用于 JSON 备份；不包含筛选等可重新生成的界面偏好。 */
    suspend fun snapshot(): SettingsSnapshot {
        val prefs = dataStore.data.first()
        return SettingsSnapshot(
            theme = prefs[KEY_THEME] ?: ThemeMode.SYSTEM.name,
            notificationsEnabled = prefs[KEY_NOTIFICATIONS] ?: true,
            onboardingCompleted = prefs[KEY_ONBOARDING] ?: false,
        )
    }

    suspend fun restore(snapshot: SettingsSnapshot) {
        dataStore.edit { prefs ->
            prefs[KEY_THEME] = snapshot.theme
            prefs[KEY_NOTIFICATIONS] = snapshot.notificationsEnabled
            prefs[KEY_ONBOARDING] = snapshot.onboardingCompleted
        }
    }

    /** 清除所有应用偏好设置（保留用户数据） */
    suspend fun clearPreferences() {
        dataStore.edit { it.clear() }
    }

    enum class ThemeMode {
        SYSTEM, LIGHT, DARK
    }

    companion object {
        private val KEY_THEME = stringPreferencesKey("theme_mode")
        private val KEY_NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        private val KEY_ONBOARDING = booleanPreferencesKey("onboarding_completed")
    }
}
