@file:OptIn(ExperimentalMaterial3Api::class)

package com.buylater.ui.festival.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.core.design.BudgetBar
import com.buylater.core.design.EmptyState
import com.buylater.core.design.StatusChip
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.theme.*
import com.buylater.core.util.getCategoryEmoji
import com.buylater.core.util.formatPrice
import com.buylater.domain.model.FESTIVAL_COLOR_OPTIONS
import com.buylater.domain.model.ShoppingFestival
import com.buylater.ui.festival.components.MonthlyReviewCard
import com.buylater.ui.festival.components.ReviewStatsCard
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

@Composable
internal fun AddFestivalDialog(onDismiss: () -> Unit, onConfirm: (String, String, Long) -> Unit) {
    var name by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var selectedColor by remember { mutableLongStateOf(FESTIVAL_COLOR_OPTIONS.first()) }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("添加购物节") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("名称") },
                    placeholder = { Text("例如：黑五、会员日") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = date,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("日期") },
                    placeholder = { Text("点击选择日期") },
                    modifier = Modifier.fillMaxWidth().clickable { showDatePicker = true },
                    singleLine = true,
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = "选择日期",
                            modifier = Modifier.clickable { showDatePicker = true },
                        )
                    },
                )
                Text("颜色", fontSize = 13.sp, color = AppFgMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FESTIVAL_COLOR_OPTIONS.forEach { color ->
                        val selected = selectedColor == color
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(
                                    Color(color),
                                    RoundedCornerShape(10.dp),
                                )
                                .border(
                                    2.dp,
                                    if (selected) AppFg else Color.Transparent,
                                    RoundedCornerShape(10.dp),
                                )
                                .clickable { selectedColor = color },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isNotBlank() && date.isNotBlank()) {
                        onConfirm(name.trim(), date.trim(), selectedColor)
                    }
                },
                enabled = name.isNotBlank() && date.isNotBlank(),
            ) { Text("添加") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )

    if (showDatePicker) {
        FestivalDatePickerDialog(
            onDismiss = { showDatePicker = false },
            onConfirm = { picked ->
                date = picked
                showDatePicker = false
            },
        )
    }
}

/**
 * 共用的日期选择对话框。
 * selectedDateMillis 是 UTC 零点毫秒，必须用 [ZoneOffset.UTC] 转 LocalDate，
 * 用 systemDefault 在 UTC 负时区会少一天。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FestivalDatePickerDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    val datePickerState = rememberDatePickerState()
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = datePickerState.selectedDateMillis
                    if (millis != null) {
                        val localDate = Instant.ofEpochMilli(millis)
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate()
                        onConfirm(localDate.toString())
                    } else {
                        onDismiss()
                    }
                }
            ) { Text("确定") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    ) {
        DatePicker(state = datePickerState)
    }
}
