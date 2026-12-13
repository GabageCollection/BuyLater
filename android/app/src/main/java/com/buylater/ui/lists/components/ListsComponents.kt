package com.buylater.ui.lists.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.buylater.core.design.*
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.design.animation.pressableClickable
import com.buylater.core.theme.*
import com.buylater.core.util.LocalAppNow
import com.buylater.core.util.formatFestivalDate
import com.buylater.core.util.formatPrice
import com.buylater.domain.model.DEFAULT_LIST_ID
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.PurchaseIntent
import com.buylater.domain.model.ShoppingList
import com.buylater.domain.model.TrackSummary
import com.buylater.ui.lists.ListsUiState
import com.buylater.ui.lists.UpcomingFestival
import java.time.temporal.ChronoUnit

@Composable
internal fun DualTrackHomeView(
    uiState: ListsUiState,
    onSelectIntent: (PurchaseIntent) -> Unit,
    onSelectListFilter: (String?) -> Unit,
    onOpenListDetail: (String) -> Unit,
    onCreateListClick: () -> Unit,
    onProductClick: (String) -> Unit,
    onQuickBought: (Product) -> Unit,
    onCoolAgain: (Product) -> Unit,
    onBuy: (Product) -> Unit,
    onAbandon: (Product) -> Unit,
    onToggleFestivalFilter: (String) -> Unit,
) {
    if (uiState.isLoading) {
        SkeletonRows(count = 4, modifier = Modifier.fillMaxSize().padding(20.dp))
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // 1. 顶部双轨分段汇总切换卡（既是总账，也是切换器）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TrackSwitchCard(
                title = "需要买",
                summary = uiState.needSummary,
                selected = uiState.selectedIntent == PurchaseIntent.NEED,
                accentColor = AppNeedAccent,
                selectedBg = AppNeedSubtleBg,
                emptyLabel = "暂无待买",
                badgeText = null,
                onClick = { onSelectIntent(PurchaseIntent.NEED) },
                modifier = Modifier.weight(1f),
            )
            TrackSwitchCard(
                title = "再想想",
                summary = uiState.wantSummary,
                selected = uiState.selectedIntent == PurchaseIntent.WANT,
                accentColor = AppWantAccent,
                selectedBg = AppWantSubtleBg,
                emptyLabel = "暂无愿望",
                badgeText = if (uiState.wantSummary.dueCount > 0) "${uiState.wantSummary.dueCount} 待定" else null,
                pulseDot = uiState.wantSummary.dueCount > 0,
                onClick = { onSelectIntent(PurchaseIntent.WANT) },
                modifier = Modifier.weight(1f),
            )
        }

        // 2. 单行场景清单胶囊条
        ScenarioListStrip(
            lists = uiState.lists,
            selectedListId = uiState.selectedListId,
            onSelectList = onSelectListFilter,
            onCreateList = onCreateListClick,
        )

        // 3. 当选中某个场景清单时，给出轻量的「管理清单」直达行
        uiState.selectedListId?.let { listId ->
            val listName = uiState.listNameById[listId] ?: "当前清单"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "筛选：$listName",
                    style = MaterialTheme.typography.labelMedium,
                    color = AppFgSecondary,
                )
                Text(
                    text = "管理清单 →",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (uiState.selectedIntent == PurchaseIntent.NEED) AppNeedAccent else AppWantAccent,
                    modifier = Modifier
                        .pressableClickable(onClick = { onOpenListDetail(listId) }, haptic = false)
                        .padding(vertical = 4.dp, horizontal = 4.dp),
                )
            }
        }

        uiState.actionError?.let { err ->
            Text(
                text = err,
                style = MaterialTheme.typography.bodySmall,
                color = AppDestructive,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
        }

        // 4. 双轨内容区：支持左右手势滑切（左：需要买 / 右：再想想），与顶部双轨卡片双向同步
        val pagerState = rememberPagerState(
            initialPage = if (uiState.selectedIntent == PurchaseIntent.NEED) 0 else 1,
            pageCount = { 2 },
        )
        val currentIntent by rememberUpdatedState(uiState.selectedIntent)
        val latestOnSelectIntent by rememberUpdatedState(onSelectIntent)

        val targetPage = if (uiState.selectedIntent == PurchaseIntent.NEED) 0 else 1
        LaunchedEffect(targetPage) {
            if (pagerState.currentPage != targetPage) {
                if (AnimationTokens.isMotionEnabled) {
                    pagerState.animateScrollToPage(targetPage)
                } else {
                    pagerState.scrollToPage(targetPage)
                }
            }
        }

        LaunchedEffect(pagerState) {
            snapshotFlow { pagerState.settledPage }.collect { page ->
                val swipedIntent = if (page == 0) PurchaseIntent.NEED else PurchaseIntent.WANT
                if (swipedIntent != currentIntent) {
                    latestOnSelectIntent(swipedIntent)
                }
            }
        }

        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxWidth().weight(1f),
        ) { page ->
            when (page) {
                0 -> NeedTrackList(
                    products = uiState.needProducts,
                    listNameById = uiState.listNameById,
                    busyIds = uiState.busyProductIds,
                    hasFilter = uiState.selectedListId != null || uiState.searchQuery.isNotBlank(),
                    onToggleBought = onQuickBought,
                    onProductClick = onProductClick,
                )
                else -> WantTrackList(
                    decisionProducts = uiState.wantDecisionProducts,
                    waitingProducts = uiState.wantWaitingProducts,
                    festivals = uiState.festivals,
                    upcomingFestival = uiState.upcomingFestival,
                    activeFestivalFilterId = uiState.activeFestivalFilterId,
                    listNameById = uiState.listNameById,
                    busyIds = uiState.busyProductIds,
                    hasFilter = uiState.selectedListId != null || uiState.searchQuery.isNotBlank() || uiState.activeFestivalFilterId != null,
                    onProductClick = onProductClick,
                    onCoolAgain = onCoolAgain,
                    onBuy = onBuy,
                    onAbandon = onAbandon,
                    onToggleFestivalFilter = onToggleFestivalFilter,
                )
            }
        }
    }
}

