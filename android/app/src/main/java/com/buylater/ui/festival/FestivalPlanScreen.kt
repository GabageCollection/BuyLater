package com.buylater.ui.festival

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.core.design.BudgetBar
import com.buylater.core.design.EmptyState
import com.buylater.core.design.StatusChip
import com.buylater.core.util.formatPrice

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

        // 视图切换 Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            FestivalViewMode.entries.forEach { mode ->
                val selected = uiState.viewMode == mode
                val label = when (mode) {
                    FestivalViewMode.FESTIVAL -> "按购物节"
                    FestivalViewMode.CATEGORY -> "按类型"
                    FestivalViewMode.STATUS -> "按状态"
                }
                TextButton(
                    onClick = { viewModel.setViewMode(mode) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                ) { Text(label, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal) }
            }
        }

        // 分组列表
        when (uiState.viewMode) {
            FestivalViewMode.FESTIVAL -> FestivalGroupList(uiState.festivalGroups)
            FestivalViewMode.CATEGORY -> CategoryGroupList(uiState.categoryGroups)
            FestivalViewMode.STATUS -> StatusGroupList(uiState.statusGroups)
        }
    }
}

@Composable
private fun FestivalGroupList(groups: List<FestivalGroup>) {
    if (groups.isEmpty()) {
        EmptyState(icon = "📅", message = "暂无购物节数据", modifier = Modifier.fillMaxSize())
        return
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        groups.forEach { group ->
            item {
                var expanded by remember { mutableStateOf(false) }
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expanded = !expanded }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(group.festival.emoji, fontSize = 28.sp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                group.festival.name,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp,
                            )
                            Text(
                                "${group.stats.itemCount} 件 · 目标 ${formatPrice(group.stats.targetTotal)}",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            if (group.daysUntil == 0) "今天" else "${group.daysUntil}天后",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    AnimatedVisibility(visible = expanded) {
                        Column(modifier = Modifier.padding(start = 36.dp)) {
                            BudgetBar(percentage = minOf(100, ((group.stats.currentTotal / maxOf(1.0, group.stats.targetTotal)) * 100).toInt()))
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("当前 ¥${formatPrice(group.stats.currentTotal)} → 目标 ¥${formatPrice(group.stats.targetTotal)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            group.stats.products.forEach { p ->
                                Text("${p.category.emoji} ${p.name} — ${formatPrice(p.currentPrice)}", fontSize = 13.sp, modifier = Modifier.padding(vertical = 4.dp))
                            }
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun CategoryGroupList(groups: List<CategoryGroup>) {
    if (groups.isEmpty()) {
        EmptyState(icon = "📋", message = "暂无分类数据", modifier = Modifier.fillMaxSize())
        return
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        groups.forEach { group ->
            item {
                var expanded by remember { mutableStateOf(false) }
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(group.category.emoji, fontSize = 24.sp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(group.category.displayName, fontWeight = FontWeight.SemiBold)
                            Text("${group.stats.itemCount} 件 · 总价 ${formatPrice(group.stats.currentTotal)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    AnimatedVisibility(visible = expanded) {
                        Column(modifier = Modifier.padding(start = 36.dp)) {
                            group.stats.products.forEach { p ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StatusChip(status = p.status)
                                    Text(p.name, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                    if (p.currentPrice != null) Text(formatPrice(p.currentPrice), fontSize = 12.sp)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun StatusGroupList(groups: List<StatusGroup>) {
    if (groups.isEmpty()) {
        EmptyState(icon = "🏷️", message = "暂无状态数据", modifier = Modifier.fillMaxSize())
        return
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        groups.forEach { group ->
            item {
                var expanded by remember { mutableStateOf(false) }
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        StatusChip(status = group.status)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${group.stats.itemCount} 件 · 总价 ${formatPrice(group.stats.currentTotal)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    AnimatedVisibility(visible = expanded) {
                        Column(modifier = Modifier.padding(start = 36.dp)) {
                            group.stats.products.forEach { p ->
                                Text("${p.category.emoji} ${p.name} — ${formatPrice(p.currentPrice)}", fontSize = 13.sp, modifier = Modifier.padding(vertical = 4.dp))
                            }
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}
