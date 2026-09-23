package com.buylater.ui.lists

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.core.design.Dimens
import com.buylater.core.design.animation.pressableClickable
import com.buylater.core.theme.*
import com.buylater.domain.model.DEFAULT_LIST_ID
import com.buylater.domain.model.ListSortRule
import com.buylater.ui.lists.components.ListsView

@Composable
fun ListsScreen(
    onListClick: (String) -> Unit,
    onSettingsClick: () -> Unit,
    viewModel: ListsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize().background(AppWarmBg)) {
        // 标题 + 设置入口 + 新建清单
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "清单",
                style = MaterialTheme.typography.displaySmall,
                color = AppFg,
                modifier = Modifier.weight(1f),
            )
            TopActionButton(
                icon = Icons.Default.Settings,
                contentDescription = "设置",
                tint = AppFgMuted,
                onClick = onSettingsClick,
            )
            TopActionButton(
                icon = Icons.Default.Add,
                contentDescription = "新建清单",
                tint = AppFg,
                onClick = viewModel::showAddSheet,
            )
        }

        ListsView(
            uiState = uiState,
            onListClick = onListClick,
        )
    }

    if (uiState.showAddSheet) {
        val editing = uiState.editingList
        AddEditListSheet(
            list = editing,
            onDismiss = viewModel::dismissSheet,
            onSave = { name, color, budget, sortRuleId, desc ->
                if (editing != null) {
                    viewModel.updateList(
                        editing.copy(
                            name = name,
                            colorHex = color,
                            budgetCap = budget,
                            sortRule = ListSortRule.fromId(sortRuleId),
                            description = desc,
                        )
                    )
                } else {
                    viewModel.createList(name, color, budget, sortRuleId, desc)
                }
            },
            // 默认清单不可删除（数据层另有保护，这里隐藏 UI 入口）
            onDelete = editing?.takeIf { it.id != DEFAULT_LIST_ID }?.let { { viewModel.deleteList(it); viewModel.dismissSheet() } },
        )
    }
}

@Composable
private fun TopActionButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(Dimens.TopActionSize)
            .clip(RoundedCornerShape(IconTileCorner))
            .background(AppCardBg)
            .border(1.dp, AppBorder, RoundedCornerShape(IconTileCorner))
            .pressableClickable(onClick = onClick, haptic = false),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
    }
}
