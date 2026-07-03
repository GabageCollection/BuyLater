package com.buylater.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * 应用设置持久化：主题、通知开关、数据偏好等。
 */
class SettingsPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveTheme(theme: String) = prefs.edit { putString(KEY_THEME, theme) }
    fun getTheme(): String = prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name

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
