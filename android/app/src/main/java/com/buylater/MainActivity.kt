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
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.notification.NotificationHelper
import com.buylater.core.theme.AppTheme
import com.buylater.data.local.SettingsPreferences
import com.buylater.ui.shared.navigation.MainScaffold
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import javax.inject.Inject
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import com.buylater.core.util.AppClock
import com.buylater.core.util.LocalAppNow
import com.buylater.core.util.ParsedShareProduct
import com.buylater.core.util.parseSharedProduct
import androidx.compose.runtime.CompositionLocalProvider
import com.buylater.domain.repository.FestivalRepository
import java.time.LocalDate

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var settingsPreferences: SettingsPreferences
    @Inject lateinit var appClock: AppClock
    @Inject lateinit var festivalRepository: FestivalRepository

    private val notificationDestination = MutableStateFlow<Pair<String, Long>?>(null)
    private var notificationSequence = 0L
    private val shareDestination = MutableStateFlow<Pair<ParsedShareProduct, Long>?>(null)
    private var shareSequence = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // 系统栏样式在 LaunchedEffect 里按主题设置，这里不再重复调用 enableEdgeToEdge
        syncMotionScale()
        handleIncomingIntent(intent)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                var date: LocalDate? = null
                while (true) {
                    appClock.refresh()
                    val today = LocalDate.now()
                    if (date != today) {
                        festivalRepository.refresh()
                        date = today
                    }
                    delay(30_000)
                }
            }
        }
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
            // 用户手动切深色时，避免浅色系统下状态栏/导航栏图标不可见
            LaunchedEffect(darkTheme) {
                val transparent = android.graphics.Color.TRANSPARENT
                val barStyle = if (darkTheme) {
                    SystemBarStyle.dark(transparent)
                } else {
                    SystemBarStyle.light(transparent, transparent)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle,
                )
            }

            val productId by notificationDestination.collectAsStateWithLifecycle()
            val shared by shareDestination.collectAsStateWithLifecycle()
            val now by appClock.now.collectAsStateWithLifecycle()
            AppTheme(darkTheme = darkTheme) {
                CompositionLocalProvider(LocalAppNow provides now) {
                MainScaffold(
                    notificationProductId = productId?.first,
                    notificationRequestId = productId?.second,
                    onNotificationHandled = { notificationDestination.value = null; intent?.removeExtra(NotificationHelper.EXTRA_PRODUCT_ID) },
                    sharedProduct = shared?.first,
                    shareRequestId = shared?.second,
                    onShareHandled = {
                        shareDestination.value = null
                        intent?.removeExtra(Intent.EXTRA_TEXT)
                        intent?.removeExtra(Intent.EXTRA_SUBJECT)
                    },
                )
                }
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
        handleIncomingIntent(intent)
    }

    /** 同步系统"移除动画"设置：三个动画 scale 取最小值，全保真传给令牌（0 即关闭动效） */
    private fun syncMotionScale() {
        val animator = getFloatSetting(Settings.Global.ANIMATOR_DURATION_SCALE)
        val transition = getFloatSetting(Settings.Global.TRANSITION_ANIMATION_SCALE)
        val window = getFloatSetting(Settings.Global.WINDOW_ANIMATION_SCALE)
        AnimationTokens.motionScale = minOf(animator, transition, window)
    }

    private fun getFloatSetting(name: String): Float = try {
        Settings.Global.getFloat(contentResolver, name, 1f)
    } catch (e: Settings.SettingNotFoundException) {
        1f
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        intent.getStringExtra(NotificationHelper.EXTRA_PRODUCT_ID)?.let {
            notificationDestination.value = it to ++notificationSequence
        }
        if (intent.action == Intent.ACTION_SEND && intent.type?.startsWith("text/") == true) {
            val parsed = parseSharedProduct(
                text = intent.getStringExtra(Intent.EXTRA_TEXT),
                subject = intent.getStringExtra(Intent.EXTRA_SUBJECT),
            )
            if (parsed != null) {
                shareDestination.value = parsed to ++shareSequence
            }
        }
    }
}
