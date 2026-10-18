package com.buylater.data.local

import android.content.Context
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class SettingsSnapshot(
    val theme: String = SettingsPreferences.ThemeMode.SYSTEM.name,
    val notificationsEnabled: Boolean = false,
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
@Singleton
class SettingsPreferences @Inject constructor(@ApplicationContext private val context: Context) {
    private val dataStore get() = context.settingsDataStore

    suspend fun saveTheme(theme: String) {
        dataStore.edit { it[KEY_THEME] = theme }
    }

    /** 解析当前主题偏好；脏数据（旧枚举名/损坏值）回退 SYSTEM 而不是抛异常 */
    suspend fun themeMode(): ThemeMode = parseTheme(dataStore.data.first()[KEY_THEME])

    /** 主题偏好变化流：先发射当前值，之后每次修改发射新值（供 MainActivity 重组主题） */
    val themeFlow: Flow<ThemeMode>
        get() = dataStore.data
            .map { prefs -> parseTheme(prefs[KEY_THEME]) }
            .distinctUntilChanged()

    val preferencesFlow: Flow<SettingsSnapshot>
        get() = dataStore.data.map { prefs ->
            SettingsSnapshot(
                theme = parseTheme(prefs[KEY_THEME]).name,
                notificationsEnabled = prefs[KEY_NOTIFICATIONS] ?: false,
                onboardingCompleted = prefs[KEY_ONBOARDING] ?: false,
            )
        }.distinctUntilChanged()

    suspend fun saveNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_NOTIFICATIONS] = enabled }
    }

    suspend fun getNotificationsEnabled(): Boolean = dataStore.data.first()[KEY_NOTIFICATIONS] ?: false

    /** 用于 JSON 备份；不包含筛选等可重新生成的界面偏好。 */
    suspend fun snapshot(): SettingsSnapshot {
        val prefs = dataStore.data.first()
        return SettingsSnapshot(
            theme = prefs[KEY_THEME] ?: ThemeMode.SYSTEM.name,
            notificationsEnabled = prefs[KEY_NOTIFICATIONS] ?: false,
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

    enum class ThemeMode {
        SYSTEM, LIGHT, DARK
    }

    companion object {
        private val KEY_THEME = stringPreferencesKey("theme_mode")
        private val KEY_NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        private val KEY_ONBOARDING = booleanPreferencesKey("onboarding_completed")

        /** 主题解析：空值/旧枚举名/损坏值统一回退 SYSTEM */
        private fun parseTheme(raw: String?): ThemeMode =
            runCatching { ThemeMode.valueOf(raw ?: ThemeMode.SYSTEM.name) }.getOrDefault(ThemeMode.SYSTEM)
    }
}
