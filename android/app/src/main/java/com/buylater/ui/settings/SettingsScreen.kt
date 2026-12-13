package com.buylater.ui.settings

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.BuildConfig
import com.buylater.R
import com.buylater.core.design.AppBackButton
import com.buylater.core.design.AppBottomSheet
import com.buylater.core.design.Dimens
import com.buylater.core.design.SelectablePill
import com.buylater.core.design.animation.pressableClickable
import com.buylater.core.design.cardChrome
import com.buylater.core.theme.*
import com.buylater.data.local.SettingsPreferences
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 设置页：偏好（主题、每日提醒）、数据管理（导出/恢复、关于入口）。
 *
 * 颜色统一走 App* 令牌，使主题选择（浅色/深色）在本页即时可见。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    androidx.activity.compose.BackHandler(enabled = uiState.isBusy) {}
    val context = LocalContext.current
    LifecycleResumeEffect(Unit) { viewModel.refreshNotificationAccess(); onPauseOrDispose { } }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showAboutSheet by remember { mutableStateOf(false) }
    var showLicensesDialog by remember { mutableStateOf(false) }
    var showFestivalSheet by remember { mutableStateOf(false) }

    // 备份导出/恢复的文件选择器
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let(viewModel::exportBackup) }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(viewModel::prepareImport) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.setNotificationsEnabled(granted)
        viewModel.refreshNotificationAccess()
    }

    // ViewModel 一次性提示（导出/恢复/重置结果）：用 Snackbar 而非 Toast，
    // 与详情页保持一致，且可以在 Compose 测试里断言
    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "设置",
                        style = AppPageTitle,
                        fontWeight = FontWeight.SemiBold,
                        color = AppFg,
                    )
                },
                navigationIcon = {
                    AppBackButton(onClick = { if (!uiState.isBusy) onBack() })
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AppWarmBg,
                    scrolledContainerColor = AppWarmBg,
                ),
                // 根 NavHost 已按状态栏高度让出顶部间距，这里再消耗一次会多出一整条状态栏的空白
                windowInsets = WindowInsets(0, 0, 0, 0),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AppWarmBg)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            SettingsSection(title = "偏好") {
                ThemeSelector(
                    selected = uiState.themeMode,
                    onSelected = viewModel::setThemeMode,
                )
                Spacer(modifier = Modifier.height(10.dp))
                SettingsSwitchRow(
                    label = "每日提醒",
                    subtitle = if (uiState.notificationsEnabled && !uiState.systemNotificationsEnabled) "系统通知未开放，暂时无法收到提醒" else "到期时提醒回顾；价格由你手动更新",
                    checked = uiState.notificationsEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled &&
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            viewModel.shouldRequestNotificationPermission()
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else viewModel.setNotificationsEnabled(enabled)
                    },
                )
                Spacer(modifier = Modifier.height(10.dp))
                SettingsActionRow(
                    label = "购物节日期",
                    subtitle = "共 ${uiState.festivals.size} 个 · 可调整日期或添加自定义节",
                    onClick = { if (!uiState.isBusy) showFestivalSheet = true },
                )
            }

            if (!uiState.systemNotificationsEnabled) {
                TextButton(onClick = {
                    try {
                        context.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        )
                    } catch (_: ActivityNotFoundException) {
                        try {
                            context.startActivity(
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.fromParts("package", context.packageName, null)
                                }
                            )
                        } catch (_: ActivityNotFoundException) {
                            scope.launch {
                                snackbarHostState.showSnackbar("无法打开系统通知设置，请前往系统设置手动开启")
                            }
                        }
                    }
                }) { Text("打开系统通知设置") }
            }
            if (uiState.isBusy) Text("正在处理备份，请稍候…", style = MaterialTheme.typography.bodySmall, color = AppFgSecondary)
            SettingsSection(title = "数据") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsActionRow(
                        label = "导出备份",
                        subtitle = "导出商品、清单、购物节与应用设置",
                        onClick = {
                            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                            if (!uiState.isBusy) exportLauncher.launch("buylater_backup_$timestamp.json")
                        },
                    )
                    SettingsActionRow(
                        label = "从备份恢复",
                        subtitle = "从 JSON 备份恢复",
                        onClick = {
                            // 部分机型/文件管理器把 .json 标成 text/* 或 octet-stream，一并放行；
                            // 内容由 BackupSerializer 严格校验
                            if (!uiState.isBusy) importLauncher.launch(arrayOf("application/json", "text/*", "application/octet-stream"))
                        },
                    )
                    SettingsActionRow(
                        label = "关于 BuyLater",
                        subtitle = "版本 ${BuildConfig.VERSION_NAME}",
                        onClick = { showAboutSheet = true },
                    )
                }
            }
        }
    }

    uiState.restorePreview?.let { preview ->
        AlertDialog(
            onDismissRequest = viewModel::cancelImport,
            title = { Text("确认恢复备份", color = AppFg) },
            modifier = Modifier.border(1.dp, AppBorder, RoundedCornerShape(CardCorner)),
            shape = RoundedCornerShape(CardCorner),
            containerColor = AppCardBg,
            text = {
                Text(
                    "将用备份中的 ${preview.productCount} 件商品、${preview.listCount} 个清单" +
                        "和 ${preview.festivalCount} 个自定义购物节覆盖当前数据。" +
                        (if (preview.preferencesIncluded) "主题和提醒偏好也会被覆盖。" else "不更改当前主题与提醒偏好。") + "此操作无法撤销。",
                    color = AppFgSecondary,
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmImport, enabled = !uiState.isBusy) {
                    Text("确认覆盖", color = AppAccentStrong)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelImport, enabled = !uiState.isBusy) {
                    Text("取消", color = AppFgSecondary)
                }
            },
        )
    }

    if (showFestivalSheet) {
        FestivalManageSheet(
            festivals = uiState.festivals,
            onUpdateDate = viewModel::updateFestivalDate,
            onAddCustom = viewModel::addCustomFestival,
            onDelete = viewModel::deleteFestival,
            onResetPresets = viewModel::resetPresetFestivals,
            onDismiss = { showFestivalSheet = false },
        )
    }

    if (showAboutSheet) {
        AppBottomSheet(onDismiss = { showAboutSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(IconTileCorner))
                        .background(AppSubtleBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "买",
                        style = AppTypography.displaySmall,
                        color = AppFgSecondary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    "BuyLater",
                    style = AppTypography.headlineMedium,
                    color = AppFg,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "版本 ${BuildConfig.VERSION_NAME}",
                    style = AppNumLabel,
                    color = AppFgSecondary,
                    modifier = Modifier.padding(top = 6.dp),
                )
                Text(
                    "把想买的记下来，在回顾日期或冷静期结束后再作决定。价格由你手动更新，不提供自动采价。",
                    style = AppTypography.bodyMedium,
                    color = AppFgSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 14.dp, bottom = 18.dp),
                )
                TextButton(onClick = { showLicensesDialog = true }) {
                    Text("开源许可", color = AppAccent)
                }
                Button(
                    onClick = { showAboutSheet = false },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(SmallPillCorner),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppFg,
                        contentColor = AppCardBg,
                    ),
                ) {
                    Text("完成", style = AppTypography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showLicensesDialog) {
        AlertDialog(
            onDismissRequest = { showLicensesDialog = false },
            title = { Text("开源许可", color = AppFg) },
            text = {
                val notices = androidx.compose.runtime.remember(context) {
                    context.resources.openRawResource(R.raw.open_source_notices).bufferedReader().use { it.readText() }
                }
                Text(notices, modifier = Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState()), color = AppFg)

            },
            modifier = Modifier.border(1.dp, AppBorder, RoundedCornerShape(CardCorner)),
            shape = RoundedCornerShape(CardCorner),
            containerColor = AppCardBg,
            tonalElevation = 0.dp,
            confirmButton = {
                TextButton(onClick = { showLicensesDialog = false }) {
                    Text("关闭", color = AppAccentStrong)
                }
            },
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit = {},
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = AppFgMuted,
            modifier = Modifier.padding(bottom = 10.dp),
        )
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemeSelector(
    selected: SettingsPreferences.ThemeMode,
    onSelected: (SettingsPreferences.ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SettingsPreferences.ThemeMode.entries.forEach { mode ->
            val label = when (mode) {
                SettingsPreferences.ThemeMode.SYSTEM -> "跟随系统"
                SettingsPreferences.ThemeMode.LIGHT -> "浅色"
                SettingsPreferences.ThemeMode.DARK -> "深色"
            }
            val isSelected = mode == selected
            SelectablePill(
                label = label,
                selected = isSelected,
                onClick = { onSelected(mode) },
                modifier = Modifier
                    .semantics { this.selected = isSelected },
                selectedContainerColor = AppAccent,
                variant = com.buylater.core.design.SelectablePillVariant.OUTLINED,
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    label: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .cardChrome()
            .pressableClickable(onClick = { onCheckedChange(!checked) }, haptic = false)
            .padding(Dimens.CardPadding),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleMedium, color = AppFg)
            Text(
                subtitle,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Normal,
                color = AppFgSecondary,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = AppCardBg,
                checkedTrackColor = AppAccent,
                uncheckedThumbColor = AppCardBg,
                uncheckedTrackColor = AppBorder,
            ),
        )
    }
}

@Composable
private fun SettingsActionRow(
    label: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isDestructive: Boolean = false,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .cardChrome()
            .pressableClickable(onClick = onClick, haptic = false)
            .padding(Dimens.CardPadding),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                label,
                style = MaterialTheme.typography.titleMedium,
                color = if (isDestructive) AppAccentStrong else AppFg,
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Normal,
                color = AppFgSecondary,
            )
        }
        Image(
            painter = painterResource(id = R.drawable.ic_chevron_right),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            colorFilter = ColorFilter.tint(AppFgMuted),
        )
    }
}
