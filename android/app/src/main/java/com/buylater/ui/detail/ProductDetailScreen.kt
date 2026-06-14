package com.buylater.ui.detail

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.core.design.AppTag
import com.buylater.core.design.EmptyState
import com.buylater.core.util.*
import com.buylater.domain.model.PRESET_FESTIVALS
import com.buylater.domain.model.ProductStatus
import com.buylater.ui.detail.components.CoolingBadge
import com.buylater.ui.detail.components.DetailHero
import com.buylater.ui.detail.components.DetailRow
import com.buylater.ui.detail.components.DetailSection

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
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { viewModel.markPurchased(null) },
                        modifier = Modifier.weight(1f),
                        enabled = uiState.product!!.status !in listOf(
                            ProductStatus.PURCHASED,
                            ProductStatus.ABANDONED,
                        ),
                    ) { Text("标记已购买") }
                    OutlinedButton(
                        onClick = viewModel::markAbandoned,
                        modifier = Modifier.weight(1f),
                        enabled = uiState.product!!.status !in listOf(
                            ProductStatus.PURCHASED,
                            ProductStatus.ABANDONED,
                        ),
                    ) { Text("标记已放弃") }
                    OutlinedButton(
                        onClick = viewModel::toggleDeleteConfirm,
                        modifier = Modifier.weight(0.5f),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                    ) { Text("删除") }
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
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                // Hero
                DetailHero(product = product)

                Spacer(modifier = Modifier.height(16.dp))

                // 冷静期
                val cooling = calculateCooling(product.coolingStart, product.coolingDays)
                if (cooling != null) {
                    CoolingBadge(remaining = cooling)
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // 基本信息
                DetailSection(title = "基本信息") {
                    DetailRow(
                        label = "商品类型",
                        value = "${product.category.emoji} ${product.category.displayName}",
                    )
                    DetailRow(label = "状态", value = product.status.displayName)
                    DetailRow(label = "优先级", value = "⭐".repeat(product.priority))
                }

                // 价格信息
                DetailSection(title = "价格信息") {
                    DetailRow(label = "当前价格", value = formatPrice(product.currentPrice))
                    DetailRow(label = "目标价格", value = formatPrice(product.targetPrice))
                    if (product.status == ProductStatus.PURCHASED && product.actualPrice != null) {
                        DetailRow(label = "实际购买价", value = formatPrice(product.actualPrice))
                    }
                    if (product.isPriceReached) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                            ),
                        ) {
                            Text(
                                "🎯 已达到目标价！当前价格已低于目标价，可以考虑购买",
                                modifier = Modifier.padding(12.dp),
                                fontSize = 13.sp,
                            )
                        }
                    }
                }

                // 标签
                DetailSection(title = "标签") {
                    if (product.tags.isEmpty() && product.festivalTags.isEmpty()) {
                        Text(
                            "无标签",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            product.tags.forEach { AppTag(text = it) }
                            product.festivalTags.forEach { fid ->
                                val f = PRESET_FESTIVALS.find { it.id == fid }
                                if (f != null) AppTag(text = f.name)
                            }
                        }
                    }
                }

                // 时间信息
                DetailSection(title = "时间信息") {
                    DetailRow(label = "目标购买日期", value = formatDate(product.targetDate))
                    DetailRow(label = "发售日", value = formatDate(product.releaseDate))
                    if (product.coolingDays != null) {
                        DetailRow(label = "冷静期", value = "${product.coolingDays} 天")
                    }
                    if (product.series != null) {
                        DetailRow(label = "所属系列", value = product.series!!)
                    }
                }

                // 备注
                DetailSection(title = "备注") {
                    Text(
                        product.note ?: "无备注",
                        fontSize = 14.sp,
                        color = if (product.note != null) MaterialTheme.colorScheme.onBackground
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // 记录信息
                DetailSection(title = "记录信息") {
                    DetailRow(label = "创建时间", value = formatDate(product.createdAt))
                    DetailRow(label = "最后修改", value = relativeTime(product.updatedAt))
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
