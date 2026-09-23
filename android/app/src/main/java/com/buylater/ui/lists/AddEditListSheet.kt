package com.buylater.ui.lists

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.buylater.core.design.AppBottomSheet
import com.buylater.core.design.SelectablePill
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.design.animation.pressableClickable
import com.buylater.core.design.parseColorHex
import com.buylater.ui.add.AppTextField
import com.buylater.ui.add.FieldBlock
import com.buylater.ui.add.PrimaryButton
import com.buylater.core.theme.*
import com.buylater.domain.model.ListSortRule
import com.buylater.domain.model.ShoppingList

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditListSheet(
    list: ShoppingList? = null,
    onDismiss: () -> Unit,
    onSave: (name: String, colorHex: String, budgetCap: Double?, sortRuleId: String, description: String?) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val isEditing = list != null
    var name by remember { mutableStateOf(list?.name ?: "") }
    var selectedColor by remember { mutableStateOf(list?.colorHex ?: LIST_COLOR_OPTIONS.first()) }
    var budgetText by remember { mutableStateOf(list?.budgetCap?.toString() ?: "") }
    var selectedSortRule by remember { mutableStateOf(list?.sortRule ?: ListSortRule.CREATED_DESC) }
    var description by remember { mutableStateOf(list?.description ?: "") }
    var showDeleteConfirm by remember { mutableStateOf(false) }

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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = if (isEditing) "编辑清单" else "新建清单",
                style = MaterialTheme.typography.headlineMedium,
                color = AppFg,
            )

            // 名称
            FieldBlock(label = "清单名称") {
                AppTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = "如：Steam 愿望单、双 11 清单",
                )
            }

            // 颜色选择
            FieldBlock(label = "清单颜色") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LIST_COLOR_OPTIONS.forEach { colorHex ->
                        val color = parseColorHex(colorHex)
                        val selected = selectedColor == colorHex
                        val borderColor by animateColorAsState(
                            targetValue = if (selected) AppFg else Color.Transparent,
                            animationSpec = AnimationTokens.tweenFast(),
                            label = "colorBorder",
                        )
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(3.dp, borderColor, CircleShape)
                                .pressableClickable(onClick = { selectedColor = colorHex }, haptic = false),
                        )
                    }
                }
            }

            // 预算上限
            FieldBlock(label = "预算上限（可选）") {
                AppTextField(
                    value = budgetText,
                    onValueChange = { budgetText = it },
                    placeholder = "如 500",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }

            // 排序规则
            FieldBlock(label = "默认排序") {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ListSortRule.entries.forEach { rule ->
                        SelectablePill(
                            label = rule.displayName,
                            selected = selectedSortRule == rule,
                            onClick = { selectedSortRule = rule },
                        )
                    }
                }
            }

            // 描述
            FieldBlock(label = "描述（可选）") {
                AppTextField(
                    value = description,
                    onValueChange = { description = it },
                    placeholder = "记录这个清单的用途",
                    singleLine = false,
                    minLines = 2,
                )
            }

            // 保存按钮：复用 Add 流程的 PrimaryButton，保证按压缩放反馈一致
            PrimaryButton(
                text = if (isEditing) "保存修改" else "创建清单",
                onClick = {
                    val budgetCap = budgetText.toDoubleOrNull()
                    onSave(name.trim(), selectedColor, budgetCap, selectedSortRule.id, description.trim().takeIf { it.isNotBlank() })
                },
                enabled = name.isNotBlank(),
            )

            // 删除按钮（编辑模式）
            if (isEditing && onDelete != null) {
                DestructiveButton(
                    text = "删除清单",
                    onClick = { showDeleteConfirm = true },
                )
            }

            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsBottomHeight(WindowInsets.navigationBars)
            )
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("确认删除") },
            text = { Text("删除后清单中的商品不会被删除，但会移出该清单。确定要继续吗？") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete?.invoke()
                }) {
                    Text("删除", color = AppAccentStrong)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("取消")
                }
            },
        )
    }
}

private val LIST_COLOR_OPTIONS = listOf(
    "0xFFC65F3A", // 陶土
    "0xFFD97757", // 暖橙
    "0xFFB85C3B", // 深陶土
    "0xFF8B6914", // 暖褐
    "0xFF7C736A", // 灰褐
    "0xFF5A7A6A", // 墨绿
    "0xFF5B6E8C", // 灰蓝
    "0xFF8B5CF6", // 紫
)

// 破坏性操作按钮：ui/add 的 SecondaryButton 无破坏性变体，沿用它的尺寸/圆角，只换描边与文字色
@Composable
private fun DestructiveButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(CardCorner))
            .border(1.dp, AppAccentStrong, RoundedCornerShape(CardCorner))
            .pressableClickable(onClick = onClick, haptic = false),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = AppAccentStrong,
        )
    }
}
