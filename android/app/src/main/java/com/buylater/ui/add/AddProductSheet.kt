package com.buylater.ui.add

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.core.design.StatusChip
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.ProductStatus

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddProductSheet(
    viewModel: AddProductViewModel = hiltViewModel(),
    onDismiss: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    if (uiState.saved) {
        LaunchedEffect(Unit) {
            viewModel.reset()
            onDismiss()
        }
        return
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 0.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 拖拽指示条
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(36.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFFA0A4AB)),
            )

            // 标题区域
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "想买什么？",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "先记下来，等合适的时候再决定。",
                    fontSize = 13.sp,
                    color = Color(0xFF8E8E93),
                )
            }

            // 商品名称输入框
            OutlinedTextField(
                value = uiState.name,
                onValueChange = viewModel::onNameChange,
                placeholder = {
                    Text(
                        text = "想买的游戏、数码产品、收藏品...",
                        color = Color(0xFF8E8E93),
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = Color(0xFFE5E5EA),
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                ),
            )

            // 商品类型 — 4列网格
            Text(
                text = "商品类型",
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
            )
            val mainCategories = ProductCategory.entries.take(8)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                mainCategories.chunked(4).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        row.forEach { cat ->
                            val selected = uiState.category == cat
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .border(
                                        border = if (selected)
                                            BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                                        else
                                            BorderStroke(0.dp, Color.Transparent),
                                        shape = RoundedCornerShape(12.dp),
                                    )
                                    .background(
                                        color = if (selected) Color(0xFFEAF4FF) else Color.Transparent,
                                        shape = RoundedCornerShape(12.dp),
                                    )
                                    .clickable { viewModel.onCategoryChange(cat) }
                                    .padding(horizontal = 4.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = cat.emoji,
                                    fontSize = 22.sp,
                                    modifier = if (selected) {
                                        Modifier.graphicsLayer {
                                            scaleX = 1.15f
                                            scaleY = 1.15f
                                        }
                                    } else {
                                        Modifier
                                    },
                                )
                                Text(
                                    text = cat.displayName,
                                    fontSize = 10.sp,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // 自定义类型
            OutlinedTextField(
                value = uiState.customCategory,
                onValueChange = viewModel::onCustomCategory,
                label = { Text("自定义类型 (可选)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = uiState.customCategory.isNotBlank() || uiState.category == ProductCategory.OTHER,
            )

            // 状态快捷选择 + 自定义状态
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "状态 (可选)",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ProductStatus.entries
                        .filter { it !in listOf(ProductStatus.OPTIONAL, ProductStatus.PURCHASED, ProductStatus.ABANDONED) }
                        .forEach { st ->
                            val selected = uiState.status == st && uiState.customStatus.isBlank()
                            StatusChip(
                                status = st,
                                modifier = Modifier
                                    .clickable { viewModel.onStatusChange(st) }
                                    .then(
                                        if (selected) Modifier.background(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                            MaterialTheme.shapes.extraLarge,
                                        ) else Modifier
                                    ),
                            )
                        }
                }

                // 自定义状态
                Text(
                    text = "自定义状态 (可选)",
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = uiState.customStatus,
                    onValueChange = viewModel::onCustomStatus,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = uiState.customStatus.isNotBlank() || uiState.status == ProductStatus.WANT_TO_BUY,
                )
            }

            // 价格区域
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "价格计划 (可选)",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = uiState.currentPrice,
                        onValueChange = viewModel::onCurrentPriceChange,
                        label = { Text("当前价格") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        prefix = { Text("¥") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = uiState.targetPrice,
                        onValueChange = viewModel::onTargetPriceChange,
                        label = { Text("目标价格") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        prefix = { Text("¥") },
                        singleLine = true,
                    )
                }
                Text(
                    text = "达到目标价时提醒我",
                    fontSize = 11.sp,
                    color = Color(0xFF8E8E93),
                )
            }

            // 底部按钮
            Button(
                onClick = viewModel::save,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                enabled = uiState.name.isNotBlank() && !uiState.isSaving,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF0A84FF),
                    contentColor = Color.White,
                    disabledContainerColor = Color(0xFFE5E5EA),
                    disabledContentColor = Color(0xFF8E8E93),
                ),
            ) {
                Text(
                    text = "加入想买清单",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
