@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.buylater.ui.shared.form

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Surface
import androidx.compose.foundation.shape.RoundedCornerShape
import com.buylater.core.theme.AppCardBg
import com.buylater.core.theme.AppBorder
import com.buylater.core.theme.PillCorner
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.KeyboardType
import com.buylater.core.design.Dimens
import com.buylater.core.design.ProductCategoryIcon
import com.buylater.core.design.SelectablePill
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.design.animation.pressableClickable
import com.buylater.core.design.parseColorHex
import com.buylater.core.theme.AppAccentStrong
import com.buylater.core.theme.AppFg
import com.buylater.core.theme.AppFgMuted
import com.buylater.core.theme.AppFgSecondary
import com.buylater.core.theme.AppShapes
import com.buylater.core.theme.AppNumValue
import com.buylater.core.util.formatFestivalDate
import com.buylater.core.util.localDateFromPickerMillis
import com.buylater.domain.model.Priority
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.ShoppingFestival
import com.buylater.domain.model.ShoppingList
import com.buylater.ui.add.AppTextField
import com.buylater.ui.add.FieldBlock

/**
 * 价格字段（当前价格 / 目标价格），输入校验由调用方负责（见 core/util 的 validatePriceInput）。
 *
 * 两个字段总是一起出现（顺序：当前价 → 目标价）：同时给出才能算出"是否已到目标价"。
 * 不要再给本组件加"只显示一半"的开关（添加流程用的是 `AddProductSteps.kt` 里的单个"目标价格"字段）。
 */
@Composable
fun PriceFieldsBlock(
    currentPrice: String,
    targetPrice: String,
    currentPriceError: String?,
    targetPriceError: String?,
    onCurrentPriceChange: (String) -> Unit,
    onTargetPriceChange: (String) -> Unit,
) {
    FieldBlock("价格") {
        BoxWithConstraints {
            val stacked = maxWidth < 300.dp || LocalDensity.current.fontScale > 1.3f
            val fields: @Composable (Modifier) -> Unit = { fieldModifier ->
                PriceInputField("当前价格", currentPrice, currentPriceError, onCurrentPriceChange, fieldModifier)
                PriceInputField("目标价格", targetPrice, targetPriceError, onTargetPriceChange, fieldModifier)
            }
            if (stacked) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { fields(Modifier) }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { fields(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun PriceInputField(
    label: String,
    value: String,
    error: String?,
    onValueChange: (String) -> Unit,
    modifier: Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = AppFgSecondary)
        AppTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = "未填写",
            textStyle = AppNumValue,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Next,
            ),
            isError = error != null,
            errorText = error,
        )
    }
}

/** 目标购物节 pill 组，标签为"名称 · M月d日" */
@Composable
fun FestivalPillsBlock(
    selectedFestivalId: String?,
    festivals: List<ShoppingFestival>,
    onFestivalChange: (String?) -> Unit,
) {
    FieldBlock("目标购物节") {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            festivals.forEach { festival ->
                val selected = selectedFestivalId == festival.id
                SelectablePill(
                    label = "${festival.name} · ${formatFestivalDate(festival.date)}",
                    selected = selected,
                    onClick = { onFestivalChange(if (selected) null else festival.id) },
                    leadingDotColor = Color(festival.color),
                    variant = com.buylater.core.design.SelectablePillVariant.OUTLINED,
                )
            }
        }
    }
}

/**
 * 提醒日期字段：只读输入框 + 日期选择对话框（UTC 解读只此一份实现），
 * 值为 ISO 日期字符串（yyyy-MM-dd）。
 */
