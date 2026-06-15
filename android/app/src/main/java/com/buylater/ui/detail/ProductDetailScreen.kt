package com.buylater.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.core.design.EmptyState
import com.buylater.core.design.StatusChip
import com.buylater.core.util.*
import com.buylater.domain.model.PRESET_FESTIVALS
import com.buylater.domain.model.ProductStatus
import com.buylater.ui.detail.components.CoolingBadge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
    productId: String,
    onBack: () -> Unit,
    viewModel: ProductDetailViewModel = hiltViewModel(),
) {
    LaunchedEffect(productId) { viewModel.loadProduct(productId) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("商品详情") },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("← 返回") }
                },
                actions = {
                    TextButton(onClick = viewModel::toggleEditMode) {
                        Text(if (uiState.editMode) "完成" else "编辑")
                    }
                },
            )
        },
        bottomBar = {
            if (uiState.product != null && !uiState.editMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .windowInsetsPadding(WindowInsets.navigationBars),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Button(
                        onClick = { viewModel.markPurchased(null) },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF0071E3),
                        ),
                        enabled = uiState.product!!.status !in listOf(
                            ProductStatus.PURCHASED,
                            ProductStatus.ABANDONED,
                        ),
                    ) { Text("标记已购买") }
                    OutlinedButton(
                        onClick = viewModel::markAbandoned,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        enabled = uiState.product!!.status !in listOf(
                            ProductStatus.PURCHASED,
                            ProductStatus.ABANDONED,
                        ),
                    ) { Text("标记已放弃") }
                }
            }
        },
    ) { padding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else if (uiState.errorMessage != null) {
            EmptyState(
                icon = "🔍",
                message = uiState.errorMessage!!,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            )
        } else if (uiState.product != null) {
            val product = uiState.product!!
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // ===== 商品头部卡片 =====
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .background(Color(0xFFF5F6FA), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(product.category.emoji, fontSize = 28.sp)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            product.name,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 26.sp,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            StatusChip(status = product.status)
                            Text("·", fontSize = 13.sp, color = Color(0xFF8E8E93))
                            Text(
                                product.category.displayName,
                                fontSize = 13.sp,
                                color = Color(0xFF8E8E93),
                            )
                            val tagInfo = product.festivalTags.firstOrNull()?.let { fid ->
                                PRESET_FESTIVALS.find { it.id == fid }?.name
                            } ?: product.tags.firstOrNull()
                            if (tagInfo != null) {
                                Text("·", fontSize = 13.sp, color = Color(0xFF8E8E93))
                                Text(tagInfo, fontSize = 13.sp, color = Color(0xFF8E8E93))
                            }
                        }
                    }
                }

                // 冷静期
                val cooling = calculateCooling(product.coolingStart, product.coolingDays)
                if (cooling != null) {
                    CoolingBadge(remaining = cooling)
                }

                // ===== 基本信息 =====
                SectionCard {
                    SectionTitle("基本信息")
                    Spacer(modifier = Modifier.height(8.dp))
                    InfoRow("商品类型", "${product.category.emoji} ${product.category.displayName}")
                    Spacer(modifier = Modifier.height(8.dp))
                    InfoRow("状态", product.status.displayName)
                    Spacer(modifier = Modifier.height(8.dp))
                    InfoRow("优先级", "⭐".repeat(product.priority))
                }

                // ===== 价格信息 =====
                SectionCard {
                    SectionTitle("价格信息")
                    Spacer(modifier = Modifier.height(8.dp))
                    InfoRow("当前价格", formatPrice(product.currentPrice))
                    Spacer(modifier = Modifier.height(8.dp))
                    InfoRow("目标价格", formatPrice(product.targetPrice))
                    if (product.status == ProductStatus.PURCHASED && product.actualPrice != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        InfoRow("实际购买价", formatPrice(product.actualPrice))
                    }
                    if (product.isPriceReached) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = Color(0xFF0071E3).copy(alpha = 0.08f),
                            ),
                        ) {
                            Text(
                                "已达到目标价！当前价格已低于目标价，可以考虑购买",
                                modifier = Modifier.padding(12.dp),
                                fontSize = 13.sp,
                            )
                        }
                    }
                }

                // ===== 标签 =====
                SectionCard {
                    SectionTitle("标签")
                    Spacer(modifier = Modifier.height(8.dp))
                    if (product.tags.isEmpty() && product.festivalTags.isEmpty()) {
                        Text(
                            "无标签",
                            fontSize = 14.sp,
                            color = Color(0xFF8E8E93),
                        )
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            product.tags.forEach { tag ->
                                DetailTagChip(tag)
                            }
                            product.festivalTags.forEach { fid ->
                                val f = PRESET_FESTIVALS.find { it.id == fid }
                                if (f != null) DetailTagChip(f.name)
                            }
                        }
                    }
                }

                // ===== 时间信息 =====
                SectionCard {
                    SectionTitle("时间信息")
                    Spacer(modifier = Modifier.height(8.dp))
                    InfoRow("目标购买日期", formatDate(product.targetDate))
                    Spacer(modifier = Modifier.height(8.dp))
                    InfoRow("发售日", formatDate(product.releaseDate))
                    if (product.coolingDays != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        InfoRow("冷静期", "${product.coolingDays} 天")
                    }
                    if (product.series != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        InfoRow("所属系列", product.series!!)
                    }
                }

                // ===== 备注 =====
                SectionCard {
                    SectionTitle("备注")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        product.note ?: "无备注",
                        fontSize = 14.sp,
                        color = if (product.note != null) Color(0xFF1C1C1E)
                        else Color(0xFF8E8E93),
                    )
                }

                // ===== 记录信息 =====
                SectionCard {
                    SectionTitle("记录信息")
                    Spacer(modifier = Modifier.height(8.dp))
                    InfoRow("创建时间", formatDate(product.createdAt))
                    Spacer(modifier = Modifier.height(8.dp))
                    InfoRow("最后修改", relativeTime(product.updatedAt))
                }
            }
        }

        // 删除确认弹窗
        if (uiState.showDeleteConfirm) {
            AlertDialog(
                onDismissRequest = viewModel::toggleDeleteConfirm,
                title = { Text("确认删除") },
                text = { Text("删除后无法恢复，确定要删除这件商品吗？") },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.deleteProduct()
                        onBack()
                    }) {
                        Text("删除", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::toggleDeleteConfirm) {
                        Text("取消")
                    }
                },
            )
        }
    }
}

// ===== 详情页内部组件 =====

@Composable
private fun SectionCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        title,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = Color(0xFF8E8E93),
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, fontSize = 13.sp, color = Color(0xFF8E8E93))
        Text(value, fontSize = 14.sp, color = Color(0xFF1C1C1E))
    }
}

@Composable
private fun DetailTagChip(text: String) {
    Text(
        text = text,
        fontSize = 12.sp,
        color = Color(0xFF1C1C1E),
        modifier = Modifier
            .background(Color(0xFFF2F2F7), RoundedCornerShape(18.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}
