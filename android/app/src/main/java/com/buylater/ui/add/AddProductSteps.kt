@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.buylater.ui.add

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.theme.*
import com.buylater.domain.model.Priority
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.ShoppingFestival
import com.buylater.domain.model.ShoppingList
import com.buylater.ui.wishlist.parseColorHex

@Composable
internal fun StepName(
    name: String,
    onNameChange: (String) -> Unit,
    onNext: () -> Unit,
    onQuickSave: () -> Unit,
) {
    val canNext = name.isNotBlank()

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        StepTitle(
            title = "记下一个想法",
            subtitle = "先把它放在这里，不用现在决定。",
        )

        Spacer(modifier = Modifier.height(28.dp))

        ClaudeTextField(
            value = name,
            onValueChange = onNameChange,
            placeholder = "比如：游戏、数码产品、收藏品...",
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        )

        Spacer(modifier = Modifier.weight(1f))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PrimaryButton(
                text = "继续",
                onClick = onNext,
                enabled = canNext,
            )
            OutlinedButton(
                onClick = onQuickSave,
                enabled = canNext,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(ButtonCorner),
                border = androidx.compose.foundation.BorderStroke(1.dp, AppBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = AppFgSecondary,
                ),
            ) {
                Text("直接完成", fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
internal fun StepReason(
    reason: String,
    onReasonChange: (String) -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        StepTitle(
            title = "是什么让你想它？",
            subtitle = "这能帮你冷静后判断，是真的需要，还是一时冲动。",
        )

        Spacer(modifier = Modifier.height(28.dp))

        ClaudeTextField(
            value = reason,
            onValueChange = onReasonChange,
            placeholder = "比如：旧键盘坏了、被朋友种草、想等降价...",
            singleLine = false,
            minLines = 4,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        )

        Spacer(modifier = Modifier.weight(1f))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PrimaryButton(
                text = "继续",
                onClick = onNext,
                enabled = true,
            )
            OutlinedButton(
                onClick = onSkip,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(ButtonCorner),
                border = androidx.compose.foundation.BorderStroke(1.dp, AppBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = AppFgSecondary,
                ),
            ) {
                Text("跳过", fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
internal fun StepCondition(
    currentPrice: String,
    targetPrice: String,
    currentPriceError: String?,
    targetPriceError: String?,
    reminderDate: String,
    selectedFestivalId: String?,
    festivals: List<ShoppingFestival>,
    onCurrentPriceChange: (String) -> Unit,
    onTargetPriceChange: (String) -> Unit,
    onReminderDateChange: (String) -> Unit,
    onFestivalChange: (String?) -> Unit,
    onNext: () -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        StepTitle(
            title = "达到什么条件时，它才值得买？",
            subtitle = "目标价、购物节或提醒日期，任选一个或都不选。",
        )

        Spacer(modifier = Modifier.height(28.dp))

        Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "价格",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = AppFg,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ClaudeTextField(
                        value = currentPrice,
                        onValueChange = onCurrentPriceChange,
                        placeholder = "当前价格",
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next,
                        ),
                        isError = currentPriceError != null,
                        errorText = currentPriceError,
                    )
                    ClaudeTextField(
                        value = targetPrice,
                        onValueChange = onTargetPriceChange,
                        placeholder = "目标价格",
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next,
                        ),
                        isError = targetPriceError != null,
                        errorText = targetPriceError,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "目标购物节",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = AppFg,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    festivals.forEach { festival ->
                        val selected = selectedFestivalId == festival.id
                        SelectablePill(
                            selected = selected,
                            onClick = { onFestivalChange(if (selected) null else festival.id) },
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(Color(festival.color), CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = festival.name,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                                color = if (selected) AppCardBg else AppFg,
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "提醒日期",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = AppFg,
                )
                ClaudeTextField(
                    value = reminderDate,
                    onValueChange = {},
                    placeholder = "选择日期",
                    readOnly = true,
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = "选择日期",
                            tint = AppFgMuted,
                            modifier = Modifier.clickable { showDatePicker = true },
                        )
                    },
                    modifier = Modifier.clickable { showDatePicker = true },
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        PrimaryButton(
            text = "继续",
            onClick = onNext,
        )
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            // selectedDateMillis 是 UTC 零点毫秒，必须用 UTC 解读，否则负时区少一天
                            val instant = java.time.Instant.ofEpochMilli(millis)
                            val localDate = instant.atZone(java.time.ZoneOffset.UTC).toLocalDate()
                            onReminderDateChange(localDate.toString())
                        }
                        showDatePicker = false
                    }
                ) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("取消") }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
internal fun StepOptions(
    state: AddProductUiState,
    onCategoryChange: (ProductCategory) -> Unit,
    onCustomCategoryChange: (String) -> Unit,
    onPriorityChange: (Priority) -> Unit,
    onCoolingDaysChange: (Int?) -> Unit,
    onTagsChange: (String) -> Unit,
    onSeriesNameChange: (String) -> Unit,
    onPlatformChange: (String) -> Unit,
    onUrlChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onToggleList: (String) -> Unit,
    onSave: () -> Unit,
    isSaving: Boolean,
) {
    var showCustomCategory by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        StepTitle(
            title = "还想补充什么？",
            subtitle = "这些都是可选的，可以直接完成。",
        )

        Spacer(modifier = Modifier.height(24.dp))

        Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "商品类型",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = AppFg,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ProductCategory.entries.take(8).forEach { category ->
                        val selected = state.category == category
                        SelectablePill(
                            selected = selected,
                            onClick = { onCategoryChange(category) },
                        ) {
                            Text(
                                text = category.displayName,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                                color = if (selected) AppCardBg else AppFg,
                            )
                        }
                    }
                }
                if (!showCustomCategory && state.customCategory.isBlank()) {
                    Text(
                        "+ 自定义类型",
                        fontSize = 13.sp,
                        color = AppFgSecondary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showCustomCategory = true }
                            .padding(vertical = 4.dp),
                    )
                }
                if (showCustomCategory || state.customCategory.isNotBlank()) {
                    ClaudeTextField(
                        value = state.customCategory,
                        onValueChange = onCustomCategoryChange,
                        placeholder = "自定义类型",
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "优先级",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = AppFg,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Priority.entries.forEach { priority ->
                        val selected = state.priority == priority
                        SelectablePill(
                            selected = selected,
                            onClick = { onPriorityChange(priority) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = priority.displayName,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                                color = if (selected) AppCardBg else AppFg,
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "冷静期",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = AppFg,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val coolingOptions = listOf(null, 3, 7, 14, 30)
                    coolingOptions.forEach { days ->
                        val selected = state.coolingDays == days
                        val label = if (days == null) "不设置" else "${days}天"
                        SelectablePill(
                            selected = selected,
                            onClick = { onCoolingDaysChange(days) },
                        ) {
                            Text(
                                text = label,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                                color = if (selected) AppCardBg else AppFg,
                            )
                        }
                    }
                }
            }

            if (state.availableLists.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "加入清单",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = AppFg,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        state.availableLists.forEach { list ->
                            val selected = list.id in state.selectedListIds
                            val listColor = parseColorHex(list.colorHex)
                            SelectablePill(
                                selected = selected,
                                onClick = { onToggleList(list.id) },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .background(listColor, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = list.name,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                                    color = if (selected) AppCardBg else AppFg,
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "标签",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = AppFg,
                )
                ClaudeTextField(
                    value = state.tags,
                    onValueChange = onTagsChange,
                    placeholder = "用逗号分隔，如：游戏, Steam, 限定版",
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "系列名称",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = AppFg,
                )
                ClaudeTextField(
                    value = state.seriesName,
                    onValueChange = onSeriesNameChange,
                    placeholder = "如：塞尔达系列、Apple 生态",
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "购买平台",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = AppFg,
                )
                ClaudeTextField(
                    value = state.platform,
                    onValueChange = onPlatformChange,
                    placeholder = "如：淘宝、京东、Steam",
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "商品链接",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = AppFg,
                )
                ClaudeTextField(
                    value = state.url,
                    onValueChange = onUrlChange,
                    placeholder = "https://...",
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "备注",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = AppFg,
                )
                ClaudeTextField(
                    value = state.note,
                    onValueChange = onNoteChange,
                    placeholder = "其他想记录的信息...",
                    singleLine = false,
                    minLines = 3,
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        if (state.saveError != null) {
            Text(
                text = state.saveError,
                fontSize = 13.sp,
                color = AppAccentStrong,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }

        PrimaryButton(
            text = if (isSaving) "保存中..." else "完成",
            onClick = onSave,
            enabled = !isSaving,
        )
    }
}