@Composable
private fun TrackSwitchCard(
    title: String,
    summary: TrackSummary,
    selected: Boolean,
    accentColor: Color,
    selectedBg: Color,
    emptyLabel: String,
    badgeText: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    pulseDot: Boolean = false,
) {
    val bg by animateColorAsState(
        targetValue = if (selected) selectedBg else AppCardBg,
        animationSpec = AnimationTokens.tweenStandard(),
        label = "trackCardBg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) accentColor else AppBorder,
        animationSpec = AnimationTokens.tweenStandard(),
        label = "trackCardBorder",
    )
    val borderWidth by animateDpAsState(
        targetValue = if (selected) 1.5.dp else 1.dp,
        animationSpec = AnimationTokens.tweenFast(),
        label = "trackCardBorderWidth",
    )

    val dotScale: Float
    val dotAlpha: Float
    if (pulseDot && AnimationTokens.isMotionEnabled) {
        val infinite = rememberInfiniteTransition(label = "dueDotPulse")
        val pScale by infinite.animateFloat(
            initialValue = 1f,
            targetValue = 1.32f,
            animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
            label = "dueDotScale",
        )
        val pAlpha by infinite.animateFloat(
            initialValue = 1f,
            targetValue = 0.52f,
            animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
            label = "dueDotAlpha",
        )
        dotScale = pScale
        dotAlpha = pAlpha
    } else {
        dotScale = 1f
        dotAlpha = 1f
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(CardCorner))
            .background(bg)
            .border(borderWidth, borderColor, RoundedCornerShape(CardCorner))
            .semantics { this.selected = selected }
            .pressableClickable(onClick = onClick, haptic = false)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .graphicsLayer {
                            scaleX = dotScale
                            scaleY = dotScale
                            alpha = dotAlpha
                        }
                        .background(if (selected) accentColor else accentColor.copy(alpha = 0.6f), CircleShape),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) AppFg else AppFgSecondary,
                )
            }
            if (badgeText != null) {
                Text(
                    text = badgeText,
                    style = AppNumBadge,
                    color = accentColor,
                    fontWeight = FontWeight.SemiBold,
                )
            } else {
                Text(
                    text = "${summary.count} 件",
                    style = AppNumLabel,
                    color = if (selected) accentColor else AppFgMuted,
                )
            }
        }
        val amountText = when {
            summary.count == 0 -> emptyLabel
            summary.allUnknownPrice -> "${summary.count} 件 · 待补价"
            summary.unknownPriceCount > 0 -> "${formatPrice(summary.plannedAmount)}+"
            else -> formatPrice(summary.plannedAmount)
        }
        AnimatedContent(
            targetState = amountText,
            transitionSpec = { AnimationTokens.statValueTransition() },
            label = "trackSummaryAmount",
        ) { text ->
            Text(
                text = text,
                style = AppNumValue,
                fontWeight = FontWeight.SemiBold,
                color = if (summary.count == 0) AppFgMuted else AppFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ScenarioListStrip(
    lists: List<ShoppingList>,
    selectedListId: String?,
    onSelectList: (String?) -> Unit,
    onCreateList: () -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "all") {
            SelectablePill(
                label = "全部",
                selected = selectedListId == null,
                onClick = { onSelectList(null) },
            )
        }
        items(lists, key = { it.id }) { list ->
            SelectablePill(
                label = list.name,
                selected = selectedListId == list.id,
                onClick = { onSelectList(list.id) },
                leadingDotColor = parseColorHex(list.colorHex),
            )
        }
        item(key = "new_list") {
            SelectablePill(
                label = "+ 新建清单",
                selected = false,
                onClick = onCreateList,
            )
        }
    }
}

