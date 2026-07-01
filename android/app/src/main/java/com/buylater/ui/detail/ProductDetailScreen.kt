package com.buylater.ui.detail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.buylater.core.theme.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.core.design.EmptyState
import com.buylater.core.design.InfoRow
import com.buylater.core.design.SectionCard
import com.buylater.core.design.StatusChip
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.util.*
import com.buylater.domain.model.PRESET_FESTIVALS
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.ProductStatus
import com.buylater.ui.detail.components.CoolingBadge
import com.buylater.ui.detail.components.ProductDetailSkeleton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
    productId: String,
    onBack: () -> Unit,
    viewModel: ProductDetailViewModel = hiltViewModel(),
) {
    LaunchedEffect(productId) { viewModel.loadProduct(productId) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showFestivalMenu by rememberSaveable { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    val scrollProgress by remember {
        derivedStateOf {
            (scrollState.value / 20f).coerceIn(0f, 1f)
        }
    }
    val topBarElevation by animateDpAsState(
        targetValue = if (scrollProgress > 0f) 4.dp else 0.dp,
        animationSpec = AnimationTokens.tweenFast(),
        label = "topBarElevation",
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // ===== 顶部固定栏：置于最顶部，标题居中 =====
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shadowElevation = topBarElevation,
                color = MaterialTheme.colorScheme.surface,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp),
                ) {
                    // 返回按钮（左侧）
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回",
                            modifier = Modifier.size(22.dp),
                            tint = BuyLaterAccent,
                        )
                    }

                    // 标题（居中）
                    Text(
                        "商品详情",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BuyLaterFg,
                        modifier = Modifier.align(Alignment.Center),
                    )

                    // 编辑按钮（右侧）
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .widthIn(min = 44.dp)
                            .height(44.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        TextButton(
                            onClick = viewModel::toggleEditMode,
                            contentPadding = PaddingValues(horizontal = 4.dp),
                        ) {
                            Text(
                                if (uiState.editMode) "完成" else "编辑",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = BuyLaterAccent,
                            )
                        }
                    }
                }
            }

            // ===== 可滚动内容 =====
            if (uiState.isLoading) {
                ProductDetailSkeleton(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                )
            } else if (uiState.errorMessage != null) {
                EmptyState(
                    icon = "🔍",
                    message = uiState.errorMessage!!,
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                )
            } else if (uiState.product != null) {
                val product = uiState.product!!

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(scrollState),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        // ===== Hero 区域 - 紧凑布局 =====
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            // 大图标
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(18.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(getCategoryEmoji(product.categoryId), fontSize = 32.sp)
                            }
                            // 商品名
                            Text(
                                product.title,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                lineHeight = 26.sp,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            // 状态 + 类型行
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                StatusChip(status = product.status)
                                Text(
                                    ProductCategory.fromId(product.categoryId).displayName,
                                    fontSize = 13.sp,
                                    color = BuyLaterMuted,
                                )
                                val tagInfo = product.festivalId?.let { fid ->
                                    PRESET_FESTIVALS.find { it.id == fid }?.name
                                } ?: product.tags.firstOrNull()
                                if (tagInfo != null) {
                                    Text(
                                        "· $tagInfo",
                                        fontSize = 13.sp,
                                        color = BuyLaterMuted,
                                    )
                                }
                            }
                        }

                        // 冷静期
                        val cooling = calculateCooling(product.coolingStartAt, product.coolingEndAt)
                        if (cooling != null) {
                            CoolingBadge(remaining = cooling)
                        }

                        // "已达到目标价" 横幅
                        if (product.isPriceReached) {
                            PriceReachedBanner()
                        }

                        // ===== 基本信息卡片 =====
                        SectionCard(title = "基本信息") {
                            InfoRow("商品类型", "${getCategoryEmoji(product.categoryId)} ${ProductCategory.fromId(product.categoryId).displayName}")
                            InfoRow("状态", product.status.displayName)
                            InfoRow("优先级", product.priority.displayName)
                        }

                        // ===== 价格信息卡片 =====
                        SectionCard(title = "价格计划") {
                            InfoRow(
                                "当前价格",
                                if (product.currentPrice != null) formatPrice(product.currentPrice) else "未设置"
                            )
                            InfoRow(
                                "目标价格",
                                if (product.targetPrice != null) formatPrice(product.targetPrice) else "未设置"
                            )
                            // 显示价格决策信息
                            val priceGap = product.priceGap
                            if (priceGap != null && priceGap > 0) {
                                InfoRow(
                                    "还差",
                                    "¥${String.format("%.2f", priceGap)}",
                                    valueColor = BuyLaterAccent
                                )
                            }
                            val priceDropPercent = product.priceDropPercent
                            if (priceDropPercent != null && priceDropPercent > 0) {
                                InfoRow(
                                    "降价目标",
                                    "${priceDropPercent}%",
                                    valueColor = BuyLaterAccent
                                )
                            }
                            if (product.status == ProductStatus.PURCHASED && product.purchasedPrice != null) {
                                InfoRow("实际购买价", formatPrice(product.purchasedPrice))
                            }
                        }

                        // ===== 标签卡片 =====
                        if (product.tags.isNotEmpty() || product.festivalId != null) {
                            SectionCard(title = "标签") {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    product.tags.forEach { tag ->
                                        DetailTagChip(tag)
                                    }
                                    product.festivalId?.let { fid ->
                                        val f = PRESET_FESTIVALS.find { it.id == fid }
                                        if (f != null) DetailTagChip(f.name)
                                    }
                                }
                            }
                        }

                        // ===== 时间信息卡片 =====
                        SectionCard(title = "时间计划") {
                            InfoRow("提醒日期", formatDate(product.reminderDate))
                            if (product.coolingStartAt != null && product.coolingEndAt != null) {
                                val days = java.time.temporal.ChronoUnit.DAYS.between(product.coolingStartAt, product.coolingEndAt)
                                InfoRow("冷静期", "$days 天")
                            }
                            if (product.seriesName != null) {
                                InfoRow("所属系列", product.seriesName)
                            }
                        }

                        // ===== 备注卡片 =====
                        if (product.note != null) {
                            SectionCard(title = "备注") {
                                Text(
                                    product.note,
                                    fontSize = 14.sp,
                                    color = BuyLaterFg,
                                    lineHeight = 20.sp,
                                )
                            }
                        }

                        // ===== 记录信息卡片 =====
                        SectionCard(title = "记录信息") {
                            InfoRow("创建时间", formatDate(product.createdAt))
                            InfoRow("最后修改", relativeTime(product.updatedAt))
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                // ===== 底部操作栏 =====
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val canAct = product.status !in listOf(
                            ProductStatus.PURCHASED,
                            ProductStatus.ABANDONED,
                        )

                        if (canAct) {
                            // 对活跃商品：主要操作 购买 + 放弃
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Button(
                                    onClick = { viewModel.markPurchased(null) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = BuyLaterAccent,
                                    ),
                                ) {
                                    Text(
                                        "标记已购买",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = BuyLaterAccentOn,
                                    )
                                }
                                OutlinedButton(
                                    onClick = viewModel::toggleAbandonDialog,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp, BuyLaterAccent,
                                    ),
                                ) {
                                    Text(
                                        "标记已放弃",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = BuyLaterAccent,
                                    )
                                }
                            }

                            // 次要操作：再次冷静 + 继续等待 + 设置购物节
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { viewModel.reCool(7) },
                                    modifier = Modifier.weight(1f).height(40.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, StatusCooling),
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                ) {
                                    Text("再冷静 7 天", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = StatusCooling)
                                }
                                OutlinedButton(
                                    onClick = viewModel::continueWaiting,
                                    modifier = Modifier.weight(1f).height(40.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, StatusWaitPrice),
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                ) {
                                    Text("继续等待", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = StatusWaitPrice)
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    OutlinedButton(
                                        onClick = { showFestivalMenu = true },
                                        modifier = Modifier.fillMaxWidth().height(40.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, StatusWaitFestival),
                                        contentPadding = PaddingValues(horizontal = 12.dp),
                                    ) {
                                        Text("等购物节", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = StatusWaitFestival)
                                    }
                                    DropdownMenu(expanded = showFestivalMenu, onDismissRequest = { showFestivalMenu = false }) {
                                        PRESET_FESTIVALS.take(6).forEach { festival ->
                                            DropdownMenuItem(
                                                text = {
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                        Text(festival.emoji, fontSize = 16.sp)
                                                        Text(festival.name, fontSize = 14.sp)
                                                    }
                                                },
                                                onClick = { viewModel.setTargetFestival(festival.id); showFestivalMenu = false },
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            // 对已购/已放弃商品：显示"重新想买"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                OutlinedButton(
                                    onClick = viewModel::wantAgain,
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, BuyLaterAccent),
                                ) {
                                    Text(
                                        "重新想买",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = BuyLaterAccent,
                                    )
                                }
                                OutlinedButton(
                                    onClick = viewModel::toggleDeleteConfirm,
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, BuyLaterDestructive),
                                ) {
                                    Text(
                                        "删除商品",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = BuyLaterDestructive,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 放弃原因弹窗
    if (uiState.showAbandonDialog) {
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = viewModel::toggleAbandonDialog,
            title = { Text("放弃原因（可选）") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    placeholder = { Text("如：价格太贵、不急需等", fontSize = 14.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.markAbandoned(reason.takeIf { it.isNotBlank() })
                    viewModel.toggleAbandonDialog()
                }) {
                    Text("确认放弃", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::toggleAbandonDialog) {
                    Text("取消")
                }
            },
        )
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

// ===== 详情页内部组件 =====

@Composable
private fun PriceReachedBanner() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(BuyLaterAccent.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("🎯", fontSize = 22.sp)
        Column {
            Text(
                "已达到目标价！",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = BuyLaterAccent,
            )
            Text(
                "当前价格已低于目标价，可以考虑购买",
                fontSize = 12.sp,
                color = BuyLaterAccent.copy(alpha = 0.7f),
            )
        }
    }
}

// 已废弃：使用 core/design/SectionCard.kt 中的 SectionCard 和 InfoRow

@Composable
private fun DetailTagChip(text: String) {
        Text(
            text = text,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(18.dp))
                .padding(horizontal = 12.dp, vertical = 5.dp),
        )
}
