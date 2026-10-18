@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.buylater.ui.lists

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.wrapContentHeight
import com.buylater.core.design.Dimens
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.buylater.core.design.AppBottomSheet
import com.buylater.core.design.SelectablePill
import com.buylater.core.design.animation.pressableClickable
import com.buylater.core.theme.AppCardBg
import com.buylater.core.theme.AppFgMuted
import com.buylater.core.theme.AppShapes
import com.buylater.domain.model.Priority
import com.buylater.ui.add.FieldBlock
import com.buylater.ui.add.PrimaryButton

/**
 * 清单详情页的筛选面板：按商品的优先级与商品类型筛选（各自单选，"全部"即不筛）。
 * 商品类型只列出**该清单里已经有商品的类型**（含自定义类型），空类型不值得占位置。
 */
@Composable
fun ListFilterSheet(
    categories: List<Pair<String, String>>,
    activePriority: Priority?,
    activeCategoryId: String?,
    onDismiss: () -> Unit,
    onPrioritySelected: (Priority?) -> Unit,
    onCategorySelected: (String?) -> Unit,
    onClear: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    AppBottomSheet(
        onDismiss = onDismiss,
        sheetState = sheetState,
    ) {
        Column(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.weight(1f, fill = false)
                .fillMaxWidth()
                .background(AppCardBg)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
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
                        .sizeIn(minWidth = Dimens.TouchTarget, minHeight = Dimens.TouchTarget).wrapContentHeight(),
                )
            }

            FieldBlock(label = "优先级") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterPill(
                        label = "全部",
                        selected = activePriority == null,
                        onClick = { onPrioritySelected(null) },
                    )
                    Priority.entries.forEach { priority ->
                        FilterPill(
                            label = priority.displayName,
                            selected = activePriority == priority,
                            onClick = { onPrioritySelected(priority) },
                        )
                    }
                }
            }

            FieldBlock(label = "商品类型") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterPill(
                        label = "全部",
                        selected = activeCategoryId == null,
                        onClick = { onCategorySelected(null) },
                    )
                    categories.forEach { (id, name) ->
                        FilterPill(
                            label = name,
                            selected = activeCategoryId == id,
                            onClick = { onCategorySelected(id) },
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
        PrimaryButton("完成", onDismiss, Modifier.padding(horizontal = 24.dp, vertical = 12.dp).navigationBarsPadding())
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    SelectablePill(
        label = label,
        selected = selected,
        onClick = onClick,
        bordered = true,
        variant = com.buylater.core.design.SelectablePillVariant.OUTLINED,
    )
}
