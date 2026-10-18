@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.buylater.ui.products

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.buylater.core.design.AppBottomSheet
import com.buylater.core.design.SelectablePill
import com.buylater.core.util.formatFestivalDate
import com.buylater.domain.model.*
import com.buylater.ui.add.FieldBlock
import com.buylater.ui.add.PrimaryButton
import com.buylater.ui.add.SecondaryButton

@Composable
fun ProductFilterPanel(
    lists: List<ShoppingList>, unlistedOnly: Boolean, selectedListIds: List<String>,
    activeStatusGroup: StatusGroupFilter?, activePriority: Priority?, activePriceRange: PriceRangeFilter,
    activeFestival: String?, festivals: List<ShoppingFestival>, onDismiss: () -> Unit,
    onUnlistedToggle: () -> Unit, onListToggle: (String) -> Unit,
    onStatusGroupSelected: (StatusGroupFilter?) -> Unit, onPrioritySelected: (Priority?) -> Unit,
    onPriceRangeSelected: (PriceRangeFilter) -> Unit, onFestivalSelected: (String?) -> Unit,
    onClear: () -> Unit, categories: List<Pair<String, String>> = emptyList(),
    activeCategory: String? = null, onCategorySelected: (String?) -> Unit = {},
) {
    AppBottomSheet(onDismiss = onDismiss) {
        Column(Modifier.fillMaxWidth()) {
            Text("筛选商品", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(24.dp))
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)) {
                FieldBlock("状态") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SelectablePill("全部", activeStatusGroup == null, { onStatusGroupSelected(null) })
                        StatusGroupFilter.entries.forEach { group -> SelectablePill(group.label, activeStatusGroup == group, { onStatusGroupSelected(group) }) }
                    }
                }
                FieldBlock("清单（多选，合并显示）") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SelectablePill("未分类", unlistedOnly, onUnlistedToggle)
                        lists.forEach { list -> SelectablePill(list.name, list.id in selectedListIds, { onListToggle(list.id) }) }
                    }
                }
                if (categories.isNotEmpty()) FieldBlock("商品类型") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SelectablePill("全部", activeCategory == null, { onCategorySelected(null) })
                        categories.forEach { (id, name) -> SelectablePill(name, activeCategory == id, { onCategorySelected(id) }) }
                    }
                }
                FieldBlock("计划价（目标价优先，未填则用当前价）") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PriceRangeFilter.entries.forEach { range -> SelectablePill(range.label, activePriceRange == range, { onPriceRangeSelected(range) }) }
                    }
                }
                FieldBlock("优先级") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SelectablePill("全部", activePriority == null, { onPrioritySelected(null) })
                        Priority.entries.forEach { priority -> SelectablePill(priority.displayName, activePriority == priority, { onPrioritySelected(priority) }) }
                    }
                }
                FieldBlock("购物节") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SelectablePill("全部", activeFestival == null, { onFestivalSelected(null) })
                        festivals.forEach { festival -> SelectablePill("${festival.name} · ${formatFestivalDate(festival.date)}", activeFestival == festival.id, { onFestivalSelected(festival.id) }) }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            Row(Modifier.fillMaxWidth().padding(24.dp).navigationBarsPadding(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryButton("清除筛选", onClear, Modifier.weight(1f))
                PrimaryButton("完成", onDismiss, Modifier.weight(1f))
            }
        }
    }
}
