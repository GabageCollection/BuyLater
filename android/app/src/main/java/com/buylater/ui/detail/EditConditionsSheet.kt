@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.buylater.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buylater.core.theme.AppAccentStrong
import com.buylater.core.theme.AppBorder
import com.buylater.core.theme.AppBorderSubtle
import com.buylater.core.theme.AppCardBg
import com.buylater.core.theme.AppFg
import com.buylater.core.theme.AppFgMuted
import com.buylater.core.theme.AppFgSecondary
import com.buylater.core.theme.PillCorner
import com.buylater.core.theme.SheetCorner
import com.buylater.domain.model.Product
import com.buylater.domain.model.ShoppingFestival
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeParseException

/**
 * 编辑购买条件表单（底部弹层）：当前价、目标价、购物节、提醒日期、备注。
 *
 * 输入组件风格与 AddProductSheet 保持一致；保存时由调用方
 * （ProductDetailViewModel.updateProduct）重算状态并持久化。
 */
@Composable
fun EditConditionsSheet(
    product: Product,
    festivals: List<ShoppingFestival>,
    onSave: (Product) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var currentPrice by remember { mutableStateOf(product.currentPrice?.toString() ?: "") }
    var targetPrice by remember { mutableStateOf(product.targetPrice?.toString() ?: "") }
    var currentPriceError by remember { mutableStateOf<String?>(null) }
    var targetPriceError by remember { mutableStateOf<String?>(null) }
    var selectedFestivalId by remember { mutableStateOf(product.festivalId) }
    var reminderDate by remember {
        mutableStateOf(
            product.reminderDate
                ?.let { LocalDate.ofInstant(it, ZoneId.systemDefault()).toString() }
                ?: "",
        )
    }
    var note by remember { mutableStateOf(product.note ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = product.reminderDate?.toEpochMilli(),
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = SheetCorner, topEnd = SheetCorner),
        dragHandle = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(AppBorderSubtle),
                )
            }
        },
        containerColor = AppCardBg,
        contentColor = AppFg,
        tonalElevation = 0.dp,
        scrimColor = AppFg.copy(alpha = 0.28f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .background(AppCardBg)
                .padding(horizontal = 24.dp)
                .padding(top = 12.dp, bottom = 32.dp),
        ) {
            Text(
                text = "编辑购买条件",
                style = MaterialTheme.typography.headlineMedium,
                color = AppFg,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "目标价、购物节或提醒日期，任选一个或都不选。",
                style = MaterialTheme.typography.bodyMedium,
                color = AppFgMuted,
            )

            Spacer(modifier = Modifier.height(24.dp))

            Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
                // ===== 价格 =====
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "价格",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = AppFg,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        EditField(
                            value = currentPrice,
                            onValueChange = { input ->
                                val validated = validatePriceInput(input)
                                currentPrice = validated ?: input
                                currentPriceError =
                                    if (validated == null && input.isNotBlank()) "只能输入数字，最多两位小数" else null
                            },
                            placeholder = "当前价格",
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Next,
                            ),
                            isError = currentPriceError != null,
                            errorText = currentPriceError,
                        )
                        EditField(
                            value = targetPrice,
                            onValueChange = { input ->
                                val validated = validatePriceInput(input)
                                targetPrice = validated ?: input
                                targetPriceError =
                                    if (validated == null && input.isNotBlank()) "只能输入数字，最多两位小数" else null
                            },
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

                // ===== 目标购物节 =====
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
                            EditPill(
                                selected = selected,
                                onClick = {
                                    selectedFestivalId = if (selected) null else festival.id
                                },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .background(Color(festival.color), CircleShape),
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

                // ===== 提醒日期 =====
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "提醒日期",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = AppFg,
                    )
                    EditField(
                        value = reminderDate,
                        onValueChange = {},
                        placeholder = "选择日期",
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
                    if (reminderDate.isNotBlank()) {
                        Text(
                            text = "清除日期",
                            fontSize = 13.sp,
                            color = AppFgSecondary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { reminderDate = "" }
                                .padding(vertical = 4.dp),
                        )
                    }
                }

                // ===== 备注 =====
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "备注",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = AppFg,
                    )
                    EditField(
                        value = note,
                        onValueChange = { note = it },
                        placeholder = "其他想记录的信息...",
                        singleLine = false,
                        minLines = 3,
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            EditSaveButton(
                text = "保存",
                enabled = currentPriceError == null && targetPriceError == null,
                onClick = {
                    val reminderInstant = reminderDate.takeIf { it.isNotBlank() }?.let {
                        try {
                            LocalDate.parse(it).atStartOfDay(ZoneId.systemDefault()).toInstant()
                        } catch (e: DateTimeParseException) {
                            null
                        }
                    }
                    onSave(
                        product.copy(
                            currentPrice = currentPrice.toDoubleOrNull(),
                            targetPrice = targetPrice.toDoubleOrNull(),
                            festivalId = selectedFestivalId,
                            reminderDate = reminderInstant,
                            note = note.trim().takeIf { it.isNotBlank() },
                        ),
                    )
                },
            )
        }
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val localDate = Instant.ofEpochMilli(millis)
                                .atZone(ZoneId.systemDefault())
                                .toLocalDate()
                            reminderDate = localDate.toString()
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

/** 校验价格输入字符串，返回合法的价格字符串；非法时返回 null。 */
private fun validatePriceInput(input: String): String? {
    if (input.isBlank()) return ""
    // 只允许数字和最多一个小数点，最多两位小数
    if (!input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) return null
    // 避免出现单独的 "."
    if (input == ".") return null
    return input
}

@Composable
private fun EditField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    isError: Boolean = false,
    errorText: String? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .clip(RoundedCornerShape(PillCorner))
                .background(AppCardBg)
                .border(1.dp, if (isError) AppAccentStrong else AppBorder, RoundedCornerShape(PillCorner))
                .padding(horizontal = 20.dp, vertical = 4.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            TextField(
                value = value,
                onValueChange = onValueChange,
                placeholder = {
                    Text(
                        placeholder,
                        fontSize = 16.sp,
                        color = AppFgMuted,
                    )
                },
                singleLine = singleLine,
                minLines = minLines,
                maxLines = maxLines,
                keyboardOptions = keyboardOptions,
                isError = isError,
                trailingIcon = trailingIcon,
                colors = TextFieldDefaults.colors(
                    unfocusedContainerColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                    errorIndicatorColor = Color.Transparent,
                ),
                textStyle = LocalTextStyle.current.copy(
                    fontSize = 16.sp,
                    color = AppFg,
                    lineHeight = 24.sp,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (isError && errorText != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = errorText,
                fontSize = 12.sp,
                color = AppAccentStrong,
                modifier = Modifier.padding(start = 4.dp),
            )
        }
    }
}

@Composable
private fun EditPill(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) AppFg else AppCardBg)
            .border(1.dp, if (selected) AppFg else AppBorder, RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        content = content,
    )
}

@Composable
private fun EditSaveButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val containerColor = if (enabled) AppFg else AppBorderSubtle
    val contentColor = if (enabled) AppCardBg else AppFgMuted

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(containerColor)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = contentColor,
        )
    }
}
