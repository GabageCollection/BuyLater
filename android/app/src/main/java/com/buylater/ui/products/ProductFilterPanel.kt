package com.buylater.ui.products

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.buylater.core.design.AppBottomSheet
import com.buylater.core.design.SelectablePill
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.design.animation.pressableClickable
import com.buylater.core.theme.*
import com.buylater.domain.model.Priority
import com.buylater.domain.model.ShoppingFestival
import com.buylater.domain.model.ShoppingList
import com.buylater.ui.add.FieldBlock

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProductFilterPanel(
    lists: List<ShoppingList>,
    unlistedOnly: Boolean,
    selectedListIds: List<String>,
    activeStatusGroup: StatusGroupFilter?,
    activePriority: Priority?,
    activePriceRange: PriceRangeFilter,
    activeFestival: String?,
    festivals: List<ShoppingFestival>,
    onDismiss: () -> Unit,
    onUnlistedToggle: () -> Unit,
    onListToggle: (String) -> Unit,
    onStatusGroupSelected: (StatusGroupFilter?) -> Unit,
    onPrioritySelected: (Priority?) -> Unit,
    onPriceRangeSelected: (PriceRangeFilter) -> Unit,
    onFestivalSelected: (String?) -> Unit,
    onClear: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    AppBottomSheet(
        onDismiss = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppCardBg)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // 标题栏
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "筛选商品",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = "重置",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Normal,
                    color = AppFgMuted,
                    modifier = Modifier
                        .clip(AppShapes.extraSmall)
                        .pressableClickable(onClick = onClear, haptic = false)
                        .padding(vertical = 4.dp),
                )
            }

            // 清单多选（"未分类"为特殊 chip：不属于任何清单的商品）
            FieldBlock(label = "清单") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        text = "未分类",
                        selected = unlistedOnly,
                        onClick = onUnlistedToggle,
                    )
                    lists.forEach { list ->
                        val selected = list.id in selectedListIds
                        FilterChip(
                            text = list.name,
                            selected = selected,
                            onClick = { onListToggle(list.id) },
                        )
                    }
                }
            }

            // 状态（三组划分）
            FieldBlock(label = "状态") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        text = "全部",
                        selected = activeStatusGroup == null,
                        onClick = { onStatusGroupSelected(null) },
                    )
                    StatusGroupFilter.entries.forEach { group ->
                        FilterChip(
                            text = group.label,
                            selected = activeStatusGroup == group,
                            onClick = { onStatusGroupSelected(group) },
                        )
                    }
                }
            }

            // 更多筛选（默认折叠；已有优先级/价格筛选时默认展开）
            val moreActiveCount =
                (if (activePriority != null) 1 else 0) +
                    (if (activePriceRange != PriceRangeFilter.ALL) 1 else 0)
            var moreExpanded by remember {
                mutableStateOf(moreActiveCount > 0)
            }
            val arrowRotation by animateFloatAsState(
                targetValue = if (moreExpanded) 180f else 0f,
                animationSpec = AnimationTokens.tweenFast(),
                label = "moreFiltersArrowRotation",
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pressableClickable(onClick = { moreExpanded = !moreExpanded }, haptic = false)
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "更多筛选",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = AppFg,
                        )
                        if (moreActiveCount > 0) {
                            Text(
                                text = "已选 $moreActiveCount 项",
                                style = MaterialTheme.typography.labelMedium,
                                color = AppFgMuted,
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = if (moreExpanded) "折叠" else "展开",
                        tint = AppFgMuted,
                        modifier = Modifier
                            .size(20.dp)
                            .rotate(arrowRotation),
                    )
                }

                if (moreExpanded) {
                    // 优先级
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            text = "全部",
                            selected = activePriority == null,
                            onClick = { onPrioritySelected(null) },
                        )
                        Priority.entries.forEach { priority ->
                            FilterChip(
                                text = priority.displayName,
                                selected = activePriority == priority,
                                onClick = { onPrioritySelected(priority) },
                            )
                        }
                    }

                    // 价格区间
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PriceRangeFilter.entries.forEach { range ->
                            FilterChip(
                                text = range.label,
                                selected = activePriceRange == range,
                                onClick = { onPriceRangeSelected(range) },
                            )
                        }
                    }
                }
            }

            // 购物节
            FieldBlock(label = "购物节") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        text = "全部",
                        selected = activeFestival == null,
                        onClick = { onFestivalSelected(null) },
                    )
                    festivals.forEach { festival ->
                        FilterChip(
                            text = festival.name,
                            selected = activeFestival == festival.id,
                            onClick = { onFestivalSelected(festival.id) },
                        )
                    }
                }
            }

            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsBottomHeight(WindowInsets.navigationBars)
            )
        }
    }
}

@Composable
private fun FilterChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    SelectablePill(
        label = text,
        selected = selected,
        onClick = onClick,
        bordered = true,
    )
}
