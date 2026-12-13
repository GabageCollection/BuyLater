package com.buylater.core.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.design.animation.pressableClickable
import com.buylater.core.theme.*
import com.buylater.core.util.LocalAppNow
import com.buylater.core.util.calculateCooling
import com.buylater.core.util.formatFestivalDate
import com.buylater.core.util.formatPrice
import com.buylater.core.util.formatShortDate
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.ShoppingFestival
import com.buylater.domain.model.boundFestivalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * 方向 A 分组容器卡片：把同组多个清单行收进一张 16dp 圆角纯白/深石板卡片内，
 * 组内用 1dp 极细分割线分隔，取代满屏独立厚卡片。
 */
@Composable
fun GroupedListCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .cardChrome(),
        content = content,
    )
}

private enum class GroupedRowPosition { SINGLE, TOP, MIDDLE, BOTTOM }

/**
 * 支持逐行 [Modifier.animateItem] 的分组卡片 LazyColumn 扩展：
 * 每行是独立的 LazyColumn item，按在组内的首/中/尾位置动态绘制圆角与外框描边，
 * 搭配 `verticalArrangement = Arrangement.Top` 的 LazyColumn 实现 0dp 无缝衔接与丝滑增删重排。
 */
fun <T> LazyListScope.groupedListItems(
    items: List<T>,
    key: (T) -> Any,
    contentType: (T) -> Any? = { "grouped_row" },
    itemContent: @Composable (T) -> Unit,
) {
    itemsIndexed(
        items = items,
        key = { _, item -> key(item) },
        contentType = { _, item -> contentType(item) },
    ) { index, item ->
        val isFirst = index == 0
        val isLast = index == items.lastIndex
        val position = when {
            isFirst && isLast -> GroupedRowPosition.SINGLE
            isFirst -> GroupedRowPosition.TOP
            isLast -> GroupedRowPosition.BOTTOM
            else -> GroupedRowPosition.MIDDLE
        }
        val shape = RoundedCornerShape(
            topStart = if (isFirst) CardCorner else 0.dp,
            topEnd = if (isFirst) CardCorner else 0.dp,
            bottomStart = if (isLast) CardCorner else 0.dp,
            bottomEnd = if (isLast) CardCorner else 0.dp,
        )
        val borderColor = AppBorder
        val cardBg = AppCardBg

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateItem(
                    fadeInSpec = AnimationTokens.fadeIn(),
                    fadeOutSpec = AnimationTokens.tweenStandard(),
                    placementSpec = AnimationTokens.springSettle(),
                )
                .clip(shape)
                .background(cardBg)
                .drawWithContent {
                    drawContent()
                    val strokePx = 1.dp.toPx()
                    val half = strokePx / 2f
                    val r = CardCorner.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)
                    val style = Stroke(width = strokePx)
                    when (position) {
                        GroupedRowPosition.SINGLE -> drawRoundRect(
                            color = borderColor,
                            topLeft = Offset(half, half),
                            size = Size(size.width - strokePx, size.height - strokePx),
                            cornerRadius = CornerRadius(r, r),
                            style = style,
                        )
                        GroupedRowPosition.TOP -> {
                            val path = Path().apply {
                                moveTo(half, size.height)
                                lineTo(half, r)
                                arcTo(Rect(half, half, 2 * r - half, 2 * r - half), 180f, 90f, false)
                                lineTo(size.width - r, half)
                                arcTo(Rect(size.width - 2 * r + half, half, size.width - half, 2 * r - half), -90f, 90f, false)
                                lineTo(size.width - half, size.height)
                            }
                            drawPath(path, borderColor, style = style)
                        }
                        GroupedRowPosition.MIDDLE -> {
                            drawLine(borderColor, Offset(half, 0f), Offset(half, size.height), strokeWidth = strokePx)
                            drawLine(borderColor, Offset(size.width - half, 0f), Offset(size.width - half, size.height), strokeWidth = strokePx)
                        }
                        GroupedRowPosition.BOTTOM -> {
                            val path = Path().apply {
                                moveTo(half, 0f)
                                lineTo(half, size.height - r)
                                arcTo(Rect(half, size.height - 2 * r + half, 2 * r - half, size.height - half), 180f, -90f, false)
                                lineTo(size.width - r, size.height - half)
                                arcTo(Rect(size.width - 2 * r + half, size.height - 2 * r + half, size.width - half, size.height - half), 90f, -90f, false)
                                lineTo(size.width - half, 0f)
                            }
                            drawPath(path, borderColor, style = style)
                        }
                    }
                },
        ) {
            itemContent(item)
            if (!isLast) {
                ListRowDivider()
            }
        }
    }
}

