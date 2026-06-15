package com.buylater.ui.festival

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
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

        // iOS 风格分段控制器
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(40.dp)
                .background(Color(0xFFF2F2F7), RoundedCornerShape(12.dp))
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
                            if (selected) Modifier
                                .shadow(2.dp, RoundedCornerShape(12.dp))
                                .background(Color.White, RoundedCornerShape(12.dp))
                            else Modifier
                        )
                        .clickable { viewModel.setViewMode(mode) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 14.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) MaterialTheme.colorScheme.primary else Color(0xFF8E8E93)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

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
        EmptyState(icon = "📅", message = "暂无数据", modifier = Modifier.fillMaxSize())
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        groups.forEach { group ->
            item {
                var expanded by remember { mutableStateOf(false) }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFFFF)),
                    border = BorderStroke(1.dp, Color(0xFFF5F5FA)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expanded = !expanded },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(group.festival.emoji, fontSize = 28.sp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    group.festival.name,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp,
                                    color = Color(0xFF1C1C1E)
                                )
                                Text(
                                    if (group.stats.itemCount == 0) "暂无商品"
                                    else "${group.stats.itemCount} 件商品 · 目标 ¥${formatPrice(group.stats.targetTotal)}",
                                    fontSize = 13.sp,
                                    color = Color(0xFF8E8E93)
                                )
                            }
                            // 倒计时胶囊
                            Box(
                                modifier = Modifier
                                    .background(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                        RoundedCornerShape(18.dp)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    if (group.daysUntil == 0) "今天" else "还有 ${group.daysUntil} 天",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            // 折叠箭头
                            Text(
                                text = if (expanded) "▾" else "▸",
                                fontSize = 14.sp,
                                color = Color(0xFFC7C7CC)
                            )
                        }
                        AnimatedVisibility(visible = expanded) {
                            Column(modifier = Modifier.padding(top = 12.dp)) {
                                if (group.stats.itemCount > 0 && group.stats.targetTotal > 0) {
                                    BudgetBar(
                                        percentage = minOf(
                                            100,
                                            ((group.stats.currentTotal / maxOf(1.0, group.stats.targetTotal)) * 100).toInt()
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        "当前 ¥${formatPrice(group.stats.currentTotal)} → 目标 ¥${formatPrice(group.stats.targetTotal)}",
                                        fontSize = 11.sp,
                                        color = Color(0xFF8E8E93)
                                    )
                                }
                                group.stats.products.forEach { p ->
                                    Text(
                                        "${p.category.emoji} ${p.name} — ${formatPrice(p.currentPrice)}",
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryGroupList(groups: List<CategoryGroup>) {
    if (groups.isEmpty()) {
        EmptyState(icon = "📋", message = "暂无数据", modifier = Modifier.fillMaxSize())
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        groups.forEach { group ->
            item {
                var expanded by remember { mutableStateOf(false) }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFFFF)),
                    border = BorderStroke(1.dp, Color(0xFFF5F5FA)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expanded = !expanded },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(group.category.emoji, fontSize = 28.sp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    group.category.displayName,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp,
                                    color = Color(0xFF1C1C1E)
                                )
                                Text(
                                    if (group.stats.itemCount == 0) "暂无商品"
                                    else "${group.stats.itemCount} 件商品 · 总价 ¥${formatPrice(group.stats.currentTotal)}",
                                    fontSize = 13.sp,
                                    color = Color(0xFF8E8E93)
                                )
                            }
                            Text(
                                text = if (expanded) "▾" else "▸",
                                fontSize = 14.sp,
                                color = Color(0xFFC7C7CC)
                            )
                        }
                        AnimatedVisibility(visible = expanded) {
                            Column(modifier = Modifier.padding(top = 12.dp)) {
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
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusGroupList(groups: List<StatusGroup>) {
    if (groups.isEmpty()) {
        EmptyState(icon = "🏷️", message = "暂无数据", modifier = Modifier.fillMaxSize())
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        groups.forEach { group ->
            item {
                var expanded by remember { mutableStateOf(false) }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFFFF)),
                    border = BorderStroke(1.dp, Color(0xFFF5F5FA)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expanded = !expanded },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StatusChip(status = group.status)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if (group.stats.itemCount == 0) "暂无商品"
                                    else "${group.stats.itemCount} 件商品 · 总价 ¥${formatPrice(group.stats.currentTotal)}",
                                    fontSize = 13.sp,
                                    color = Color(0xFF8E8E93)
                                )
                            }
                            Text(
                                text = if (expanded) "▾" else "▸",
                                fontSize = 14.sp,
                                color = Color(0xFFC7C7CC)
                            )
                        }
                        AnimatedVisibility(visible = expanded) {
                            Column(modifier = Modifier.padding(top = 12.dp)) {
                                group.stats.products.forEach { p ->
                                    Text(
                                        "${p.category.emoji} ${p.name} — ${formatPrice(p.currentPrice)}",
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
