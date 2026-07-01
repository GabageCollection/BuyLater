package com.buylater.ui.festival

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.theme.*
import com.buylater.core.design.BudgetBar
import com.buylater.core.design.EmptyState
import com.buylater.core.design.StatusChip
import com.buylater.core.util.formatPrice
import com.buylater.domain.model.FESTIVAL_EMOJI_OPTIONS
import com.buylater.ui.festival.components.ReviewStatItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FestivalPlanScreen(viewModel: FestivalPlanViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            "信息汇总",
            style = MaterialTheme.typography.displayLarge,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )

        // ===== 决策复盘概览卡片 =====
        val stats = uiState.reviewStats
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            ReviewStatItem("已购", stats.purchasedCount.toString(), "${String.format("%.0f", stats.purchasedTotal)}元", Modifier.weight(1f))
            ReviewStatItem("放弃", stats.abandonedCount.toString(), "省${String.format("%.0f", stats.abandonedTotalSaved)}元", Modifier.weight(1f))
            ReviewStatItem("达目标价", stats.priceReachedCount.toString(), "推荐购买", Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(40.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                .padding(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FestivalViewMode.entries.forEach { mode ->
                val selected = uiState.viewMode == mode
                val label = when (mode) {
                    FestivalViewMode.FESTIVAL -> "按购物节"
                    FestivalViewMode.CATEGORY -> "按类型"
                    FestivalViewMode.STATUS -> "按状态"
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .then(
                            if (selected) {
                                Modifier
                                    .shadow(2.dp, RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                            } else {
                                Modifier
                            }
                        )
                        .clickable { viewModel.setViewMode(mode) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, fontSize = 14.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) MaterialTheme.colorScheme.primary else BuyLaterMuted)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        when (uiState.viewMode) {
            FestivalViewMode.FESTIVAL -> FestivalGroupList(uiState.festivalGroups, viewModel::addCustomFestival)
            FestivalViewMode.CATEGORY -> CategoryGroupList(uiState.categoryGroups)
            FestivalViewMode.STATUS -> StatusGroupList(uiState.statusGroups)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FestivalGroupList(
    groups: List<FestivalGroup>,
    onAdd: (String, String, String, Long) -> Unit,
) {
    if (groups.isEmpty()) {
        EmptyState(icon = "📅", message = "暂无购物节", modifier = Modifier.fillMaxSize())
        return
    }
    LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 80.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(groups, key = { it.festival.id }) { group ->
            var expanded by rememberSaveable { mutableStateOf(false) }
            Card(
                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, BuyLaterCardBorder), elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expanded = !expanded },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(group.festival.emoji, fontSize = 28.sp)
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(group.festival.name, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = BuyLaterFg)
                            }
                            Text(if (group.stats.itemCount == 0) "暂无商品" else "${group.stats.itemCount} 件商品 · 目标 ¥${formatPrice(group.stats.targetTotal)}", fontSize = 13.sp, color = BuyLaterMuted)
                        }
                        Box(modifier = Modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), RoundedCornerShape(18.dp)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                            Text(if (group.daysUntil == 0) "今天" else "还有 ${group.daysUntil} 天", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.primary)
                        }
                        val rotation by animateFloatAsState(
                            targetValue = if (expanded) 90f else 0f,
                            animationSpec = AnimationTokens.tweenEmphasized(),
                            label = "expandRotation",
                        )
                        Text(
                            "▸",
                            fontSize = 14.sp,
                            color = BuyLaterMuted,
                            modifier = Modifier.graphicsLayer { rotationZ = rotation },
                        )
                    }
                    AnimatedVisibility(
                        visible = expanded,
                        enter = expandVertically(
                            animationSpec = tween(AnimationTokens.DurationSlow, easing = AnimationTokens.EasingEmphasized),
                        ) + fadeIn(tween(AnimationTokens.DurationNormal)),
                        exit = shrinkVertically(
                            animationSpec = tween(AnimationTokens.DurationNormal, easing = FastOutLinearInEasing),
                        ) + fadeOut(tween(AnimationTokens.DurationFast)),
                    ) {
                        Column(modifier = Modifier.padding(top = 12.dp)) {
                            if (group.stats.itemCount > 0 && group.stats.targetTotal > 0) {
                                BudgetBar(percentage = minOf(100, ((group.stats.currentTotal / maxOf(1.0, group.stats.targetTotal)) * 100).toInt()))
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("当前 ¥${formatPrice(group.stats.currentTotal)} → 目标 ¥${formatPrice(group.stats.targetTotal)}", fontSize = 11.sp, color = BuyLaterMuted)
                            }
                            group.stats.products.forEach { p ->
                                Text("${com.buylater.core.util.getCategoryEmoji(p.categoryId)} ${p.title} — ${formatPrice(p.currentPrice)}", fontSize = 13.sp, modifier = Modifier.padding(vertical = 4.dp))
                            }
                        }
                    }
                }
            }
        }
        item(key = "__add") {
            var showAddDialog by rememberSaveable { mutableStateOf(false) }
            OutlinedButton(onClick = { showAddDialog = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, BuyLaterDivider)) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("添加自定义购物节", color = BuyLaterMuted)
            }
            if (showAddDialog) AddFestivalDialog(onDismiss = { showAddDialog = false }, onConfirm = { n, d, e, c -> onAdd(n, d, e, c); showAddDialog = false })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddFestivalDialog(onDismiss: () -> Unit, onConfirm: (String, String, String, Long) -> Unit) {
    var name by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var selectedEmoji by remember { mutableStateOf(FESTIVAL_EMOJI_OPTIONS.first()) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("添加购物节") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("名称") }, placeholder = { Text("例如：黑五、会员日") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("日期 (yyyy-MM-dd)") }, placeholder = { Text("例如：2026-11-25") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Text("图标", fontSize = 13.sp, color = BuyLaterMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FESTIVAL_EMOJI_OPTIONS.forEach { (emoji, color) ->
                    val selected = selectedEmoji.first == emoji
                    Box(modifier = Modifier.size(40.dp).background(if (selected) Color(color).copy(alpha = 0.2f) else BuyLaterSurface, RoundedCornerShape(10.dp)).clickable { selectedEmoji = Pair(emoji, color) }, contentAlignment = Alignment.Center) {
                        Text(emoji, fontSize = 20.sp)
                    }
                }
            }
        }
    }, confirmButton = { TextButton(onClick = { if (name.isNotBlank() && date.isNotBlank()) onConfirm(name.trim(), date.trim(), selectedEmoji.first, selectedEmoji.second) }, enabled = name.isNotBlank() && date.isNotBlank()) { Text("添加") } },
    dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } })
}

