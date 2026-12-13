package com.buylater.ui.products

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.R
import com.buylater.core.design.*
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.design.animation.pressableClickable
import com.buylater.core.theme.*
import com.buylater.core.util.formatPrice
import com.buylater.domain.model.RationalReviewSummary

/**
 * Tab 2：「记录」页（理性消费复盘 + 时间范围切换 + 按月分组的已买下 / 已放弃历史记录）。
 */
@Composable
fun ProductsScreen(
    onProductClick: (String) -> Unit,
    viewModel: ProductsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize().background(AppWarmBg)) {
        // 顶部栏
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = "记录", style = AppPageTitle, color = AppFg)
                if (uiState.historyProductCount > 0) {
                    Text(
                        text = "${uiState.reviewPeriod.label}已放弃 ${uiState.reviewSummary.abandonedCount} 件 · 已买下 ${uiState.reviewSummary.boughtCount} 件",
                        style = AppNumLabel,
                        color = AppFgSecondary,
                    )
                }
            }
            TopIconButton(
                icon = R.drawable.ic_search,
                contentDescription = if (uiState.isSearchOpen) "关闭搜索" else "搜索记录",
                active = uiState.isSearchOpen || uiState.searchQuery.isNotBlank(),
                onClick = viewModel::toggleSearch,
            )
        }

        AnimatedVisibility(
            visible = uiState.isSearchOpen,
            enter = expandVertically(AnimationTokens.enter()) + fadeIn(AnimationTokens.fadeIn()),
            exit = shrinkVertically(AnimationTokens.exit()) + fadeOut(AnimationTokens.tweenStandard()),
        ) {
            Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                AppSearchBar(
                    query = uiState.searchQuery,
                    onQueryChange = viewModel::onSearchQueryChange,
                    placeholder = "搜历史商品、放弃原因、平台…",
                )
            }
        }

        if (uiState.isLoading) {
            SkeletonRows(count = 4, modifier = Modifier.fillMaxSize().padding(20.dp))
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 8.dp,
                bottom = Dimens.BottomDockClearance,
            ),
            verticalArrangement = Arrangement.Top,
        ) {
            if (uiState.hasAnyHistory) {
                item(key = "rational_review") {
                    RationalReviewCard(
                        summary = uiState.reviewSummary,
                        activeFilter = uiState.recordFilter,
                        activePeriod = uiState.reviewPeriod,
                        onSelectFilter = viewModel::selectFilter,
                        onSelectPeriod = viewModel::selectPeriod,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
            }

            item(key = "filter_pills") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RecordFilter.entries.forEach { filter ->
                        SelectablePill(
                            label = filter.label,
                            selected = uiState.recordFilter == filter,
                            onClick = { viewModel.selectFilter(filter) },
                        )
                    }
                }
            }

            if (uiState.historyMonthGroups.isEmpty()) {
                item(key = "history_empty") {
                    SwissEmptyCard(
                        title = when {
                            !uiState.hasAnyHistory -> "还没有完成的消费记录"
                            uiState.historyProductCount == 0 -> "${uiState.reviewPeriod.label}还没有记录"
                            else -> "没有匹配的记录"
                        },
                        subtitle = when {
                            !uiState.hasAnyHistory -> "在「清单」中勾掉买下的刚需，或放弃不再需要的愿望，都会自动沉淀在这里。"
                            uiState.historyProductCount == 0 -> "试试切换到「今年」或「全部」查看过往理性复盘。"
                            else -> "试试切换筛选分类或清空搜索关键词。"
                        },
                        accentColor = AppNeedAccent,
                    )
                }
            } else {
                uiState.historyMonthGroups.forEachIndexed { groupIndex, group ->
                    item(key = "month_header_${group.yearMonth}") {
                        Text(
                            text = "${group.label} · ${group.products.size} 件",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = AppFgSecondary,
                            modifier = Modifier.padding(
                                top = if (groupIndex == 0) 2.dp else 14.dp,
                                bottom = 8.dp,
                            ),
                        )
                    }
                    groupedListItems(
                        items = group.products,
                        key = { "history-${it.id}" },
                    ) { product ->
                        HistoryRecordRow(
                            product = product,
                            onClick = { onProductClick(product.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RationalReviewCard(
    summary: RationalReviewSummary,
    activeFilter: RecordFilter,
    activePeriod: ReviewPeriod,
    onSelectFilter: (RecordFilter) -> Unit,
    onSelectPeriod: (ReviewPeriod) -> Unit,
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
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "理性消费复盘",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = AppFg,
                )
                summary.cooledAbandonRatePercent?.let { rate ->
                    Text(
                        text = "冷静后放弃 $rate%",
                        style = AppNumBadge,
                        fontWeight = FontWeight.SemiBold,
                        color = AppNeedAccent,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                ReviewPeriod.entries.forEach { period ->
                    val selected = period == activePeriod
                    val chipBg by animateColorAsState(
                        targetValue = if (selected) AppFg else AppSubtleBg,
                        animationSpec = AnimationTokens.tweenFast(),
                        label = "periodChipBg",
                    )
                    val chipFg by animateColorAsState(
                        targetValue = if (selected) AppCardBg else AppFgSecondary,
                        animationSpec = AnimationTokens.tweenFast(),
                        label = "periodChipFg",
                    )
                    Box(
                        modifier = Modifier
                            .clip(CapsuleShape)
                            .background(chipBg)
                            .pressableClickable(onClick = { onSelectPeriod(period) }, haptic = false)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = period.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = chipFg,
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ReviewStatTile(
                label = "省下了",
                value = when {
                    summary.abandonedCount == 0 -> "0 件"
                    summary.abandonedUnknownPriceCount == summary.abandonedCount -> "${summary.abandonedCount} 件"
                    else -> formatPrice(summary.savedAmount)
                },
                caption = when {
                    summary.abandonedCount == 0 -> "暂无放弃记录"
                    summary.abandonedUnknownPriceCount == summary.abandonedCount -> "金额待补充"
                    summary.abandonedUnknownPriceCount > 0 -> "放弃 ${summary.abandonedCount} 件 · ${summary.abandonedUnknownPriceCount} 件未知价"
                    else -> "放弃 ${summary.abandonedCount} 件"
                },
                bgColor = if (activeFilter == RecordFilter.ABANDONED) AppNeedSubtleBg else AppSubtleBg,
                valueColor = if (summary.abandonedCount > 0) AppNeedAccent else AppFgMuted,
                onClick = {
                    onSelectFilter(
                        if (activeFilter == RecordFilter.ABANDONED) RecordFilter.ALL else RecordFilter.ABANDONED
                    )
                },
                modifier = Modifier.weight(1f),
            )
            ReviewStatTile(
                label = "买下了",
                value = when {
                    summary.boughtCount == 0 -> "0 件"
                    summary.boughtUnknownPriceCount == summary.boughtCount -> "${summary.boughtCount} 件"
                    else -> formatPrice(summary.spentAmount)
                },
                caption = when {
                    summary.boughtCount == 0 -> "暂无购买记录"
                    summary.boughtUnknownPriceCount == summary.boughtCount -> "金额待补充"
                    summary.boughtUnknownPriceCount > 0 -> "购入 ${summary.boughtCount} 件 · ${summary.boughtUnknownPriceCount} 件未知价"
                    else -> "购入 ${summary.boughtCount} 件"
                },
                bgColor = if (activeFilter == RecordFilter.BOUGHT) AppWantSubtleBg else AppSubtleBg,
                valueColor = if (summary.boughtCount > 0) AppFg else AppFgMuted,
                onClick = {
                    onSelectFilter(
                        if (activeFilter == RecordFilter.BOUGHT) RecordFilter.ALL else RecordFilter.BOUGHT
                    )
                },
                modifier = Modifier.weight(1f),
            )
        }
        val totalKnownAmount = summary.savedAmount + summary.spentAmount
        if (totalKnownAmount > 0.0) {
            val rawRatio = (summary.savedAmount / totalKnownAmount).toFloat().coerceIn(0f, 1f)
            val savedPercent = (rawRatio * 100f).toInt()
            val animatedRatio by animateFloatAsState(
                targetValue = rawRatio,
                animationSpec = AnimationTokens.tweenEmphasized(420),
                label = "rationalRatioBar",
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CapsuleShape)
                        .background(AppSubtleBg),
                ) {
                    if (animatedRatio > 0.005f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animatedRatio)
                                .clip(CapsuleShape)
                                .background(AppNeedAccent),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "理性省下占比 $savedPercent%",
                        style = AppNumBadge,
                        color = AppFgMuted,
                    )
                    Text(
                        text = "实际支出 ${100 - savedPercent}%",
                        style = AppNumBadge,
                        color = AppFgMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReviewStatTile(
    label: String,
    value: String,
    caption: String,
    bgColor: Color,
    valueColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val animatedBg by animateColorAsState(
        targetValue = bgColor,
        animationSpec = AnimationTokens.tweenStandard(),
        label = "reviewStatBg",
    )
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(SmallPillCorner))
            .background(animatedBg)
            .pressableClickable(onClick = onClick, haptic = false)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = AppFgSecondary)
        AnimatedContent(
            targetState = value,
            transitionSpec = { AnimationTokens.statValueTransition() },
            label = "reviewStatValue",
        ) { display ->
            Text(text = display, style = AppNumValue, fontWeight = FontWeight.SemiBold, color = valueColor)
        }
        Text(
            text = caption,
            style = AppNumLabel,
            color = AppFgMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
