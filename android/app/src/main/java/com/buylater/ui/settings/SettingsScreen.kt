package com.buylater.ui.settings

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.BuildConfig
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
    onAboutClick: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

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
        if (!granted) viewModel.setNotificationsEnabled(false)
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
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = AppFg,
                    )
                },
                navigationIcon = {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .pressableClickable(onClick = onBack, haptic = false),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回",
                            modifier = Modifier.size(22.dp),
                            tint = AppFg,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AppWarmBg,
                    scrolledContainerColor = AppWarmBg,
                ),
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
                    subtitle = "在合适的时间提醒你回顾购物决策",
                    checked = uiState.notificationsEnabled,
                    onCheckedChange = { enabled ->
                        viewModel.setNotificationsEnabled(enabled)
                        if (enabled && viewModel.shouldRequestNotificationPermission()) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                )
            }

            SettingsSection(title = "数据") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsActionRow(
                        label = "导出备份",
                        subtitle = "将商品和清单导出为 JSON 文件",
                        onClick = {
                            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                            exportLauncher.launch("buylater_backup_$timestamp.json")
                        },
                    )
                    SettingsActionRow(
                        label = "从备份恢复",
                        subtitle = "从 JSON 备份恢复",
                        onClick = {
                            // 部分机型/文件管理器把 .json 标成 text/* 或 octet-stream，一并放行；
                            // 内容由 BackupSerializer 严格校验
                            importLauncher.launch(arrayOf("application/json", "text/*", "application/octet-stream"))
                        },
                    )
                    SettingsActionRow(
                        label = "关于 BuyLater",
                        subtitle = "版本 ${BuildConfig.VERSION_NAME}",
                        onClick = onAboutClick,
                    )
                }
            }
        }
    }

    uiState.restorePreview?.let { preview ->
        AlertDialog(
            onDismissRequest = viewModel::cancelImport,
            title = { Text("确认恢复备份") },
            text = {
                Text(
                    "将用备份中的 ${preview.productCount} 件商品、${preview.listCount} 个清单" +
                        "和 ${preview.festivalCount} 个自定义购物节覆盖当前数据。此操作无法撤销。"
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmImport) {
                    Text("确认覆盖", color = AppAccentStrong)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelImport) { Text("取消") }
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

@Composable
private fun ThemeSelector(
    selected: SettingsPreferences.ThemeMode,
    onSelected: (SettingsPreferences.ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                    .weight(1f)
                    .semantics { this.selected = isSelected },
                selectedContainerColor = AppAccent,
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
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = AppFgMuted,
            modifier = Modifier.size(20.dp),
        )
    }
}