@Composable
private fun NeedTrackList(
    products: List<Product>,
    listNameById: Map<String, String>,
    busyIds: Set<String>,
    hasFilter: Boolean,
    onToggleBought: (Product) -> Unit,
    onProductClick: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 6.dp,
            bottom = Dimens.BottomDockClearance,
        ),
        verticalArrangement = Arrangement.Top,
    ) {
        if (products.isEmpty()) {
            item(key = "need_empty") {
                SwissEmptyCard(
                    title = if (hasFilter) "没有匹配的刚需商品" else "目前没有急需买的东西",
                    subtitle = if (hasFilter) "试试切换清单或清空搜索关键词。" else "日用补货、生活缺口，点右下角 + 两秒记下，买完顺手勾掉。",
                    accentColor = AppNeedAccent,
                )
            }
        } else {
            groupedListItems(
                items = products,
                key = { "need-${it.id}" },
            ) { product ->
                val listLabel = product.listIds
                    .firstOrNull { it != DEFAULT_LIST_ID }
                    ?.let { listNameById[it] }
                NeedCheckRow(
                    product = product,
                    listLabel = listLabel,
                    onToggleBought = { onToggleBought(product) },
                    onClick = { onProductClick(product.id) },
                    enabled = product.id !in busyIds,
                )
            }
        }
    }
}

@Composable
private fun WantTrackList(
    decisionProducts: List<Product>,
    waitingProducts: List<Product>,
    festivals: List<com.buylater.domain.model.ShoppingFestival>,
    upcomingFestival: UpcomingFestival?,
    activeFestivalFilterId: String?,
    listNameById: Map<String, String>,
    busyIds: Set<String>,
    hasFilter: Boolean,
    onProductClick: (String) -> Unit,
    onCoolAgain: (Product) -> Unit,
    onBuy: (Product) -> Unit,
    onAbandon: (Product) -> Unit,
    onToggleFestivalFilter: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 6.dp,
            bottom = Dimens.BottomDockClearance,
        ),
        verticalArrangement = Arrangement.Top,
    ) {
        // 紧凑购物节横幅（有关联商品时显示，点击可按该购物节过滤）
        if (upcomingFestival != null && upcomingFestival.waitingCount > 0) {
            item(key = "festival_banner") {
                CompactFestivalBanner(
                    upcoming = upcomingFestival,
                    selected = activeFestivalFilterId == upcomingFestival.festival.id,
                    onClick = { onToggleFestivalFilter(upcomingFestival.festival.id) },
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }
        }

        if (decisionProducts.isNotEmpty()) {
            item(key = "header_decision") {
                Text(
                    text = "该做决定了 · ${decisionProducts.size} 件",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = AppWantAccent,
                    modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
                )
            }
            items(decisionProducts, key = { "decision-${it.id}" }) { product ->
                DecisionCard(
                    product = product,
                    onOpen = { onProductClick(product.id) },
                    onCoolAgain = { onCoolAgain(product) },
                    onBuy = { onBuy(product) },
                    onAbandon = { onAbandon(product) },
                    enabled = product.id !in busyIds,
                    modifier = Modifier
                        .padding(bottom = 10.dp)
                        .animateItem(
                            fadeInSpec = AnimationTokens.fadeIn(),
                            fadeOutSpec = AnimationTokens.tweenStandard(),
                            placementSpec = AnimationTokens.springSettle(),
                        ),
                )
            }
        }

        if (waitingProducts.isNotEmpty()) {
            item(key = "header_waiting") {
                Text(
                    text = "缓一缓 · ${waitingProducts.size} 件",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = AppFgSecondary,
                    modifier = Modifier.padding(
                        top = if (decisionProducts.isNotEmpty()) 6.dp else 2.dp,
                        bottom = 8.dp,
                    ),
                )
            }
            groupedListItems(
                items = waitingProducts,
                key = { "want-${it.id}" },
            ) { product ->
                val listLabel = product.listIds
                    .firstOrNull { it != DEFAULT_LIST_ID }
                    ?.let { listNameById[it] }
                WantItemRow(
                    product = product,
                    festivals = festivals,
                    listLabel = listLabel,
                    onClick = { onProductClick(product.id) },
                )
            }
        }

        if (decisionProducts.isEmpty() && waitingProducts.isEmpty()) {
            item(key = "want_empty") {
                SwissEmptyCard(
                    title = if (hasFilter) "没有匹配的愿望商品" else "还没有正在犹豫的东西",
                    subtitle = if (hasFilter) "试试切换筛选条件或清空搜索词。" else "看到心动但非必需的东西，先放到这里冷静几天再决定。",
                    accentColor = AppWantAccent,
                )
            }
        }
    }
}

