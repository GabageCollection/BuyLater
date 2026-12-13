package com.buylater.ui.detail.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.buylater.core.design.Dimens
import com.buylater.core.theme.*
import com.buylater.domain.model.ProductAction
import com.buylater.domain.model.ProductActionItem
import com.buylater.ui.add.PrimaryButton
import com.buylater.ui.add.SecondaryButton

@Composable
internal fun DetailActionBar(
    actions: List<ProductActionItem>,
    onAction: (ProductAction) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primaryContainerColor: Color = AppFg,
) {
    val primaryAction = actions.firstOrNull { it.isPrimary }?.action
    val secondaryActions = remember(actions) { actions.filter { !it.isPrimary }.map { it.action } }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = CardCorner, topEnd = CardCorner)),
        shadowElevation = 0.dp,
        color = AppCardBg,
        tonalElevation = 0.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = AppBorder,
                        shape = RoundedCornerShape(topStart = CardCorner, topEnd = CardCorner),
                    )
                    .padding(
                        start = 20.dp,
                        top = Dimens.DetailActionBarTopPadding,
                        end = 20.dp,
                        bottom = Dimens.DetailActionBarBottomPadding,
                    ),
            ) {
                // 主按钮 + 次操作：次操作 ≤2 个时平铺为文字按钮，超过 2 个收进"更多"菜单
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // 主按钮：触觉反馈由 PrimaryButton 自带
                    if (primaryAction != null) {
                        Box(modifier = Modifier.weight(1f)) {
                            PrimaryButton(
                                text = primaryAction.label,
                                enabled = enabled,
                                containerColor = primaryContainerColor,
                                onClick = { onAction(primaryAction) },
                                modifier = Modifier.height(52.dp),
                            )
                        }
                    }
                    if (secondaryActions.size <= 2) {
                        // 次操作不多：直接平铺为文字按钮
                        secondaryActions.forEach { action ->
                            Box(modifier = Modifier.weight(1f)) {
                                TextButton(
                                    onClick = { onAction(action) },
                                    enabled = enabled,
                                    modifier = Modifier.fillMaxWidth().height(52.dp),
                                ) {
                                    Text(
                                        action.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = actionSemanticColor(action),
                                    )
                                }
                            }
                        }
                    } else {
                        // 次操作较多：收进"更多"的 DropdownMenu
                        val menuExpanded = remember { mutableStateOf(false) }
                        Box(modifier = Modifier.weight(1f)) {
                            SecondaryButton(
                                text = "更多",
                                enabled = enabled,
                                onClick = { menuExpanded.value = true },
                                modifier = Modifier.height(52.dp),
                            )
                            DropdownMenu(
                                expanded = menuExpanded.value,
                                onDismissRequest = { menuExpanded.value = false },
                                containerColor = AppCardBg,
                            ) {
                                secondaryActions.forEach { action ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = action.label,
                                                color = actionSemanticColor(action),
                                            )
                                        },
                                        onClick = {
                                            menuExpanded.value = false
                                            onAction(action)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsBottomHeight(WindowInsets.navigationBars),
            )
        }
    }
}

@Composable
private fun actionSemanticColor(action: ProductAction): Color = when (action) {
    ProductAction.DeleteProduct -> AppDestructive
    ProductAction.SwitchToNeed -> AppNeedAccent
    ProductAction.SwitchToWant, ProductAction.Abandon -> AppWantAccent
    else -> AppFg
}

@Composable
internal fun DetailChip(text: String, textColor: Color, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Normal,
        color = textColor,
        modifier = modifier
            .clip(RoundedCornerShape(SmallPillCorner))
            .background(AppSubtleBg)
            .padding(horizontal = 12.dp, vertical = 5.dp),
    )
}
