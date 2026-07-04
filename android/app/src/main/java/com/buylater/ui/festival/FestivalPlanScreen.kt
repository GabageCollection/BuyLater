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
import com.buylater.core.util.formatPrice
import com.buylater.core.util.getCategoryEmoji
import com.buylater.domain.model.FESTIVAL_EMOJI_OPTIONS
import com.buylater.ui.festival.components.ReviewStatItem
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private const val DAYS_IN_WEEK = 7
private val CardCornerRadius = CardCorner

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FestivalPlanScreen(viewModel: FestivalPlanViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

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
            FestivalGroupCard(group = group)
        }

        if (ended.isNotEmpty()) {
            item(key = "ended_header") {
                ExpandableSectionHeader(
                    title = "已结束 (${ended.size})",
                    modifier = Modifier.padding(vertical = 8.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ended.forEach { group ->
                            FestivalGroupCard(group = group)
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
                    onConfirm = { n, d, e, c ->
                        viewModel.addCustomFestival(n, d, e, c)
                        showAddDialog = false
                    },
                )
            }
        }
    }
}

@Composable
private fun ReviewStatsCard(stats: ReviewStats, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(CardCornerRadius))
            .border(1.dp, AppBorder, RoundedCornerShape(CardCornerRadius))
            .background(AppCardBg)
            .padding(18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        ReviewStatItem("已购", stats.purchasedCount.toString(), "暂无冲动购买", Modifier.weight(1f))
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
private fun FestivalGroupCard(group: FestivalGroup, modifier: Modifier = Modifier) {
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
                Text(group.festival.emoji, fontSize = 22.sp)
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
private fun AddFestivalDialog(onDismiss: () -> Unit, onConfirm: (String, String, String, Long) -> Unit) {
    var name by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var selectedEmoji by remember { mutableStateOf(FESTIVAL_EMOJI_OPTIONS.first()) }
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
                    onValueChange = { date = it },
                    label = { Text("日期 (yyyy-MM-dd)") },
                    placeholder = { Text("例如：2026-11-25") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Text("图标", fontSize = 13.sp, color = AppFgMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FESTIVAL_EMOJI_OPTIONS.forEach { (emoji, color) ->
                        val selected = selectedEmoji.first == emoji
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(
                                    if (selected) Color(color).copy(alpha = 0.2f) else AppSubtleBg,
                                    RoundedCornerShape(10.dp),
                                )
                                .border(
                                    1.dp,
                                    if (selected) Color(color) else AppBorder,
                                    RoundedCornerShape(10.dp),
                                )
                                .clickable { selectedEmoji = Pair(emoji, color) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(emoji, fontSize = 20.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isNotBlank() && date.isNotBlank()) {
                        onConfirm(name.trim(), date.trim(), selectedEmoji.first, selectedEmoji.second)
                    }
                },
                enabled = name.isNotBlank() && date.isNotBlank(),
            ) { Text("添加") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