@Composable
private fun CompactFestivalBanner(
    upcoming: UpcomingFestival,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (selected) AppWantSubtleBg else AppCardBg
    val border = if (selected) AppWantAccent else AppBorder
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(CardCorner))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(CardCorner))
            .pressableClickable(onClick = onClick, haptic = false)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "${upcoming.festival.name} · ${formatFestivalDate(upcoming.festival.date)}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = AppFg,
            )
            val planText = if (upcoming.unknownPriceCount == upcoming.waitingCount) {
                "${upcoming.waitingCount} 件等待中"
            } else {
                "${upcoming.waitingCount} 件 · 计划 ${formatPrice(upcoming.plannedAmount)}" +
                    if (upcoming.unknownPriceCount > 0) "+" else ""
            }
            Text(
                text = if (selected) "$planText · 点击取消筛选" else planText,
                style = AppNumLabel,
                color = AppFgSecondary,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "${upcoming.daysUntil} 天",
                style = AppNumValue,
                fontWeight = FontWeight.SemiBold,
                color = AppWantAccent,
            )
        }
    }
}

@Composable
private fun DecisionCard(
    product: Product,
    onOpen: () -> Unit,
    onCoolAgain: () -> Unit,
    onBuy: () -> Unit,
    onAbandon: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .cardChrome()
            .padding(Dimens.CardPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().pressableClickable(onClick = onOpen, haptic = false),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CoolingProgressRing(
                progress = 1f,
                label = "到期",
                ringColor = AppWantAccent,
                trackColor = AppWantSubtleBg,
                labelColor = AppWantAccent,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = product.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = AppFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val days = ChronoUnit.DAYS
                    .between(product.coolingStartAt ?: product.createdAt, LocalAppNow.current)
                    .coerceAtLeast(1)
                Text(
                    text = if (product.status == ProductStatus.READY_TO_BUY) {
                        "购买条件已满足，可以做决定了"
                    } else {
                        "冷静了 $days 天，回头看看还要不要"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = AppWantAccent,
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
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onCoolAgain,
                enabled = enabled,
                modifier = Modifier.weight(1f).height(40.dp),
                shape = AppShapes.small,
                contentPadding = PaddingValues(0.dp),
            ) {
                Text("再缓 7 天", style = MaterialTheme.typography.labelLarge, color = AppFgSecondary)
            }
            Button(
                onClick = onBuy,
                enabled = enabled,
                modifier = Modifier.weight(1f).height(40.dp),
                shape = AppShapes.small,
                colors = ButtonDefaults.buttonColors(containerColor = AppFg, contentColor = AppCardBg),
                contentPadding = PaddingValues(0.dp),
            ) {
                Text("买了", style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = onAbandon,
                enabled = enabled,
                modifier = Modifier.weight(1f).height(40.dp),
                shape = AppShapes.small,
                contentPadding = PaddingValues(0.dp),
            ) {
                Text("放弃", style = MaterialTheme.typography.labelLarge, color = AppWantAccent)
            }
        }
    }
}
