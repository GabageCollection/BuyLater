package com.buylater.ui.settings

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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.BuildConfig
import com.buylater.core.theme.*
import com.buylater.data.local.SettingsPreferences

/**
 * 设置页：主题、通知、数据管理、关于入口。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onAboutClick: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "设置",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppFg,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回",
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
                    onCheckedChange = viewModel::setNotificationsEnabled,
                )
            }

            SettingsSection(title = "数据") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsActionRow(
                        label = "导出备份",
                        subtitle = "将商品和清单导出为 JSON 文件",
                        onClick = { /* TODO: 通过 ActivityResultLauncher 实现 */ },
                    )
                    SettingsActionRow(
                        label = "从备份恢复",
                        subtitle = "选择 JSON 文件恢复数据",
                        onClick = { /* TODO: 通过 ActivityResultLauncher 实现 */ },
                    )
                    SettingsActionRow(
                        label = "重置筛选偏好",
                        subtitle = "清除清单页筛选状态，不会删除商品",
                        onClick = viewModel::clearPreferences,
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
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isSelected) AppFg else AppCardBg)
                    .border(1.dp, if (isSelected) AppFg else AppBorder, RoundedCornerShape(14.dp))
                    .clickable { onSelected(mode) }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    fontSize = 14.sp,
                    fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                    color = if (isSelected) AppCardBg else AppFg,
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
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(CardCorner))
            .background(AppCardBg)
            .border(1.dp, AppBorder, RoundedCornerShape(CardCorner))
            .clickable { onCheckedChange(!checked) }
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = AppFg)
            Text(subtitle, fontSize = 12.sp, color = AppFgMuted, lineHeight = 17.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = AppCardBg,
                checkedTrackColor = AppFg,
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
            .clip(RoundedCornerShape(CardCorner))
            .background(AppCardBg)
            .border(1.dp, AppBorder, RoundedCornerShape(CardCorner))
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
                color = if (isDestructive) AppAccentStrong else AppFg,
            )
            Text(
                subtitle,
                fontSize = 12.sp,
                color = AppFgMuted,
                lineHeight = 17.sp,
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
