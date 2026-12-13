package com.buylater.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.buylater.core.design.AppBottomSheet
import com.buylater.core.design.Dimens
import com.buylater.core.design.animation.pressableClickable
import com.buylater.core.design.cardChrome
import com.buylater.core.theme.*
import com.buylater.core.util.formatFestivalDate
import com.buylater.core.util.localDateFromPickerMillis
import com.buylater.domain.model.ShoppingFestival
import com.buylater.ui.add.AppTextField
import com.buylater.ui.add.PrimaryButton
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FestivalManageSheet(
    festivals: List<ShoppingFestival>,
    onUpdateDate: (festivalId: String, date: String) -> Unit,
    onAddCustom: (name: String, date: String) -> Unit,
    onDelete: (festivalId: String) -> Unit,
    onResetPresets: () -> Unit,
    onDismiss: () -> Unit,
) {
    var editingFestival by remember { mutableStateOf<ShoppingFestival?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    AppBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "购物节日期",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = AppFg,
                    )
                    Text(
                        "调整大促日期或添加个人重要节点",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppFgSecondary,
                    )
                }
                TextButton(onClick = onResetPresets) {
                    Text("恢复内置默认", color = AppFgSecondary)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (festivals.isEmpty()) {
                    Text(
                        "当前没有启用的购物节，可点击下方添加或恢复内置默认。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppFgSecondary,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                } else {
                    festivals.forEach { festival ->
                        FestivalRow(
                            festival = festival,
                            onEditDate = { editingFestival = festival },
                            onDelete = { onDelete(festival.id) },
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            PrimaryButton(
                text = "+ 添加自定义购物节",
                onClick = { showAddDialog = true },
            )
            Spacer(Modifier.height(14.dp))
        }
    }

    editingFestival?.let { target ->
        val initialMillis = remember(target.id, target.date) {
            runCatching { LocalDate.parse(target.date) }.getOrNull()
                ?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
        }
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { editingFestival = null },
            confirmButton = {
                TextButton(
                    enabled = pickerState.selectedDateMillis != null,
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onUpdateDate(target.id, localDateFromPickerMillis(millis).toString())
                        }
                        editingFestival = null
                    },
                ) { Text("确定", color = AppAccentStrong) }
            },
            dismissButton = {
                TextButton(onClick = { editingFestival = null }) {
                    Text("取消", color = AppFgSecondary)
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showAddDialog) {
        AddCustomFestivalDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { name, date ->
                onAddCustom(name, date)
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun FestivalRow(
    festival: ShoppingFestival,
    onEditDate: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .cardChrome()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(Color(festival.color), CircleShape),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    festival.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = AppFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (festival.id.startsWith("custom_")) {
                    Text(
                        "自定义",
                        style = MaterialTheme.typography.labelSmall,
                        color = AppAccentStrong,
                    )
                }
            }
            Text(
                "${festival.date}（${formatFestivalDate(festival.date)}）",
                style = AppNumLabel,
                color = AppFgSecondary,
            )
        }
        TextButton(
            onClick = onEditDate,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        ) { Text("改日期", color = AppAccentStrong) }
        TextButton(
            onClick = onDelete,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        ) { Text("移除", color = AppFgSecondary) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddCustomFestivalDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, date: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var selectedDate by remember { mutableStateOf(LocalDate.now().plusDays(14)) }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("添加自定义购物节", color = AppFg) },
        modifier = Modifier.border(1.dp, AppBorder, RoundedCornerShape(CardCorner)),
        shape = RoundedCornerShape(CardCorner),
        containerColor = AppCardBg,
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = "如：黑五、生日、发薪日",
                    singleLine = true,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.TouchTarget)
                        .background(AppSubtleBg, RoundedCornerShape(SmallPillCorner))
                        .pressableClickable(onClick = { showDatePicker = true }, haptic = false)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("日期", style = MaterialTheme.typography.bodySmall, color = AppFgSecondary)
                    Text(
                        "${selectedDate}（${formatFestivalDate(selectedDate.toString())}）",
                        style = AppNumLabel,
                        color = AppFg,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.trim().isNotEmpty(),
                onClick = { onConfirm(name.trim(), selectedDate.toString()) },
            ) { Text("添加", color = AppAccentStrong) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消", color = AppFgSecondary) }
        },
    )

    if (showDatePicker) {
        val initialMillis = remember(selectedDate) {
            selectedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    enabled = pickerState.selectedDateMillis != null,
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            selectedDate = localDateFromPickerMillis(millis)
                        }
                        showDatePicker = false
                    },
                ) { Text("确定", color = AppAccentStrong) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("取消", color = AppFgSecondary) }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}
