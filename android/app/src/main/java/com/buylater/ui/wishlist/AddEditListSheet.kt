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
    var selectedColor by remember { mutableStateOf(list?.colorHex ?: "0xFF0A84FF") }
    var budgetText by remember { mutableStateOf(list?.budgetCap?.toString() ?: "") }
    var selectedSortRule by remember { mutableStateOf(list?.sortRule ?: ListSortRule.CREATED_DESC) }
    var description by remember { mutableStateOf(list?.description ?: "") }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        dragHandle = { BottomSheetDefaults.DragHandle() },
        containerColor = AppCardBg,
        contentColor = AppFg,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppCardBg)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = if (isEditing) "编辑清单" else "新建清单",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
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
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AppFg,
                    unfocusedBorderColor = AppBorder,
                    focusedContainerColor = AppCardBg,
                    unfocusedContainerColor = AppSubtleBg,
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
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AppFg,
                    unfocusedBorderColor = AppBorder,
                    focusedContainerColor = AppCardBg,
                    unfocusedContainerColor = AppSubtleBg,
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
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) AppFg else AppSubtleBg)
                                .border(
                                    1.dp,
                                    if (selected) AppFg else AppBorder,
                                    RoundedCornerShape(10.dp),
                                )
                                .clickable { selectedSortRule = rule }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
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
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AppFg,
                    unfocusedBorderColor = AppBorder,
                    focusedContainerColor = AppCardBg,
                    unfocusedContainerColor = AppSubtleBg,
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
                    .height(50.dp),
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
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
                    fontWeight = FontWeight.SemiBold,
                )
            }

            // 删除按钮（编辑模式）
            if (isEditing && onDelete != null) {
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AppAccent),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AppAccent),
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
                    Text("删除", color = AppAccent)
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
    "0xFF0A84FF", // 蓝
    "0xFF34C759", // 绿
    "0xFFFF9500", // 橙
    "0xFFFF3B30", // 红
    "0xFF8B5CF6", // 紫
    "0xFFEC4899", // 粉
    "0xFF14B8A6", // 青
    "0xFF6366F1", // 靛蓝
)

fun parseColorHex(hex: String): Color = try {
    val value = hex.removePrefix("0x").toLong(16)
    Color(value)
} catch (e: NumberFormatException) {
    AppFg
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
