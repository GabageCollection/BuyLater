@file:OptIn(ExperimentalLayoutApi::class)

package com.buylater.ui.detail

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.buylater.core.design.*
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.theme.*
import com.buylater.core.design.animation.pressableClickable
import com.buylater.core.util.*
import com.buylater.domain.model.*
import com.buylater.ui.detail.components.DetailChip

@Composable
internal fun ProductDetailContent(
    product: Product,
    festivals: List<ShoppingFestival>,
    lists: List<ShoppingList>,
    onListClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    onQuickUpdatePrice: (() -> Unit)? = null,
) {
    val festival = product.festivalId?.let { id -> festivals.find { it.id == id } }?.let {
        it.copy(date = product.boundFestivalDate(festivals)?.toString() ?: it.date)
    }
    val uriHandler = LocalUriHandler.current
    var linkError by remember { mutableStateOf<String?>(null) }
    val cooling = calculateCooling(product.coolingStartAt, product.coolingEndAt, LocalAppNow.current)
    val hasBuyCondition = product.currentPrice != null ||
        product.targetPrice != null || festival != null ||
        product.reminderDate != null || cooling != null
    val categoryName = if (product.categoryId.startsWith("custom_")) {
        product.categoryId.removePrefix("custom_")
    } else {
        ProductCategory.fromId(product.categoryId).displayName
    }
    val productLists = product.listIds.mapNotNull { id -> lists.find { it.id == id } }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .background(AppWarmBg)
            .padding(
                start = 20.dp,
                top = Dimens.DetailContentTopPadding,
                end = 20.dp,
                bottom = Dimens.DetailContentBottomPadding,
            ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    
                    .size(52.dp)
                    .background(AppSubtleBg, RoundedCornerShape(IconTileCorner)),
                contentAlignment = Alignment.Center,
            ) {
                ProductCategoryIcon(product.categoryId, Modifier.size(26.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(product.title, style = AppDetailTitle, color = AppFg)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val isNeed = product.intent == PurchaseIntent.NEED
                    Box(
                        modifier = Modifier
                            .background(
                                if (isNeed) AppNeedSubtleBg else AppWantSubtleBg,
                                RoundedCornerShape(6.dp),
                            )
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = product.intent.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isNeed) AppNeedAccent else AppWantAccent,
                        )
                    }
                    StatusChip(product.status)
                    Text("${product.priority.displayName} · $categoryName", style = MaterialTheme.typography.bodySmall, color = AppFgMuted)
                }
            }
        }

        val isNeed = product.intent == PurchaseIntent.NEED
        SectionCard(if (isNeed) "备注与用途" else "为什么想买？") {
            Text(
                product.reason ?: if (isNeed) "可记录型号、规格或购买渠道。" else "还没有记录购买动机。想一想：是什么让你想拥有它？",
                style = if (product.reason.isNullOrBlank()) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Normal,
                color = if (product.reason.isNullOrBlank()) AppFgMuted else AppFg,
                lineHeight = if (product.reason.isNullOrBlank()) AppDetailHintLineHeight else AppDetailBodyLineHeight,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (hasBuyCondition) {
            SectionCard(if (product.isTerminal()) "原计划条件" else "决策条件") {
                // 冷静期可视化锚点（非终态且存在冷静期）
                if (!product.isTerminal() && cooling != null) {
                    val ringLabel = when {
                        cooling.expired -> "到期"
                        cooling.days > 0 -> "${cooling.days}天"
                        else -> "${cooling.hours.coerceAtLeast(1)}时"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(SmallPillCorner))
                            .background(AppWantSubtleBg)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CoolingProgressRing(
                            progress = if (cooling.expired) 1f else cooling.progress,
                            label = ringLabel,
                            ringColor = AppWantAccent,
                            trackColor = AppCardBg.copy(alpha = 0.7f),
                            labelColor = AppWantAccent,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (cooling.expired) "冷静期已结束" else "正在冷静中",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = AppFg,
                            )
                            Text(
                                text = if (cooling.expired) {
                                    "现在回头看看，它还是你真正想买的东西吗？"
                                } else if (cooling.days > 0) {
                                    "剩余 ${cooling.days} 天 ${cooling.hours} 小时后回顾决定"
                                } else {
                                    "剩余 ${cooling.hours.coerceAtLeast(1)} 小时后回顾决定"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = AppFgSecondary,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                // 价格目标可视化进度条（当前价与目标价齐全时展示）
                val curPrice = product.currentPrice
                val tgtPrice = product.targetPrice
                if (curPrice != null && tgtPrice != null && curPrice > 0.0) {
                    val rawRatio = if (product.isPriceReached) 1f else (tgtPrice / curPrice).toFloat().coerceIn(0.08f, 0.98f)
                    val animatedRatio by animateFloatAsState(
                        targetValue = rawRatio,
                        animationSpec = AnimationTokens.tweenEmphasized(380),
                        label = "detailPriceProgress",
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (product.isPriceReached) "已达到心理目标价" else "价格追踪进度",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = if (product.isPriceReached) AppNeedAccent else AppFgSecondary,
                            )
                            product.priceGap?.takeIf { it > 0 }?.let { gap ->
                                Text(
                                    text = "还差 ${formatPrice(gap)}",
                                    style = AppNumLabel,
                                    color = AppWantAccent,
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CapsuleShape)
                                .background(AppSubtleBg),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(animatedRatio)
                                    .clip(CapsuleShape)
                                    .background(if (product.isPriceReached) AppNeedAccent else AppWantAccent),
                            )
                        }
                    }
                }

                product.currentPrice?.let { InfoRow("当前价格", formatPrice(it)) }
                product.targetPrice?.let { InfoRow("目标价格", formatPrice(it)) }
                product.priceGap?.takeIf { it > 0 }?.let { InfoRow("距离目标还差", formatPrice(it), valueColor = AppFgMuted) }
                if (product.isPriceReached) InfoRow("价格状态", "已达到目标价", valueColor = AppNeedAccent)
                festival?.let { InfoRow("购物节", "${it.name} · ${formatFestivalDate(it.date)}", valueColor = AppWantAccent) }
                product.reminderDate?.let { InfoRow("提醒日期", formatDate(it)) }
                cooling?.let { InfoRow("冷静期", if (it.expired) "已结束" else if (it.days > 0) "剩余 ${it.days} 天 ${it.hours} 小时" else "剩余 ${it.hours.coerceAtLeast(1)} 小时", valueColor = if (it.expired) AppWantAccent else AppFgSecondary) }
                if (!product.isTerminal() && onQuickUpdatePrice != null && (product.targetPrice != null || product.currentPrice != null)) {
                    androidx.compose.material3.TextButton(
                        onClick = onQuickUpdatePrice,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            if (product.currentPrice == null) "记录当前价" else "更新当前价",
                            color = if (isNeed) AppNeedAccent else AppWantAccent,
                        )
                    }
                }
            }
        }

        if (productLists.isNotEmpty() || product.tags.isNotEmpty() || !product.note.isNullOrBlank()) {
            SectionCard("清单与备注") {
                if (productLists.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        productLists.forEach { list -> DetailChip(list.name, AppFgSecondary, Modifier.heightIn(min = Dimens.TouchTarget).pressableClickable({ onListClick(list.id) }, haptic = false).wrapContentHeight()) }
                    }
                }
                if (product.tags.isNotEmpty()) {
                    if (productLists.isNotEmpty()) Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        product.tags.forEach { DetailChip(it, AppFg) }
                    }
                }
                product.note?.takeIf { it.isNotBlank() }?.let {
                    if (productLists.isNotEmpty() || product.tags.isNotEmpty()) Spacer(Modifier.height(8.dp))
                    Text(it, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Normal, color = AppFg, lineHeight = AppDetailHintLineHeight)
                }
            }
        }

        if (!product.platform.isNullOrBlank() || !product.url.isNullOrBlank() || !product.seriesName.isNullOrBlank()) {
            SectionCard("购买线索") {
                product.platform?.let { InfoRow("平台", it) }
                product.seriesName?.let { InfoRow("系列", it) }
                product.url?.let { link ->
                    if (isValidProductLink(link)) {
                        androidx.compose.material3.TextButton(onClick = {
                            try { uriHandler.openUri(link.trim()) } catch (_: Exception) { linkError = "没有可打开此链接的应用" }
                        }, modifier = Modifier.fillMaxWidth()) { Text("打开商品链接", color = AppAccentStrong) }
                    } else Text("商品链接无效，请在编辑中修正", color = AppDestructive)
                }
                linkError?.let { Text(it, color = AppDestructive) }
            }
        }
        if (product.isTerminal()) SectionCard("决策结果") {
            if (product.status == ProductStatus.BOUGHT) {
                product.purchasedAt?.let { InfoRow("购买时间", formatDate(it)) }
                InfoRow("实际购买价", formatPrice(product.purchasedPrice))
            } else InfoRow("放弃原因", product.abandonedReason ?: "未填写")
        }
        Text("最后修改 · ${relativeTime(product.updatedAt, LocalAppNow.current)}", style = AppNumLabel, color = AppFgSecondary)

    }
}

@Composable
internal fun MissingProductContent(onBack: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("找不到该商品", style = MaterialTheme.typography.headlineMedium, color = AppFg)
        Spacer(Modifier.height(8.dp))
        Text("它可能已经被删除", style = MaterialTheme.typography.bodyMedium, color = AppFgSecondary)
        Spacer(Modifier.height(20.dp))
        androidx.compose.material3.OutlinedButton(onClick = onBack) { Text("返回") }
    }
}