@Composable
private fun CategoryGroupList(groups: List<CategoryGroup>) {
    if (groups.isEmpty()) { EmptyState(icon = "📋", message = "暂无数据", modifier = Modifier.fillMaxSize()); return }
    LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 80.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(groups, key = { it.category.id }) { group ->
            var expanded by rememberSaveable { mutableStateOf(false) }
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, BuyLaterSurface), elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expanded = !expanded },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(group.category.emoji, fontSize = 28.sp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(group.category.displayName, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = BuyLaterFg)
                            Text(if (group.stats.itemCount == 0) "暂无商品" else "${group.stats.itemCount} 件商品 · 总价 ¥${formatPrice(group.stats.currentTotal)}", fontSize = 13.sp, color = BuyLaterMuted)
                        }
                        val rotation by animateFloatAsState(
                            targetValue = if (expanded) 90f else 0f,
                            animationSpec = AnimationTokens.tweenEmphasized(),
                            label = "expandRotation",
                        )
                        Text(
                            "▸",
                            fontSize = 14.sp,
                            color = BuyLaterMuted,
                            modifier = Modifier.graphicsLayer { rotationZ = rotation },
                        )
                    }
                    AnimatedVisibility(
                        visible = expanded,
                        enter = expandVertically(
                            animationSpec = tween(AnimationTokens.DurationSlow, easing = AnimationTokens.EasingEmphasized),
                        ) + fadeIn(tween(AnimationTokens.DurationNormal)),
                        exit = shrinkVertically(
                            animationSpec = tween(AnimationTokens.DurationNormal, easing = FastOutLinearInEasing),
                        ) + fadeOut(tween(AnimationTokens.DurationFast)),
                    ) {
                        Column(modifier = Modifier.padding(top = 12.dp)) {
                            group.stats.products.forEach { p ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { StatusChip(status = p.status); Text(p.title, fontSize = 13.sp, modifier = Modifier.weight(1f)); if (p.currentPrice != null) Text(formatPrice(p.currentPrice), fontSize = 12.sp) }
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusGroupList(groups: List<StatusGroup>) {
    if (groups.isEmpty()) { EmptyState(icon = "🏷️", message = "暂无数据", modifier = Modifier.fillMaxSize()); return }
    LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 80.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(groups, key = { it.status.id }) { group ->
            var expanded by rememberSaveable { mutableStateOf(false) }
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, BuyLaterSurface), elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expanded = !expanded },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        StatusChip(status = group.status)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (group.stats.itemCount == 0) "暂无商品" else "${group.stats.itemCount} 件商品 · 总价 ¥${formatPrice(group.stats.currentTotal)}", fontSize = 13.sp, color = BuyLaterMuted)
                        }
                        val rotation by animateFloatAsState(
                            targetValue = if (expanded) 90f else 0f,
                            animationSpec = AnimationTokens.tweenEmphasized(),
                            label = "expandRotation",
                        )
                        Text(
                            "▸",
                            fontSize = 14.sp,
                            color = BuyLaterMuted,
                            modifier = Modifier.graphicsLayer { rotationZ = rotation },
                        )
                    }
                    AnimatedVisibility(
                        visible = expanded,
                        enter = expandVertically(
                            animationSpec = tween(AnimationTokens.DurationSlow, easing = AnimationTokens.EasingEmphasized),
                        ) + fadeIn(tween(AnimationTokens.DurationNormal)),
                        exit = shrinkVertically(
                            animationSpec = tween(AnimationTokens.DurationNormal, easing = FastOutLinearInEasing),
                        ) + fadeOut(tween(AnimationTokens.DurationFast)),
                    ) {
                        Column(modifier = Modifier.padding(top = 12.dp)) {
                            group.stats.products.forEach { p -> Text("${com.buylater.core.util.getCategoryEmoji(p.categoryId)} ${p.title} — ${formatPrice(p.currentPrice)}", fontSize = 13.sp, modifier = Modifier.padding(vertical = 4.dp)) }
                        }
                    }
                }
            }
        }
    }
}
