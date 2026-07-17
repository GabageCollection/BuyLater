package com.buylater

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.core.theme.AppTheme
import com.buylater.data.local.SettingsPreferences
import com.buylater.ui.shared.navigation.MainScaffold
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val settingsPreferences by lazy { SettingsPreferences(this) }

    private val requestNotificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* 结果无需处理 */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()
        setContent {
            // 订阅主题偏好（设置页修改后立即生效；脏数据在 SettingsPreferences 内回退 SYSTEM）
            val themeFlow = remember { settingsPreferences.themeFlow }
            val themeMode by themeFlow.collectAsStateWithLifecycle(initialValue = settingsPreferences.themeMode())
            val darkTheme = when (themeMode) {
                SettingsPreferences.ThemeMode.LIGHT -> false
                SettingsPreferences.ThemeMode.DARK -> true
                SettingsPreferences.ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            AppTheme(darkTheme = darkTheme) {
                MainScaffold()
            }
        }
    }

    /**
     * Android 13+（API 33+）需要运行时申请通知权限，否则所有提醒通知都不会展示。
     * 启动时请求一次；用户已在设置中关闭通知开关则不再请求。
     */
    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (!settingsPreferences.getNotificationsEnabled()) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            == PackageManager.PERMISSION_GRANTED
        ) return
        requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
