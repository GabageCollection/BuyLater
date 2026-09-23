package com.buylater.ui.detail

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.core.design.EmptyState
import com.buylater.core.design.Dimens
import com.buylater.core.design.sharedProductIcon
import com.buylater.core.design.InfoRow
import com.buylater.core.design.SectionCard
import com.buylater.core.design.StatusChip
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.design.animation.pressableClickable
import com.buylater.core.theme.*
import com.buylater.core.util.*
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.getAvailableActions
import com.buylater.ui.detail.components.DetailActionBar
import com.buylater.ui.detail.components.DetailChip
import com.buylater.ui.detail.components.ProductDetailSkeleton
import com.buylater.ui.add.AppTextField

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

    // 决策动作的 Snackbar 反馈
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    val product = uiState.product
    val actions = remember(product) { product?.let { getAvailableActions(it) } ?: emptyList() }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // ===== 顶部栏（与其余二级页统一：TopAppBar + 44dp 返回按钮） =====
            TopAppBar(
                // 标题留空：正文首行已是商品名，避免重复
                title = {},
                navigationIcon = {
                    Box(
                        modifier = Modifier
                            .size(Dimens.TopActionSize)
                            .clip(CircleShape)
                            .pressableClickable(onClick = onBack, haptic = false),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回",
                            modifier = Modifier.size(22.dp),
                            tint = AppFg,
                        )
                    }
                },
                actions = {
                    Box(
                        modifier = Modifier
                            .widthIn(min = Dimens.TopActionSize)
                            .height(Dimens.TopActionSize),
                        contentAlignment = Alignment.Center,
                    ) {
                        TextButton(
                            onClick = viewModel::toggleEditMode,
                            contentPadding = PaddingValues(horizontal = 4.dp),
                        ) {
                            Text(
                                if (uiState.editMode) "完成" else "编辑",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = AppAccentStrong,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AppWarmBg,
                    scrolledContainerColor = AppWarmBg,
                ),
            )

            // ===== 可滚动内容 =====
            val contentKey = when {
                uiState.isLoading -> 0
                uiState.errorMessage != null -> 1
                product != null -> 2
                else -> 1
            }
            // 加载 / 错误 / 内容三态淡入淡出，替代瞬时硬切
            AnimatedContent(
                targetState = contentKey,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                transitionSpec = {
                    fadeIn(AnimationTokens.fadeIn()) togetherWith fadeOut(AnimationTokens.tweenStandard())
                },
                label = "detailContent",
            ) { key ->
                if (key == 0) {
                    ProductDetailSkeleton(modifier = Modifier.fillMaxSize())
                } else if (key == 1) {
                    EmptyState(
                        icon = "🔍",
                        message = uiState.errorMessage ?: "找不到该商品",
                        modifier = Modifier.fillMaxSize(),
                    )
                } else if (product != null) {
                    Column(modifier = Modifier.fillMaxSize()) {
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
                                    .sharedProductIcon(product.id)
                                    .size(52.dp)
                                    .background(AppSubtleBg, RoundedCornerShape(IconTileCorner)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = product.title.take(1),
                                    style = MaterialTheme.typography.displaySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppFgSecondary,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    product.title,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppFg,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    StatusChip(status = product.status)
                                    Text(
                                        "${product.priority.displayName} · ${ProductCategory.fromId(product.categoryId).displayName}",
                                        style = MaterialTheme.typography.bodySmall,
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
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Normal,
                                    color = AppFgMuted,
                                    lineHeight = 20.sp,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            } else {
                                Text(
                                    product.reason,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AppFg,
                                    lineHeight = 22.sp,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        // ===== 价格与购买条件（空值字段不渲染对应行，全部为空则整卡不渲染） =====
                        val festival = product.festivalId?.let { fid ->
                            uiState.availableFestivals.find { it.id == fid }
                        }
                        val cooling = calculateCooling(product.coolingStartAt, product.coolingEndAt)
                        val hasBuyCondition = product.currentPrice != null ||
                            product.targetPrice != null ||
                            festival != null ||
                            product.reminderDate != null ||
                            cooling != null ||
                            !product.platform.isNullOrBlank() ||
                            !product.url.isNullOrBlank()
                        if (hasBuyCondition) {
                            SectionCard(title = "什么时候该买？") {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                product.currentPrice?.let { current ->
                                    InfoRow(
                                        label = "当前价格",
                                        value = formatPrice(current),
                                    )
                                }
                                product.targetPrice?.let { target ->
                                    InfoRow(
                                        label = "目标价格",
                                        value = formatPrice(target),
                                    )
                                }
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
                                        value = "已达到目标价",
                                        valueColor = AppAccentStrong,
                                    )
                                }
                                festival?.let {
                                    InfoRow(
                                        label = "购物节",
                                        value = "${it.name} · ${formatFestivalDate(it.date)}",
                                        valueColor = AppAccentStrong,
                                    )
                                }
                                product.reminderDate?.let { reminder ->
                                    InfoRow(
                                        label = "提醒日期",
                                        value = formatDate(reminder),
                                    )
                                }
                                if (cooling != null) {
                                    InfoRow(
                                        label = "冷静期",
                                        value = if (cooling.expired) "已结束" else "剩余 ${cooling.days} 天",
                                        valueColor = if (cooling.expired) AppAccentStrong else AppFgSecondary,
                                    )
                                }
                                product.platform?.let { platform ->
                                    InfoRow(
                                        label = "购买平台",
                                        value = platform,
                                    )
                                }
                                if (!product.url.isNullOrBlank()) {
                                    InfoRow(
                                        label = "商品链接",
                                        value = product.url,
                                        valueColor = AppAccentStrong,
                                    )
                                }
                            }
                        }
                        }

                        // ===== 清单与备注（三部分任一非空才渲染对应部分，全空则整卡不渲染） =====
                        val listNames = remember(product.listIds, uiState.availableLists) {
                            product.listIds.mapNotNull { id ->
                                uiState.availableLists.find { it.id == id }
                            }
                        }
                        val hasTags = product.tags.isNotEmpty()
                        val hasNote = !product.note.isNullOrBlank()
                        if (listNames.isNotEmpty() || hasTags || hasNote) {
                            SectionCard(title = "清单与备注") {
                                if (listNames.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        listNames.forEach { list ->
                                            DetailChip(list.name, AppFgSecondary)
                                        }
                                    }
                                }
                                if (hasTags) {
                                    if (listNames.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        product.tags.forEach { tag ->
                                            DetailChip(tag, AppFg)
                                        }
                                    }
                                }
                                product.note?.let { note ->
                                    if (listNames.isNotEmpty() || hasTags) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }
                                    Text(
                                        note,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Normal,
                                        color = AppFg,
                                        lineHeight = 20.sp,
                                    )
                                }
                            }
                        }

                        // ===== 记录信息 =====
                        SectionCard(title = "记录") {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                InfoRow("最后修改", relativeTime(product.updatedAt))
                                if (product.status == ProductStatus.BOUGHT && product.purchasedAt != null) {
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

                        // ===== 底部动态操作栏 =====
                        DetailActionBar(
                            actions = actions,
                            onAction = viewModel::executeAction,
                        )
                    }
                }
            }
        }

        // 决策反馈 Snackbar（购买/放弃等操作后从底部浮出）
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 96.dp),
        )
    }

    // 编辑购买条件表单（顶部"编辑"按钮入口）
    if (uiState.editMode && product != null) {
        EditConditionsSheet(
            product = product,
            festivals = uiState.availableFestivals,
            onSave = viewModel::updateProduct,
            onDismiss = viewModel::toggleEditMode,
        )
    }

    // 放弃原因弹窗
    if (uiState.showAbandonDialog) {
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = viewModel::toggleAbandonDialog,
            title = { Text("放弃原因（可选）") },
            text = {
                AppTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    placeholder = "如：价格太贵、不急需等",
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
            dismissButton = { CancelTextButton(onClick = viewModel::toggleAbandonDialog) },
        )
    }

    // 标记已购买弹窗（输入实际成交价）
    if (uiState.showBuyDialog) {
        var actualPriceText by remember { mutableStateOf(product?.currentPrice?.toString() ?: "") }
        var priceError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = viewModel::toggleBuyDialog,
            title = { Text("标记已购买") },
            text = {
                Column {
                    Text(
                        "请输入实际成交价（可选，默认为当前价格）",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppFgMuted,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    AppTextField(
                        value = actualPriceText,
                        onValueChange = { input ->
                            val validated = input.takeIf { it.isBlank() } ?: input.toDoubleOrNull()?.toString()
                            priceError = if (validated == null && input.isNotBlank()) "请输入有效数字" else null
                            actualPriceText = input
                        },
                        placeholder = "例如：199.00",
                        isError = priceError != null,
                        errorText = priceError,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val price = actualPriceText.toDoubleOrNull()
                        if (actualPriceText.isBlank() || price != null) {
                            viewModel.markAsBought(price)
                        }
                    },
                    enabled = priceError == null,
                ) {
                    Text("确认购买", color = AppAccentStrong)
                }
            },
            dismissButton = { CancelTextButton(onClick = viewModel::toggleBuyDialog) },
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
            dismissButton = { CancelTextButton(onClick = viewModel::toggleDeleteConfirm) },
        )
    }
}

/** 三个确认弹窗共用的"取消"按钮 */
@Composable
private fun CancelTextButton(onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Text("取消")
    }
}
