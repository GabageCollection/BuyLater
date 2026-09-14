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
import com.buylater.core.design.Dimens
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

import com.buylater.ui.festival.components.AddFestivalDialog
import com.buylater.ui.festival.components.ExpandableSectionHeader
import com.buylater.ui.festival.components.FestivalDatePickerDialog
import com.buylater.ui.festival.components.FestivalGroupCard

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
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 32.dp, bottom = Dimens.BottomDockClearance),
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

        item(key = "monthly_review") {
            MonthlyReviewCard(review = uiState.monthlyReview)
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
                modifier = Modifier.animateItem(),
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