/** 终态历史记录行（已买下 / 已放弃），供「记录」页与「清单详情」历史模式共用。 */
@Composable
fun HistoryRecordRow(
    product: Product,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isBought = product.status == ProductStatus.BOUGHT
    val badgeBg = if (isBought) AppNeedSubtleBg else AppWantSubtleBg
    val badgeFg = if (isBought) AppNeedAccent else AppWantAccent
    val badgeLabel = if (isBought) "已买" else "放弃"
    val dateStr = formatShortDate(product.purchasedAt ?: product.updatedAt)
    val meta = listOfNotNull(
        dateStr,
        product.intent.shortLabel,
        if (!isBought) product.abandonedReason?.takeIf { it.isNotBlank() } else product.platform?.takeIf { it.isNotBlank() },
    ).joinToString(" · ")
    val displayPrice = if (isBought) (product.purchasedPrice ?: product.plannedPrice) else product.plannedPrice

    Row(
        modifier = modifier
            .fillMaxWidth()
            .pressableClickable(onClick = onClick, haptic = false)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(badgeBg)
                .padding(horizontal = 7.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = badgeLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = badgeFg,
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = product.title,
                style = MaterialTheme.typography.titleMedium,
                color = AppFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall,
                color = AppFgMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        displayPrice?.let { price ->
            Text(
                text = formatPrice(price),
                style = AppNumValue,
                fontWeight = FontWeight.Medium,
                color = if (isBought) AppFg else AppNeedAccent,
            )
        }
    }
}

@Composable
fun ListRowDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.padding(horizontal = 16.dp),
        thickness = 1.dp,
        color = AppBorderSubtle,
    )
}

/**
 * 「需要买」轨道行：高密度、行动导向。
 * 点击左侧圆形勾选框先播放弹簧填色 + 对勾路径绘制 + 删除线淡出，确认停顿后触发买下。
 */
