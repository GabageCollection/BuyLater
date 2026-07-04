package com.buylater.ui.detail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Color
import com.buylater.core.theme.*
import com.buylater.core.util.*
import com.buylater.domain.model.PRESET_FESTIVALS
import com.buylater.domain.model.Product
import com.buylater.domain.model.Priority
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.ProductStatus
import com.buylater.ui.detail.components.CoolingBadge
import com.buylater.ui.detail.components.ProductDetailSkeleton
import com.buylater.ui.wishlist.parseColorHex

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProductDetailScreen(
    productId: String,
    onBack: () -> Unit,
    viewModel: ProductDetailViewModel = hiltViewModel(),
) {
    LaunchedEffect(productId) { viewModel.loadProduct(productId) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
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

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // ===== 顶部栏 =====
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shadowElevation = topBarElevation,
                color = AppWarmBg,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp),
                ) {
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
                            tint = AppFg,
                        )
                    }
                    Text(
                        "商品详情",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppFg,
                        modifier = Modifier.align(Alignment.Center),
                    )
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
                                color = AppAccentStrong,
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
                        .verticalScroll(scrollState)
                        .background(AppWarmBg),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // ===== 顶部信息：紧凑图标 + 标题 + 状态 =====
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .background(AppSubtleBg, RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(getCategoryEmoji(product.categoryId), fontSize = 26.sp)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    product.title,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppFg,
                                    lineHeight = 25.sp,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    StatusChip(status = product.status)
                                    Text(
                                        "${Priority.fromId(product.priority.id).displayName} · ${ProductCategory.fromId(product.categoryId).displayName}",
                                        fontSize = 13.sp,
                                        color = AppFgMuted,
                                    )
                                }
                            }
                        }

                        // ===== 为什么想买 =====
                        SectionCard(title = "为什么想买？") {
                            if (product.reason.isNullOrBlank()) {
                                Text(
                                    "还没有记录购买动机。想一想：是什么让你想拥有它？",
                                    fontSize = 14.sp,
                                    color = AppFgMuted,
                                    lineHeight = 20.sp,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            } else {
                                Text(
                                    product.reason,
                                    fontSize = 15.sp,
                                    color = AppFg,
                                    lineHeight = 22.sp,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        // ===== 价格与购买条件 =====
                        SectionCard(title = "什么时候该买？") {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                InfoRow(
                                    label = "当前价格",
                                    value = if (product.currentPrice != null) formatPrice(product.currentPrice) else "未设置",
                                )
                                InfoRow(
                                    label = "目标价格",
                                    value = if (product.targetPrice != null) formatPrice(product.targetPrice) else "未设置",
                                )
                                val priceGap = product.priceGap
                                if (priceGap != null && priceGap > 0) {
                                    InfoRow(
                                        label = "距离目标还差",
                                        value = "${String.format("%.0f", priceGap)} 元",
                                        valueColor = AppFgMuted,
                                    )
                                } else if (product.isPriceReached) {
                                    InfoRow(
                                        label = "价格状态",
                                        value = "已达到目标价 🎯",
                                        valueColor = AppAccentStrong,
                                    )
                                }
                                val festivalName = product.festivalId?.let { fid ->
                                    PRESET_FESTIVALS.find { it.id == fid }?.name
                                }
                                InfoRow(
                                    label = "购物节",
                                    value = festivalName ?: "未设置",
                                    valueColor = if (festivalName != null) AppAccentStrong else AppFgMuted,
                                )
                                InfoRow(
                                    label = "提醒日期",
                                    value = formatDate(product.reminderDate),
                                )
                                val cooling = calculateCooling(product.coolingStartAt, product.coolingEndAt)
                                if (cooling != null) {
                                    InfoRow(
                                        label = "冷静期",
                                        value = if (cooling.expired) "已结束" else "剩余 ${cooling.days} 天 ${cooling.hours} 小时",
                                        valueColor = if (cooling.expired) AppAccentStrong else AppFgSecondary,
                                    )
                                }
                            }
                        }

                        // ===== 现在该不该买？ =====
                        DecisionSummaryCard(product = product)

                        // ===== 所属清单 =====
                        val listNames = remember(product.listIds, uiState.availableLists) {
                            product.listIds.mapNotNull { id ->
                                uiState.availableLists.find { it.id == id }
                            }
                        }
                        if (listNames.isNotEmpty()) {
                            SectionCard(title = "所属清单") {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    listNames.forEach { list ->
                                        DetailListChip(list.name)
                                    }
                                }
                            }
                        }

                        // ===== 标签与备注 =====
                        if (product.tags.isNotEmpty()) {
                            SectionCard(title = "标签") {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    product.tags.forEach { tag ->
                                        DetailTagChip(tag)
                                    }
                                }
                            }
                        }
                        if (product.note != null) {
                            SectionCard(title = "备注") {
                                Text(
                                    product.note,
                                    fontSize = 14.sp,
                                    color = AppFg,
                                    lineHeight = 20.sp,
                                )
                            }
                        }

                        // ===== 记录信息 =====
                        SectionCard(title = "记录") {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                InfoRow("创建时间", formatDate(product.createdAt))
                                InfoRow("最后修改", relativeTime(product.updatedAt))
                                if (product.status == ProductStatus.PURCHASED && product.purchasedAt != null) {
                                    InfoRow("购买时间", formatDate(product.purchasedAt))
                                    InfoRow("实际购买价", formatPrice(product.purchasedPrice))
                                }
                                if (product.status == ProductStatus.ABANDONED) {
                                    InfoRow("放弃原因", product.abandonedReason ?: "未填写")
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                // ===== 底部操作栏 =====
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shadowElevation = 0.dp,
                    color = AppCardBg,
                    tonalElevation = 0.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(AppCardBg)
                            .border(
                                width = 1.dp,
                                color = AppBorder,
                                shape = RoundedCornerShape(
                                    topStart = 20.dp,
                                    topEnd = 20.dp,
                                ),
                            )
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val canAct = product.status !in listOf(
                            ProductStatus.PURCHASED,
                            ProductStatus.ABANDONED,
                        )

                        if (canAct) {
                            // 主要操作：购买 + 放弃
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Button(
                                    onClick = { viewModel.markPurchased(null) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AppFg,
                                        contentColor = AppCardBg,
                                    ),
                                ) {
                                    Text(
                                        "标记已购买",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = AppCardBg,
                                    )
                                }
                                OutlinedButton(
                                    onClick = viewModel::toggleAbandonDialog,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp),
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(
                                        1.dp, AppBorder,
                                    ),
                                ) {
                                    Text(
                                        "标记已放弃",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = AppFgSecondary,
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
                                    modifier = Modifier.weight(1f).height(42.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, AppBorder),
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                ) {
                                    Text("再冷静 7 天", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = AppFgSecondary)
                                }
                                OutlinedButton(
                                    onClick = viewModel::continueWaiting,
                                    modifier = Modifier.weight(1f).height(42.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, AppBorder),
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                ) {
                                    Text("继续等待", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = AppFgSecondary)
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    FestivalDropdownMenu(
                                        onFestivalSelected = viewModel::setTargetFestival,
                                    )
                                }
                            }
                        } else {
                            // 对已购/已放弃商品
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                OutlinedButton(
                                    onClick = viewModel::wantAgain,
                                    modifier = Modifier.weight(1f).height(50.dp),
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(1.dp, AppAccent),
                                ) {
                                    Text(
                                        "重新想买",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = AppAccentStrong,
                                    )
                                }
                                OutlinedButton(
                                    onClick = viewModel::toggleDeleteConfirm,
                                    modifier = Modifier.weight(1f).height(50.dp),
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(1.dp, AppBorder),
                                ) {
                                    Text(
                                        "删除商品",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = AppFgSecondary,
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
                    Text("确认放弃", color = AppAccentStrong)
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
                    Text("删除", color = AppAccentStrong)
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

// ===== 决策总结卡片：现在该不该买？ =====
@Composable
private fun DecisionSummaryCard(product: Product, modifier: Modifier = Modifier) {
    val (emoji, title, subtitle, accent) = when {
        product.status == ProductStatus.PURCHASED ->
            Quad("✅", "已购买", "这件商品已经购买完成", AppFg)
        product.status == ProductStatus.ABANDONED ->
            Quad("🗑️", "已放弃", product.abandonedReason ?: "已经决定不买", AppFgMuted)
        product.isPriceReached ->
            Quad("🎯", "可以考虑购买", "当前价格已达到或低于目标价", AppAccentStrong)
        calculateCooling(product.coolingStartAt, product.coolingEndAt)?.expired == false ->
            Quad("🧊", "还在冷静期", "先不急着决定，等冷静期结束再评估", AppFgSecondary)
        product.targetPrice != null && product.currentPrice != null && product.currentPrice > product.targetPrice ->
            Quad("⏳", "再等等", "还没达到目标价，可以继续关注价格", AppFgSecondary)
        product.festivalId != null ->
            Quad("🎉", "等购物节", "可以等到购物节再决定", AppFgSecondary)
        product.reminderDate != null ->
            Quad("🔔", "已设提醒", "到提醒日期再来看", AppFgSecondary)
        else ->
            Quad("🤔", "暂无明确条件", "可以设置目标价或提醒日期，帮助自己做决定", AppFgMuted)
    }

    SectionCard(title = "现在该不该买？", modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(AppSubtleBg, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(emoji, fontSize = 24.sp)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accent,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        subtitle,
                        fontSize = 13.sp,
                        color = AppFgMuted,
                        lineHeight = 18.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun FestivalDropdownMenu(
    onFestivalSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth().height(42.dp),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, AppBorder),
            contentPadding = PaddingValues(horizontal = 12.dp),
        ) {
            Text("等购物节", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = AppFgSecondary)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            PRESET_FESTIVALS.take(6).forEach { festival ->
                DropdownMenuItem(
                    text = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(festival.emoji, fontSize = 16.sp)
                            Text(festival.name, fontSize = 14.sp)
                        }
                    },
                    onClick = {
                        onFestivalSelected(festival.id)
                        expanded = false
                    },
                )
            }
        }
    }
}

private data class Quad(
    val emoji: String,
    val title: String,
    val subtitle: String,
    val accent: Color,
)

@Composable
private fun DetailTagChip(text: String) {
    Text(
        text = text,
        fontSize = 12.sp,
        color = AppFg,
        modifier = Modifier
            .background(AppSubtleBg, RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 5.dp),
    )
}

@Composable
private fun DetailListChip(name: String) {
    Text(
        text = "📝 $name",
        fontSize = 12.sp,
        color = AppFgSecondary,
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(AppSubtleBg)
            .padding(horizontal = 12.dp, vertical = 5.dp),
    )
}
