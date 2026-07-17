package com.buylater.ui.festival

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
import com.buylater.ui.festival.components.ReviewStatItem
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

private const val DAYS_IN_WEEK = 7
private val CardCornerRadius = CardCorner

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FestivalPlanScreen(viewModel: FestivalPlanViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var editingFestival by remember { mutableStateOf<ShoppingFestival?>(null) }
    var deletingFestival by remember { mutableStateOf<ShoppingFestival?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AppWarmBg),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 32.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(key = "title") {
            Column {
                Text(
                    "信息汇总",
                    style = MaterialTheme.typography.displaySmall,
                    color = AppFg,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "购物节时间线与决策复盘",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppFgMuted,
                )
            }
        }

        item(key = "review_stats") {
            ReviewStatsCard(stats = uiState.reviewStats)
        }

        item(key = "upcoming_header") {
            Text(
                text = "购物节时间线",
                style = MaterialTheme.typography.titleMedium,
                color = AppFg,
            )
        }

        val upcoming = uiState.festivalGroups.filter { !it.hasEnded }
        val ended = uiState.festivalGroups.filter { it.hasEnded }

        if (upcoming.isEmpty() && ended.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    icon = "📅",
                    message = "暂无购物节数据\n添加自定义购物节或关联商品后会在这里显示",
                )
            }
        }

        items(upcoming, key = { it.festival.id }) { group ->
            FestivalGroupCard(
                group = group,
                onEditDate = { editingFestival = it },
                onDelete = { deletingFestival = it },
            )
        }

        if (ended.isNotEmpty()) {
            item(key = "ended_header") {
                ExpandableSectionHeader(
                    title = "已结束 (${ended.size})",
                    modifier = Modifier.padding(vertical = 8.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ended.forEach { group ->
                            FestivalGroupCard(
                                group = group,
                                onEditDate = { editingFestival = it },
                                onDelete = { deletingFestival = it },
                            )
                        }
                    }
                }
            }
        }

        item(key = "add_button") {
            var showAddDialog by rememberSaveable { mutableStateOf(false) }
            OutlinedButton(
                onClick = { showAddDialog = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = AppFgSecondary,
                ),
                border = androidx.compose.foundation.BorderStroke(1.dp, AppBorder),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("添加自定义购物节", color = AppFgSecondary)
            }
            if (showAddDialog) {
                AddFestivalDialog(
                    onDismiss = { showAddDialog = false },
                    onConfirm = { n, d, c ->
                        viewModel.addCustomFestival(n, d, c)
                        showAddDialog = false
                    },
                )
            }
        }
    }

    editingFestival?.let { festival ->
        FestivalDatePickerDialog(
            onDismiss = { editingFestival = null },
            onConfirm = { date ->
                viewModel.updateFestivalDate(festival.id, date)
                editingFestival = null
            },
        )
    }

    deletingFestival?.let { festival ->
        AlertDialog(
            onDismissRequest = { deletingFestival = null },
            title = { Text("删除购物节") },
            text = { Text("确定删除「${festival.name}」吗？删除后不再出现在时间线中。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteFestival(festival.id)
                        deletingFestival = null
                    },
                ) { Text("删除", color = AppAccent) }
            },
            dismissButton = {
                TextButton(onClick = { deletingFestival = null }) { Text("取消") }
            },
        )
    }
}

@Composable
private fun ReviewStatsCard(stats: ReviewStats, modifier: Modifier = Modifier) {
    val purchasedSubtext = if (stats.purchasedCount == 0) "暂无冲动购买" else "冲动购买 ${stats.purchasedCount} 件"
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(CardCornerRadius))
            .border(1.dp, AppBorder, RoundedCornerShape(CardCornerRadius))
            .background(AppCardBg)
            .padding(18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        ReviewStatItem("已购", stats.purchasedCount.toString(), purchasedSubtext, Modifier.weight(1f))
        ReviewStatItem("放弃", stats.abandonedCount.toString(), "省下 ¥${formatPrice(stats.abandonedTotalSaved)}", Modifier.weight(1f))
        ReviewStatItem("达目标价", stats.priceReachedCount.toString(), "推荐关注", Modifier.weight(1f))
    }
}