@Composable
fun NeedCheckRow(
    product: Product,
    listLabel: String?,
    onToggleBought: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val scope = rememberCoroutineScope()
    var isChecking by remember(product.id) { mutableStateOf(false) }

    val checkScale by animateFloatAsState(
        targetValue = if (isChecking) 1.1f else 1f,
        animationSpec = AnimationTokens.springPop(dampingRatio = 0.58f),
        label = "needCheckScale",
    )
    val checkProgress by animateFloatAsState(
        targetValue = if (isChecking) 1f else 0f,
        animationSpec = AnimationTokens.tweenEmphasized(200),
        label = "needCheckDraw",
    )
    val circleFill by animateColorAsState(
        targetValue = when {
            isChecking -> AppNeedAccent
            enabled -> AppNeedSubtleBg.copy(alpha = 0.5f)
            else -> AppDisabledBg
        },
        animationSpec = AnimationTokens.tweenFast(),
        label = "needCheckFill",
    )
    val rowAlpha by animateFloatAsState(
        targetValue = if (isChecking) 0.45f else 1f,
        animationSpec = AnimationTokens.tweenStandard(),
        label = "needRowAlpha",
    )
    val checkTint = AppCardBg

    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = rowAlpha }
            .pressableClickable(onClick = onClick, haptic = false, enabled = enabled && !isChecking)
            .padding(start = 6.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(Dimens.TouchTarget)
                .clip(CircleShape)
                .pressableClickable(
                    onClick = {
                        if (isChecking) return@pressableClickable
                        isChecking = true
                        scope.launch {
                            val beatMs = (220L * AnimationTokens.motionScale).toLong()
                            if (beatMs > 0L) delay(beatMs)
                            onToggleBought()
                        }
                    },
                    haptic = true,
                    enabled = enabled && !isChecking,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer {
                        scaleX = checkScale
                        scaleY = checkScale
                    }
                    .clip(CircleShape)
                    .border(1.8.dp, if (enabled) AppNeedAccent else AppBorder, CircleShape)
                    .background(circleFill),
                contentAlignment = Alignment.Center,
            ) {
                if (checkProgress > 0.01f) {
                    Canvas(modifier = Modifier.size(12.dp)) {
                        val fullPath = Path().apply {
                            moveTo(size.width * 0.16f, size.height * 0.52f)
                            lineTo(size.width * 0.42f, size.height * 0.78f)
                            lineTo(size.width * 0.86f, size.height * 0.24f)
                        }
                        val measure = PathMeasure().apply { setPath(fullPath, false) }
                        val segment = Path()
                        measure.getSegment(0f, measure.length * checkProgress, segment, true)
                        drawPath(
                            path = segment,
                            color = checkTint,
                            style = Stroke(
                                width = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            ),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.width(4.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = product.title,
                style = MaterialTheme.typography.titleMedium,
                textDecoration = if (isChecking) TextDecoration.LineThrough else TextDecoration.None,
                color = AppFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitle = listOfNotNull(
                listLabel?.takeIf { it.isNotBlank() },
                product.reason?.takeIf { it.isNotBlank() },
                product.platform?.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppFgMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        product.plannedPrice?.let { price ->
            Spacer(Modifier.width(10.dp))
            Text(
                text = formatPrice(price),
                style = AppNumValue,
                fontWeight = FontWeight.Medium,
                color = AppFgSecondary,
            )
        }
    }
}

/**
 * 「再想想」轨道行：时间与条件导向，左侧使用冷静期/倒计时环形进度微标，
 * 直接用人话展示等待原因而非抽象枚举名。
 */
@Composable
fun WantItemRow(
    product: Product,
    festivals: List<ShoppingFestival>,
    listLabel: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val now = LocalAppNow.current
    val ring = buildWantRingSpec(product, festivals, now)
    val subtitle = buildWantSubtitle(product, festivals, listLabel, now)
    val isDue = product.status == ProductStatus.REVIEW_DUE || product.status == ProductStatus.READY_TO_BUY

    Row(
        modifier = modifier
            .fillMaxWidth()
            .pressableClickable(onClick = onClick, haptic = false)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (ring != null) {
            CoolingProgressRing(
                progress = ring.progress,
                label = ring.label,
                ringColor = if (ring.highlighted) AppWantAccent else AppFgSecondary,
                trackColor = if (ring.highlighted) AppWantSubtleBg else AppSubtleBg,
                labelColor = if (ring.highlighted) AppWantAccent else AppFg,
            )
        } else {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(IconTileCorner))
                    .background(AppSubtleBg),
                contentAlignment = Alignment.Center,
            ) {
                ProductCategoryIcon(categoryId = product.categoryId, modifier = Modifier.size(18.dp))
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = product.title,
                style = MaterialTheme.typography.titleMedium,
                color = AppFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (isDue) AppWantAccent else AppFgSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        product.plannedPrice?.let { price ->
            Text(
                text = formatPrice(price),
                style = AppNumValue,
                fontWeight = FontWeight.Medium,
                color = AppFg,
            )
        }
    }
}

/** 冷静期 / 倒计时环形进度微标（38dp，2.5dp 描边，进度平滑插值） */
@Composable
fun CoolingProgressRing(
    progress: Float,
    label: String,
    ringColor: Color,
    trackColor: Color,
    labelColor: Color,
    modifier: Modifier = Modifier,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0.08f, 1f),
        animationSpec = AnimationTokens.tweenEmphasized(380),
        label = "coolingRingProgress",
    )

    Box(
        modifier = modifier.size(38.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 2.6.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx),
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
        }
        Text(
            text = label,
            style = AppNumBadge,
            fontWeight = FontWeight.SemiBold,
            color = labelColor,
            maxLines = 1,
        )
    }
}

private data class WantRingSpec(
    val progress: Float,
    val label: String,
    val highlighted: Boolean,
)

private fun buildWantRingSpec(
    product: Product,
    festivals: List<ShoppingFestival>,
    now: Instant,
): WantRingSpec? = when (product.status) {
    ProductStatus.COOLING -> {
        val cooling = calculateCooling(product.coolingStartAt, product.coolingEndAt, now)
        when {
            cooling == null -> WantRingSpec(0.25f, "冷", highlighted = true)
            cooling.expired -> WantRingSpec(1f, "到期", highlighted = true)
            cooling.days > 0 -> WantRingSpec(cooling.progress, "${cooling.days}天", highlighted = true)
            else -> WantRingSpec(cooling.progress, "${cooling.hours.coerceAtLeast(1)}时", highlighted = true)
        }
    }
    ProductStatus.WAITING_PRICE -> {
        val ratio = if (product.currentPrice != null && product.targetPrice != null && product.currentPrice > 0) {
            (product.targetPrice / product.currentPrice).toFloat().coerceIn(0.15f, 0.95f)
        } else 0.4f
        WantRingSpec(ratio, "¥↓", highlighted = false)
    }
    ProductStatus.WAITING_FESTIVAL -> {
        val date = product.boundFestivalDate(festivals, now)
        val days = date?.let { ChronoUnit.DAYS.between(now.atZone(ZoneId.systemDefault()).toLocalDate(), it) }
        val progress = if (days != null) (1f - (days.coerceIn(0, 60) / 60f)).coerceIn(0.15f, 0.95f) else 0.5f
        val lbl = if (days != null && days in 0..99) "${days}天" else "节"
        WantRingSpec(progress, lbl, highlighted = false)
    }
    ProductStatus.WAITING_DATE -> {
        val days = product.reminderDate?.let {
            ChronoUnit.DAYS.between(
                now.atZone(ZoneId.systemDefault()).toLocalDate(),
                it.atZone(ZoneId.systemDefault()).toLocalDate(),
            )
        }
        val progress = if (days != null) (1f - (days.coerceIn(0, 30) / 30f)).coerceIn(0.15f, 0.95f) else 0.5f
        val lbl = if (days != null && days in 0..99) "${days}天" else "期"
        WantRingSpec(progress, lbl, highlighted = false)
    }
    ProductStatus.REVIEW_DUE, ProductStatus.READY_TO_BUY -> WantRingSpec(1f, "到期", highlighted = true)
    else -> null
}

private fun buildWantSubtitle(
    product: Product,
    festivals: List<ShoppingFestival>,
    listLabel: String?,
    now: Instant,
): String {
    val primary = when (product.status) {
        ProductStatus.COOLING -> {
            val cooling = calculateCooling(product.coolingStartAt, product.coolingEndAt, now)
            when {
                cooling == null || cooling.expired -> "冷静期已结束，可以决定了"
                cooling.days > 0 -> "冷静剩 ${cooling.days} 天"
                else -> "冷静剩 ${cooling.hours.coerceAtLeast(1)} 小时"
            }
        }
        ProductStatus.WAITING_PRICE -> product.targetPrice?.let { "目标价 ${formatPrice(it)}" } ?: "等降价"
        ProductStatus.WAITING_FESTIVAL -> {
            val fest = product.festivalId?.let { id -> festivals.find { it.id == id } }
            val date = product.boundFestivalDate(festivals, now)?.toString() ?: fest?.date
            if (fest != null && date != null) "等 ${fest.name} · ${formatFestivalDate(date)}" else "等购物节"
        }
        ProductStatus.WAITING_DATE -> product.reminderDate?.let { "提醒 ${formatShortDate(it)}" } ?: "等回顾日期"
        ProductStatus.READY_TO_BUY -> if (product.isPriceReached) "已达到目标价，可决定" else "购买条件已满足"
        ProductStatus.REVIEW_DUE -> "冷静期结束，回头看看还要不要"
        else -> product.reason?.takeIf { it.isNotBlank() } ?: "暂存愿望，可随时设冷静期"
    }
    return listOfNotNull(primary, listLabel?.takeIf { it.isNotBlank() }).joinToString(" · ")
}
