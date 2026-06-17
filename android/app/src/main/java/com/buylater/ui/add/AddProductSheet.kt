package com.buylater.ui.add

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.buylater.domain.model.PRESET_FESTIVALS
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.ProductStatus

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddProductSheet(
    viewModel: AddProductViewModel = hiltViewModel(),
    onDismiss: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showCustomCategory by remember { mutableStateOf(false) }
    var showCustomStatus by remember { mutableStateOf(false) }

    if (uiState.saved) {
        LaunchedEffect(Unit) {
            viewModel.reset()
            onDismiss()
        }
        return
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {},
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 拖拽指示条
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(36.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFFD2D2D7)),
            )

            // 标题区域
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "想买什么？",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1C1C1E),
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
                        fontSize = 15.sp,
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF0A84FF),
                    unfocusedBorderColor = Color(0xFFD2D2D7),
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color(0xFFFBFBFD),
                ),
                textStyle = LocalTextStyle.current.copy(fontSize = 16.sp),
            )

            // 商品类型 — 4列网格
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "商品类型",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = Color(0xFF424245),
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
                                                BorderStroke(1.dp, Color(0xFF0A84FF))
                                            else
                                                BorderStroke(0.dp, Color.Transparent),
                                            shape = RoundedCornerShape(12.dp),
                                        )
                                        .background(
                                            color = if (selected) Color(0xFFEAF4FF) else Color(0xFFF5F6FA),
                                            shape = RoundedCornerShape(12.dp),
                                        )
                                        .clickable { viewModel.onCategoryChange(cat) }
                                        .padding(horizontal = 4.dp, vertical = 10.dp),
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
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = cat.displayName,
                                        fontSize = 10.sp,
                                        fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                                        color = if (selected) Color(0xFF0A84FF)
                                        else Color(0xFF424245),
                                    )
                                }
                            }
                        }
                    }
                }
                // + 添加自定义类型
                if (!showCustomCategory && uiState.customCategory.isBlank()) {
                    Text(
                        "+ 添加自定义类型",
                        fontSize = 13.sp,
                        color = Color(0xFF0A84FF),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showCustomCategory = true }
                            .padding(vertical = 4.dp),
                    )
                }
                AnimatedVisibility(visible = showCustomCategory || uiState.customCategory.isNotBlank()) {
                    OutlinedTextField(
                        value = uiState.customCategory,
                        onValueChange = viewModel::onCustomCategory,
                        placeholder = { Text("自定义类型", fontSize = 14.sp, color = Color(0xFF8E8E93)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = Color(0xFFD2D2D7),
                            unfocusedContainerColor = Color(0xFFFBFBFD),
                        ),
                        textStyle = LocalTextStyle.current.copy(fontSize = 14.sp),
                    )
                }
            }

            // 状态快捷选择
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "状态 (可选)",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = Color(0xFF424245),
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ProductStatus.entries
                        .filter { it !in listOf(ProductStatus.PURCHASED, ProductStatus.ABANDONED) }
                        .forEach { st ->
                            val selected = uiState.status == st
                            StatusChip(
                                status = st,
                                modifier = Modifier
                                    .clickable { viewModel.onStatusChange(st) }
                                    .then(
                                        if (selected) Modifier.border(
                                            1.5.dp, Color(st.color).copy(alpha = 0.5f),
                                            RoundedCornerShape(50),
                                        ) else Modifier
                                    ),
                            )
                        }
                }
                // + 添加自定义状态
                if (!showCustomStatus && uiState.customStatus.isBlank()) {
                    Text(
                        "+ 添加自定义状态",
                        fontSize = 13.sp,
                        color = Color(0xFF0A84FF),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showCustomStatus = true }
                            .padding(vertical = 4.dp),
                    )
                }
                AnimatedVisibility(visible = showCustomStatus || uiState.customStatus.isNotBlank()) {
                    OutlinedTextField(
                        value = uiState.customStatus,
                        onValueChange = viewModel::onCustomStatus,
                        placeholder = { Text("自定义状态", fontSize = 14.sp, color = Color(0xFF8E8E93)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = Color(0xFFD2D2D7),
                            unfocusedContainerColor = Color(0xFFFBFBFD),
                        ),
                        textStyle = LocalTextStyle.current.copy(fontSize = 14.sp),
                    )
                }
            }

            // 价格区域
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "价格计划 (可选)",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = Color(0xFF424245),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = uiState.currentPrice,
                        onValueChange = viewModel::onCurrentPriceChange,
                        label = { Text("当前价格", fontSize = 13.sp) },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        prefix = { Text("¥", fontSize = 15.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = Color(0xFFD2D2D7),
                            unfocusedContainerColor = Color(0xFFFBFBFD),
                        ),
                        textStyle = LocalTextStyle.current.copy(fontSize = 15.sp),
                    )
                    OutlinedTextField(
                        value = uiState.targetPrice,
                        onValueChange = viewModel::onTargetPriceChange,
                        label = { Text("目标价格", fontSize = 13.sp) },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        prefix = { Text("¥", fontSize = 15.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = Color(0xFFD2D2D7),
                            unfocusedContainerColor = Color(0xFFFBFBFD),
                        ),
                        textStyle = LocalTextStyle.current.copy(fontSize = 15.sp),
                    )
                }
                Text(
                    text = "达到目标价时提醒我",
                    fontSize = 11.sp,
                    color = Color(0xFF8E8E93),
                )
            }

            // 冷静期设置
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "冷静期 (可选)",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = Color(0xFF424245),
                )
                Text(
                    text = "设置后商品将进入冷静状态，帮你避免冲动消费",
                    fontSize = 11.sp,
                    color = Color(0xFF8E8E93),
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val coolingOptions = listOf(null, 3, 7, 14, 30)
                    coolingOptions.forEach { days ->
                        val selected = uiState.coolingDays == days
                        val label = if (days == null) "不设置" else "${days}天"
                        Box(
                            modifier = Modifier
                                .border(
                                    border = if (selected)
                                        BorderStroke(1.dp, Color(0xFF0A84FF))
                                    else
                                        BorderStroke(0.dp, Color.Transparent),
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .background(
                                    color = if (selected) Color(0xFFEAF4FF) else Color(0xFFF5F6FA),
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .clickable { viewModel.onCoolingDaysChange(days) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                                color = if (selected) Color(0xFF0A84FF) else Color(0xFF424245),
                            )
                        }
                    }
                }
            }

            // 目标购物节
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "目标购物节 (可选)",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = Color(0xFF424245),
                )
                Text(
                    text = "等到特定购物节时再决定",
                    fontSize = 11.sp,
                    color = Color(0xFF8E8E93),
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PRESET_FESTIVALS.take(6).forEach { festival ->
                        val selected = uiState.targetFestivalId == festival.id
                        Box(
                            modifier = Modifier
                                .border(
                                    border = if (selected)
                                        BorderStroke(1.dp, Color(festival.color))
                                    else
                                        BorderStroke(0.dp, Color.Transparent),
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .background(
                                    color = if (selected) Color(festival.color).copy(alpha = 0.1f) else Color(0xFFF5F6FA),
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .clickable {
                                    viewModel.onTargetFestivalChange(if (selected) null else festival.id)
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(festival.emoji, fontSize = 14.sp)
                                Text(
                                    text = festival.name,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                                    color = if (selected) Color(festival.color) else Color(0xFF424245),
                                )
                            }
                        }
                    }
                }
            }

            // 优先级
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "优先级",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = Color(0xFF424245),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    com.buylater.domain.model.Priority.entries.forEach { priority ->
                        val selected = uiState.priority == priority
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .border(
                                    border = if (selected)
                                        BorderStroke(1.dp, Color(0xFF0A84FF))
                                    else
                                        BorderStroke(0.dp, Color.Transparent),
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .background(
                                    color = if (selected) Color(0xFFEAF4FF) else Color(0xFFF5F6FA),
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .clickable { viewModel.onPriorityChange(priority) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = priority.displayName,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                                color = if (selected) Color(0xFF0A84FF) else Color(0xFF424245),
                            )
                        }
                    }
                }
            }

            // 标签（逗号分隔）
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "标签 (可选)",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = Color(0xFF424245),
                )
                OutlinedTextField(
                    value = uiState.tags,
                    onValueChange = viewModel::onTagsChange,
                    placeholder = { Text("用逗号分隔，如：游戏,Steam,限定版", fontSize = 13.sp, color = Color(0xFF8E8E93)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = Color(0xFFD2D2D7),
                        unfocusedContainerColor = Color(0xFFFBFBFD),
                    ),
                    textStyle = LocalTextStyle.current.copy(fontSize = 14.sp),
                )
            }

            // 系列名称
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "系列名称 (可选)",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = Color(0xFF424245),
                )
                OutlinedTextField(
                    value = uiState.seriesName,
                    onValueChange = viewModel::onSeriesNameChange,
                    placeholder = { Text("如：塞尔达系列、Apple生态", fontSize = 13.sp, color = Color(0xFF8E8E93)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = Color(0xFFD2D2D7),
                        unfocusedContainerColor = Color(0xFFFBFBFD),
                    ),
                    textStyle = LocalTextStyle.current.copy(fontSize = 14.sp),
                )
            }

            // 提醒日期
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "提醒日期 (可选)",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = Color(0xFF424245),
                )
                OutlinedTextField(
                    value = uiState.reminderDate,
                    onValueChange = viewModel::onReminderDateChange,
                    placeholder = { Text("格式：2026-12-31", fontSize = 13.sp, color = Color(0xFF8E8E93)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = Color(0xFFD2D2D7),
                        unfocusedContainerColor = Color(0xFFFBFBFD),
                    ),
                    textStyle = LocalTextStyle.current.copy(fontSize = 14.sp),
                )
                Text(
                    text = "到日期时会提醒你重新决策",
                    fontSize = 11.sp,
                    color = Color(0xFF8E8E93),
                )
            }

            // 保存按钮（固定在底部，留出安全区）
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
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsBottomHeight(WindowInsets.navigationBars)
            )
        }
    }
}