@Composable
private fun ExpandableSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = AnimationTokens.tweenFast(),
        label = "expandRotation",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { expanded = !expanded }
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                fontSize = 14.sp,
                color = AppFgMuted,
            )
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = AppFgMuted,
                modifier = Modifier
                    .size(18.dp)
                    .rotate(rotation),
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(AnimationTokens.tweenEmphasized()) + fadeIn(AnimationTokens.fadeIn()),
            exit = shrinkVertically(AnimationTokens.tweenStandard()) + fadeOut(AnimationTokens.tweenStandard()),
        ) {
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FestivalGroupCard(
    group: FestivalGroup,
    onEditDate: (ShoppingFestival) -> Unit,
    onDelete: (ShoppingFestival) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable { mutableStateOf(!group.hasEnded && group.stats.itemCount > 0) }
    val daysLabel = when (group.daysUntil) {
        0 -> "今天"
        1 -> "明天"
        else -> "还有 ${group.daysUntil} 天"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(CardCornerRadius))
            .border(1.dp, AppBorder, RoundedCornerShape(CardCornerRadius))
            .background(AppCardBg)
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(AppSubtleBg, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = group.festival.name.take(1),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(group.festival.color),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    group.festival.name,
                    fontWeight = FontWeight.Medium,
                    fontSize = 16.sp,
                    color = AppFg,
                )
                Text(
                    if (group.stats.itemCount == 0) "暂无商品" else "${group.stats.itemCount} 件商品 · 目标 ¥${formatPrice(group.stats.targetTotal)}",
                    fontSize = 13.sp,
                    color = AppFgMuted,
                )
            }
            Box(
                modifier = Modifier
                    .background(AppSubtleBg, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text(
                    daysLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (group.daysUntil <= 3) AppAccent else AppFgSecondary,
                )
            }
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "修改日期",
                tint = AppFgMuted,
                modifier = Modifier
                    .size(18.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .clickable { onEditDate(group.festival) },
            )
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "删除购物节",
                tint = AppFgMuted,
                modifier = Modifier
                    .size(18.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .clickable { onDelete(group.festival) },
            )
            val rotation by animateFloatAsState(
                targetValue = if (expanded) 180f else 0f,
                animationSpec = AnimationTokens.tweenFast(),
                label = "expandRotation",
            )
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = if (expanded) "折叠" else "展开",
                tint = AppFgMuted,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(rotation),
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(AnimationTokens.tweenEmphasized()) + fadeIn(AnimationTokens.fadeIn()),
            exit = shrinkVertically(AnimationTokens.tweenStandard()) + fadeOut(AnimationTokens.tweenStandard()),
        ) {
            Column(modifier = Modifier.padding(top = 14.dp)) {
                if (group.stats.itemCount > 0 && group.stats.targetTotal > 0) {
                    BudgetBar(
                        percentage = minOf(100, ((group.stats.currentTotal / maxOf(1.0, group.stats.targetTotal)) * 100).toInt()),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            "当前 ¥${formatPrice(group.stats.currentTotal)}",
                            fontSize = 12.sp,
                            color = AppFgSecondary,
                        )
                        Text(
                            "目标 ¥${formatPrice(group.stats.targetTotal)}",
                            fontSize = 12.sp,
                            color = AppFgMuted,
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
                group.stats.products.forEach { p ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatusChip(status = p.status)
                        Text(
                            "${getCategoryEmoji(p.categoryId)} ${p.title}",
                            fontSize = 14.sp,
                            color = AppFg,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (p.currentPrice != null) {
                            Text(
                                "¥${formatPrice(p.currentPrice)}",
                                fontSize = 12.sp,
                                color = AppFgMuted,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddFestivalDialog(onDismiss: () -> Unit, onConfirm: (String, String, Long) -> Unit) {
    var name by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf(FESTIVAL_COLOR_OPTIONS.first()) }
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
private fun FestivalDatePickerDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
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