@Composable
fun ReminderDateField(
    reminderDate: String,
    onReminderDateChange: (String) -> Unit,
    showClear: Boolean = true,
    initialSelectedDateMillis: Long? = null,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialSelectedDateMillis)
    androidx.compose.runtime.LaunchedEffect(reminderDate) {
        datePickerState.selectedDateMillis = reminderDate.takeIf { it.isNotBlank() }?.let {
            runCatching { java.time.LocalDate.parse(it).toEpochDay() * 86_400_000L }.getOrNull()
        }
    }

    FieldBlock("提醒日期") {
        Surface(
            onClick = { showDatePicker = true },
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
            shape = RoundedCornerShape(PillCorner),
            color = AppCardBg,
            border = androidx.compose.foundation.BorderStroke(1.dp, AppBorder),
        ) {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(reminderDate.ifBlank { "选择日期" }, style = AppNumValue,
                    color = if (reminderDate.isBlank()) AppFgMuted else AppFg,
                    modifier = Modifier.weight(1f))
                Icon(Icons.Default.CalendarMonth, contentDescription = "选择日期", tint = AppFgMuted)
            }
        }
        if (showClear) {
            AnimatedVisibility(
                visible = reminderDate.isNotBlank(),
                enter = fadeIn(AnimationTokens.fadeIn()),
                exit = fadeOut(AnimationTokens.tweenStandard()),
            ) {
                Text(
                    text = "清除日期",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppFgSecondary,
                    modifier = Modifier
                        .clip(AppShapes.extraSmall)
                        .pressableClickable(onClick = { onReminderDateChange("") }, haptic = false)
                        .padding(horizontal = 4.dp)
                        // 文字只有 20dp 高，撑到 Dimens.TouchTarget 才点得中（文字居中，视觉位置不变）
                        .heightIn(min = Dimens.TouchTarget)
                        .wrapContentHeight(Alignment.CenterVertically),
                )
            }
        }
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            onReminderDateChange(localDateFromPickerMillis(millis).toString())
                        }
                        showDatePicker = false
                    },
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

/**
 * 商品类型字段：枚举 pill 组 + 可选自定义类型输入。
 *
 * @param selectedCategoryId 当前选中的类型 id（枚举 id 或自定义 id）
 * @param extraCategoryPills 枚举之外的附加 pill（id 到显示名），如编辑已有商品的自定义类型
 * @param allowCustomInput 是否提供"自定义类型"输入（添加流程开启，编辑弹窗关闭）
 */
