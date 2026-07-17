package com.buylater.ui.wishlist

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buylater.core.theme.*
import com.buylater.domain.model.Priority
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.ShoppingFestival
import com.buylater.domain.model.ShoppingList

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProductFilterPanel(
    lists: List<ShoppingList>,
    selectedListIds: List<String>,
    activeStatus: ProductStatus?,
    activePriority: Priority?,
    activePriceRange: PriceRangeFilter,
    activeFestival: String?,
    festivals: List<ShoppingFestival>,
    onDismiss: () -> Unit,
    onListToggle: (String) -> Unit,
    onStatusSelected: (ProductStatus?) -> Unit,
    onPrioritySelected: (Priority?) -> Unit,
    onPriceRangeSelected: (PriceRangeFilter) -> Unit,
    onFestivalSelected: (String?) -> Unit,
    onClear: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = SheetCorner, topEnd = SheetCorner),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(AppBorderSubtle),
            )
        },
        containerColor = AppCardBg,
        contentColor = AppFg,
        scrimColor = AppFg.copy(alpha = 0.28f),
        tonalElevation = 0.dp,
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
                Column {
                    Text(
                        text = "筛选商品",
                        style = MaterialTheme.typography.titleLarge,
                        color = AppFg,
                    )
                    val summary = buildFilterSummary(
                        lists = lists,
                        selectedListIds = selectedListIds,
                        activeStatus = activeStatus,
                        activePriority = activePriority,
                        activePriceRange = activePriceRange,
                        activeFestival = activeFestival,
                        festivals = festivals,
                    )
                    if (summary.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = summary,
                            fontSize = 13.sp,
                            color = AppFgMuted,
                        )
                    }
                }
                TextButton(onClick = onClear) {
                    Text("重置", fontSize = 14.sp, color = AppFgMuted)
                }
            }

            // 清单多选
            FilterGroup(title = "清单") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    lists.forEach { list ->
                        val selected = list.id in selectedListIds
                        val listColor = parseColorHex(list.colorHex)
                        FilterChip(
                            text = list.name,
                            selected = selected,
                            color = listColor,
                            onClick = { onListToggle(list.id) },
                        )
                    }
                }
            }

            // 状态
            FilterGroup(title = "状态") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        text = "全部",
                        selected = activeStatus == null,
                        color = AppFgMuted,
                        onClick = { onStatusSelected(null) },
                    )
                    ProductStatus.entries.forEach { status ->
                        FilterChip(
                            text = status.displayName,
                            selected = activeStatus == status,
                            color = AppFg,
                            onClick = { onStatusSelected(status) },
                        )
                    }
                }
            }

            // 优先级
            FilterGroup(title = "优先级") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        text = "全部",
                        selected = activePriority == null,
                        color = AppFgMuted,
                        onClick = { onPrioritySelected(null) },
                    )
                    Priority.entries.forEach { priority ->
                        FilterChip(
                            text = priority.displayName,
                            selected = activePriority == priority,
                            color = AppFg,
                            onClick = { onPrioritySelected(priority) },
                        )
                    }
                }
            }

            // 价格区间
            FilterGroup(title = "价格区间") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PriceRangeFilter.entries.forEach { range ->
                        FilterChip(
                            text = range.label,
                            selected = activePriceRange == range,
                            color = AppFg,
                            onClick = { onPriceRangeSelected(range) },
                        )
                    }
                }
            }

            // 购物节
            FilterGroup(title = "购物节") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        text = "全部",
                        selected = activeFestival == null,
                        color = AppFgMuted,
                        onClick = { onFestivalSelected(null) },
                    )
                    festivals.forEach { festival ->
                        FilterChip(
                            text = festival.name,
                            selected = activeFestival == festival.id,
                            color = AppFg,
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
private fun FilterGroup(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = AppFg,
        )
        content()
    }
}

@Composable
private fun FilterChip(
    text: String,
    selected: Boolean,
    @Suppress("UNUSED_PARAMETER") color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(SmallPillCorner))
            .background(if (selected) AppFg else AppSubtleBg)
            .border(
                1.dp,
                if (selected) AppFg else AppBorder,
                RoundedCornerShape(SmallPillCorner),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
    ) {
        Text(
            text = text,
            fontSize = 13.sp,
            color = if (selected) AppCardBg else AppFgSecondary,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
        )
    }
}

private fun buildFilterSummary(
    lists: List<ShoppingList>,
    selectedListIds: List<String>,
    activeStatus: ProductStatus?,
    activePriority: Priority?,
    activePriceRange: PriceRangeFilter,
    activeFestival: String?,
    festivals: List<ShoppingFestival>,
): String {
    val parts = mutableListOf<String>()
    selectedListIds.forEach { id ->
        lists.find { it.id == id }?.let { parts.add(it.name) }
    }
    activeStatus?.let { parts.add(it.displayName) }
    activePriority?.let { parts.add(it.displayName) }
    if (activePriceRange != PriceRangeFilter.ALL) {
        parts.add(activePriceRange.label)
    }
    activeFestival?.let { fid ->
        festivals.find { it.id == fid }?.let { parts.add(it.name) }
    }
    if (parts.isEmpty()) return ""
    val count = parts.size
    val label = if (count <= 2) parts.joinToString("、") else "${parts[0]}、${parts[1]} 等"
    return "已选 $count 项：$label"
}
