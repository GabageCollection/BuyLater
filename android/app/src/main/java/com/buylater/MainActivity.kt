package com.buylater

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.notification.NotificationHelper
import com.buylater.core.theme.AppTheme
import com.buylater.data.local.SettingsPreferences
import com.buylater.ui.shared.navigation.MainScaffold
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val settingsPreferences by lazy { SettingsPreferences(this) }

    private val notificationDestination = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        syncMotionScale()
        handleNotificationIntent(intent)
        setContent {
            // 订阅主题偏好（设置页修改后立即生效；脏数据在 SettingsPreferences 内回退 SYSTEM）
            val themeFlow = remember { settingsPreferences.themeFlow }
            val themeMode by themeFlow.collectAsStateWithLifecycle(initialValue = SettingsPreferences.ThemeMode.SYSTEM)
            val darkTheme = when (themeMode) {
                SettingsPreferences.ThemeMode.LIGHT -> false
                SettingsPreferences.ThemeMode.DARK -> true
                SettingsPreferences.ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            // 系统栏图标颜色跟随 App 内主题（而非系统主题）：
            // 用户手动切深色时，避免浅色系统下状态栏图标不可见
            LaunchedEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(Color.Transparent.value.toInt())
                    } else {
                        SystemBarStyle.light(Color.Transparent.value.toInt(), Color.Transparent.value.toInt())
                    },
                )
            }

            val productId by notificationDestination.collectAsStateWithLifecycle()
            AppTheme(darkTheme = darkTheme) {
                MainScaffold(notificationProductId = productId)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        syncMotionScale()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    /** 同步系统"移除动画"设置：ANIMATOR_DURATION_SCALE 为 0 时全局关闭动效 */
    private fun syncMotionScale() {
        val scale = Settings.Global.getFloat(
            contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
        AnimationTokens.motionScale = if (scale == 0f) 0f else 1f
    }

    private fun handleNotificationIntent(intent: Intent?) {
        notificationDestination.value = intent?.getStringExtra(NotificationHelper.EXTRA_PRODUCT_ID)
    }
}