@Composable
fun CategoryFieldBlock(
    selectedCategoryId: String,
    onCategorySelect: (String) -> Unit,
    categories: List<ProductCategory> = ProductCategory.entries,
    extraCategoryPills: List<Pair<String, String>> = emptyList(),
    customCategoryName: String = "",
    onCustomCategoryChange: (String) -> Unit = {},
    allowCustomInput: Boolean = false,
) {
    var showCustomInput by remember {
        mutableStateOf(selectedCategoryId.startsWith("custom_") || customCategoryName.isNotBlank())
    }

    FieldBlock("商品类型") {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            categories.forEach { category ->
                val selected = selectedCategoryId == category.id && !showCustomInput && customCategoryName.isBlank()
                SelectablePill(
                    label = category.displayName,
                    selected = selected,
                    onClick = {
                        showCustomInput = false
                        onCategorySelect(category.id)
                    },
                    leadingContent = {
                        ProductCategoryIcon(
                            categoryId = category.id,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                )
            }
            extraCategoryPills.forEach { (id, name) ->
                SelectablePill(
                    label = name,
                    selected = selectedCategoryId == id && !showCustomInput,
                    onClick = {
                        showCustomInput = false
                        onCategorySelect(id)
                    },
                )
            }
            if (allowCustomInput) {
                if (!showCustomInput && customCategoryName.isBlank()) {
                    SelectablePill(
                        label = "+ 自定义类型",
                        selected = false,
                        onClick = { showCustomInput = true },
                    )
                } else {
                    AppTextField(
                        value = customCategoryName,
                        onValueChange = {
                            showCustomInput = true
                            onCustomCategoryChange(it)
                        },
                        placeholder = "自定义类型",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** 优先级 pill 组（高优先级 / 想要 / 只是看看，等宽平铺） */
@Composable
fun PriorityFieldBlock(
    priority: Priority,
    onPriorityChange: (Priority) -> Unit,
) {
    FieldBlock("优先级") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Priority.entries.forEach { entry ->
                val selected = priority == entry
                SelectablePill(
                    label = entry.displayName,
                    selected = selected,
                    onClick = { onPriorityChange(entry) },
                )
            }
        }
    }
}

/** 冷静期 pill 组（不设置 / 3 / 7 / 14 / 30 天） */
@Composable
fun CoolingPeriodFieldBlock(
    coolingDays: Int?,
    onCoolingDaysChange: (Int?) -> Unit,
) {
    FieldBlock("冷静期") {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val coolingOptions = listOf(null, 3, 7, 14, 30)
            coolingOptions.forEach { days ->
                val selected = coolingDays == days
                val label = if (days == null) "不设置" else "${days}天"
                SelectablePill(
                    label = label,
                    selected = selected,
                    onClick = { onCoolingDaysChange(days) },
                )
            }
        }
    }
}

/** 加入清单 pill 组（单选，带清单颜色圆点） */
@Composable
fun ListSelectionFieldBlock(
    lists: List<ShoppingList>,
    selectedListId: String?,
    onSelectList: (String) -> Unit,
    onCreateList: (() -> Unit)? = null,
    isCreating: Boolean = false,
    createError: String? = null,
) {
    FieldBlock("加入清单") {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            lists.forEach { list ->
                val selected = list.id == selectedListId
                SelectablePill(
                    label = list.name,
                    selected = selected,
                    onClick = { onSelectList(list.id) },
                )
            }
            if (onCreateList != null) {
                SelectablePill(
                    label = if (isCreating) "创建中..." else "+ 新建清单",
                    selected = false,
                    onClick = onCreateList,
                )
            }
            if (createError != null) {
                Text(createError, style = MaterialTheme.typography.bodySmall, color = AppAccentStrong)
            }
        }
    }
}

/**
 * "更多字段"内容（标签 / 系列名称 / 购买平台 / 商品链接 / 备注），
 * 供添加流程的折叠区与编辑弹窗直接平铺复用；标签、系列名称仅添加流程展示。
 */
@Composable
fun MoreFieldsBlocks(
    tags: String,
    onTagsChange: (String) -> Unit,
    seriesName: String,
    onSeriesNameChange: (String) -> Unit,
    platform: String,
    onPlatformChange: (String) -> Unit,
    url: String,
    onUrlChange: (String) -> Unit,
    note: String,
    onNoteChange: (String) -> Unit,
    showTagsAndSeries: Boolean = true,
    urlError: String? = null,
) {
    if (showTagsAndSeries) {
        FieldBlock("标签") {
            AppTextField(
                value = tags,
                onValueChange = onTagsChange,
                placeholder = "用逗号分隔，如：游戏, Steam, 限定版",
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        FieldBlock("系列名称") {
            AppTextField(
                value = seriesName,
                onValueChange = onSeriesNameChange,
                placeholder = "如：塞尔达系列、Apple 生态",
            )
        }

        Spacer(modifier = Modifier.height(22.dp))
    }

    FieldBlock("购买平台") {
        AppTextField(
            value = platform,
            onValueChange = onPlatformChange,
            placeholder = "如：淘宝、京东、Steam",
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        )
    }

    Spacer(modifier = Modifier.height(22.dp))

    FieldBlock("商品链接") {
        AppTextField(
            value = url,
            isError = urlError != null, errorText = urlError,
            onValueChange = onUrlChange,
            placeholder = "https://...",
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        )
    }

    Spacer(modifier = Modifier.height(22.dp))

    FieldBlock("备注") {
        AppTextField(
            value = note,
            onValueChange = onNoteChange,
            placeholder = "其他想记录的信息...",
            singleLine = false,
            minLines = 3,
        )
    }
}
