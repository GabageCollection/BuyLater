package com.buylater.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * 应用设置持久化：主题、通知开关、数据偏好等。
 */
class SettingsPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveTheme(theme: String) = prefs.edit { putString(KEY_THEME, theme) }
    fun getTheme(): String = prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name

    /** 解析当前主题偏好；脏数据（旧枚举名/损坏值）回退 SYSTEM 而不是抛异常 */
    fun themeMode(): ThemeMode = runCatching { ThemeMode.valueOf(getTheme()) }.getOrDefault(ThemeMode.SYSTEM)

    /** 主题偏好变化流：先发射当前值，之后每次修改发射新值（供 MainActivity 重组主题） */
    val themeFlow: Flow<ThemeMode>
        get() = callbackFlow {
            val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                if (key == KEY_THEME) trySend(themeMode())
            }
            prefs.registerOnSharedPreferenceChangeListener(listener)
            trySend(themeMode())
            awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
        }.distinctUntilChanged()

    fun saveNotificationsEnabled(enabled: Boolean) = prefs.edit { putBoolean(KEY_NOTIFICATIONS, enabled) }
    fun getNotificationsEnabled(): Boolean = prefs.getBoolean(KEY_NOTIFICATIONS, true)

    fun saveOnboardingCompleted(completed: Boolean) = prefs.edit { putBoolean(KEY_ONBOARDING, completed) }
    fun getOnboardingCompleted(): Boolean = prefs.getBoolean(KEY_ONBOARDING, false)

    /** 清除所有应用偏好设置（保留用户数据） */
    fun clearPreferences() = prefs.edit { clear() }

    enum class ThemeMode {
        SYSTEM, LIGHT, DARK
    }

    companion object {
        private const val PREFS_NAME = "buylater_settings_prefs"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_NOTIFICATIONS = "notifications_enabled"
        private const val KEY_ONBOARDING = "onboarding_completed"
    }
}
