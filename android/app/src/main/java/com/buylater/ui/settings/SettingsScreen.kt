package com.buylater.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.content.ContextCompat
import com.buylater.BuildConfig
import com.buylater.core.theme.*
import com.buylater.data.local.SettingsPreferences
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 设置页：主题、通知、数据管理、关于入口。
 *
 * 颜色统一走 MaterialTheme.colorScheme，使主题选择（浅色/深色）在本页即时可见。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onAboutClick: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme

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

    // ViewModel 一次性提示（导出/恢复/重置结果）
    LaunchedEffect(Unit) {
        viewModel.events.collect { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "设置",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onBackground,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回",
                            tint = colorScheme.onBackground,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorScheme.background,
                    scrolledContainerColor = colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colorScheme.background)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            SettingsSection(title = "外观") {
                ThemeSelector(
                    selected = uiState.themeMode,
                    onSelected = viewModel::setThemeMode,
                )
            }

            SettingsSection(title = "通知") {
                SettingsSwitchRow(
                    label = "每日提醒",
                    subtitle = "在合适的时间提醒你回顾购物决策",
                    checked = uiState.notificationsEnabled,
                    onCheckedChange = { enabled ->
                        viewModel.setNotificationsEnabled(enabled)
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        ) {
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
                        subtitle = "选择 JSON 文件恢复数据（全量替换，先在原机导出备份）",
                        onClick = {
                            // 部分机型/文件管理器把 .json 标成 text/* 或 octet-stream，一并放行；
                            // 内容由 BackupSerializer 严格校验
                            importLauncher.launch(arrayOf("application/json", "text/*", "application/octet-stream"))
                        },
                    )
                    SettingsActionRow(
                        label = "重置筛选偏好",
                        subtitle = "清除清单页筛选状态，不会删除商品",
                        onClick = viewModel::clearFilterPreferences,
                        isDestructive = true,
                    )
                }
            }

            SettingsSection(title = "关于") {
                SettingsActionRow(
                    label = "关于 BuyLater",
                    subtitle = "版本 ${BuildConfig.VERSION_NAME}",
                    onClick = onAboutClick,
                )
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
                TextButton(onClick = viewModel::confirmImport) { Text("确认覆盖") }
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
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
    val colorScheme = MaterialTheme.colorScheme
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
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isSelected) colorScheme.primary else colorScheme.surface)
                    .border(1.dp, if (isSelected) colorScheme.primary else colorScheme.outline, RoundedCornerShape(14.dp))
                    .clickable { onSelected(mode) }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    fontSize = 14.sp,
                    fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                    color = if (isSelected) colorScheme.onPrimary else colorScheme.onSurface,
                )
            }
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
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(CardCorner))
            .background(colorScheme.surface)
            .border(1.dp, colorScheme.outline, RoundedCornerShape(CardCorner))
            .clickable { onCheckedChange(!checked) }
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colorScheme.onSurface)
            Text(subtitle, fontSize = 12.sp, color = colorScheme.onSurfaceVariant, lineHeight = 17.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colorScheme.surface,
                checkedTrackColor = colorScheme.primary,
                uncheckedThumbColor = colorScheme.surface,
                uncheckedTrackColor = colorScheme.outline,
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
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(CardCorner))
            .background(colorScheme.surface)
            .border(1.dp, colorScheme.outline, RoundedCornerShape(CardCorner))
            .clickable(onClick = onClick)
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                label,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = if (isDestructive) colorScheme.error else colorScheme.onSurface,
            )
            Text(
                subtitle,
                fontSize = 12.sp,
                color = colorScheme.onSurfaceVariant,
                lineHeight = 17.sp,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}
