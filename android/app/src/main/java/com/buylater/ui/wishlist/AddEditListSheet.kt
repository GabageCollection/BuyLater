package com.buylater.ui.wishlist

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.unit.sp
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = if (isEditing) "编辑清单" else "新建清单",
                style = MaterialTheme.typography.headlineSmall,
                color = AppFg,
            )

            // 名称
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("清单名称", fontSize = 13.sp) },
                placeholder = { Text("如：Steam 愿望单、双 11 清单", fontSize = 14.sp, color = AppFgMuted) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AppFg,
                    unfocusedBorderColor = AppBorder,
                    focusedContainerColor = AppCardBg,
                    unfocusedContainerColor = AppCardBg,
                ),
                textStyle = LocalTextStyle.current.copy(fontSize = 15.sp),
            )

            // 颜色选择
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("清单颜色", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AppFg)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LIST_COLOR_OPTIONS.forEach { colorHex ->
                        val color = parseColorHex(colorHex)
                        val selected = selectedColor == colorHex
                        val borderColor by animateColorAsState(
                            targetValue = if (selected) AppFg else Color.Transparent,
                            label = "colorBorder",
                        )
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(3.dp, borderColor, CircleShape)
                                .clickable { selectedColor = colorHex },
                        )
                    }
                }
            }

            // 预算上限
            OutlinedTextField(
                value = budgetText,
                onValueChange = { budgetText = it },
                label = { Text("预算上限（可选）", fontSize = 13.sp) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                prefix = { Text("¥", fontSize = 15.sp) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AppFg,
                    unfocusedBorderColor = AppBorder,
                    focusedContainerColor = AppCardBg,
                    unfocusedContainerColor = AppCardBg,
                ),
                textStyle = LocalTextStyle.current.copy(fontSize = 15.sp),
            )

            // 排序规则
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("默认排序", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AppFg)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ListSortRule.entries.forEach { rule ->
                        val selected = selectedSortRule == rule
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(SmallPillCorner))
                                .background(if (selected) AppFg else AppSubtleBg)
                                .border(
                                    1.dp,
                                    if (selected) AppFg else AppBorder,
                                    RoundedCornerShape(SmallPillCorner),
                                )
                                .clickable { selectedSortRule = rule }
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                        ) {
                            Text(
                                text = rule.displayName(),
                                fontSize = 13.sp,
                                color = if (selected) AppCardBg else AppFgSecondary,
                                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                            )
                        }
                    }
                }
            }

            // 描述
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("描述（可选）", fontSize = 13.sp) },
                placeholder = { Text("记录这个清单的用途", fontSize = 14.sp, color = AppFgMuted) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AppFg,
                    unfocusedBorderColor = AppBorder,
                    focusedContainerColor = AppCardBg,
                    unfocusedContainerColor = AppCardBg,
                ),
                textStyle = LocalTextStyle.current.copy(fontSize = 15.sp),
            )

            // 保存按钮
            Button(
                onClick = {
                    val budgetCap = budgetText.toDoubleOrNull()
                    onSave(name.trim(), selectedColor, budgetCap, selectedSortRule.id, description.trim().takeIf { it.isNotBlank() })
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppFg,
                    contentColor = AppCardBg,
                    disabledContainerColor = AppDisabledBg,
                    disabledContentColor = AppFgMuted,
                ),
            ) {
                Text(
                    text = if (isEditing) "保存修改" else "创建清单",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                )
            }

            // 删除按钮（编辑模式）
            if (isEditing && onDelete != null) {
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, AppAccentStrong),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AppAccentStrong),
                ) {
                    Text("删除清单", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }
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

/** 解析清单颜色；hex 非法时回退到当前主题的主文字色。 */
@Composable
fun parseColorHex(hex: String, fallback: Color = AppFg): Color = try {
    val value = hex.removePrefix("0x").toLong(16)
    Color(value)
} catch (e: NumberFormatException) {
    fallback
}

private fun ListSortRule.displayName(): String = when (this) {
    ListSortRule.CREATED_DESC -> "最新添加"
    ListSortRule.CREATED_ASC -> "最早添加"
    ListSortRule.UPDATED_DESC -> "最近编辑"
    ListSortRule.PRICE_ASC -> "价格从低到高"
    ListSortRule.PRICE_DESC -> "价格从高到低"
    ListSortRule.PRIORITY_DESC -> "优先级"
    ListSortRule.TITLE_ASC -> "名称"
}
