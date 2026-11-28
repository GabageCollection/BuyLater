@file:OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)

package com.buylater.ui.products

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.R
import com.buylater.core.design.Dimens
import com.buylater.core.design.EmptyState
import com.buylater.core.design.FilterCountBadge
import com.buylater.core.design.GroupHeader
import com.buylater.core.design.ProductRow
import com.buylater.core.design.SkeletonRows
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.design.animation.pressableClickable
import com.buylater.core.theme.*

@Composable
fun ProductsScreen(
    onProductClick: (String) -> Unit,
    requestedGroup: StatusGroupFilter? = null,
    filterRequestId: Long? = null,
    onFilterRequestHandled: () -> Unit = {},
    viewModel: ProductsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(filterRequestId) {
        if (filterRequestId != null) { viewModel.showOverviewGroup(requestedGroup); onFilterRequestHandled() }
    }

    Column(modifier = Modifier.fillMaxSize().background(AppWarmBg)) {
        // 标题 + 筛选按钮
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (uiState.hasAdvancedFilters) "匹配 ${uiState.filteredProducts.size} 件 · 已选 ${uiState.activeFilterCount} 项筛选"
                    else "活跃 ${uiState.activeProductCount} 件 · 历史 ${uiState.historyProductCount} 件",
                    style = AppNumLabel,
                    color = AppFgSecondary,
                )
                Text(
                    text = "全部商品",
                    style = AppPageTitle,
                    color = AppFg,
                )
            }
            Box {
                Box(
                    modifier = Modifier
                        .size(Dimens.TopActionSize)
                        .clip(RoundedCornerShape(IconTileCorner))
                        .background(if (uiState.hasAdvancedFilters) AppSubtleBg else AppCardBg)
                        .border(1.dp, AppBorder, RoundedCornerShape(IconTileCorner))
                        .pressableClickable(onClick = viewModel::showFilterPanel, haptic = false),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_filter),
                        contentDescription = "筛选",
                        modifier = Modifier.size(22.dp),
                        colorFilter = ColorFilter.tint(
                            if (uiState.hasAdvancedFilters) AppFg else AppFgMuted,
                        ),
                    )
                }
                // 筛选生效数量徽标：出现时带回弹缩放，避免瞬时闪现
                FilterCountBadge(
                    count = uiState.activeFilterCount,
                    modifier = Modifier.align(Alignment.TopEnd),
                )
            }
        }

        uiState.filterSaveError?.let { Text(it, color = AppFgSecondary, modifier = Modifier.padding(horizontal = 20.dp)) }
        // 两层商品列表：本周需决策（可折叠）+ 其余平铺
        val decisionProducts = uiState.decisionProducts
        val restProducts = uiState.restProducts
        val hasProducts = decisionProducts.isNotEmpty() || restProducts.isNotEmpty()

        if (uiState.isLoading) {
            // 冷启动加载：骨架屏避免白屏
            SkeletonRows(
                count = 5,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            )
        } else if (!hasProducts) {
            EmptyState(
                icon = "🔍",
                title = if (uiState.allProducts.isEmpty()) "清单还是空的" else "没有匹配的商品",
                message = if (uiState.allProducts.isEmpty()) "点右下角 + 记下第一件想买的东西" else "试试放宽筛选条件",
                carded = true,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(Dimens.ProductListItemSpacing),
            ) {
                if (decisionProducts.isNotEmpty()) {
                    item(key = "header_decision") {
                        GroupHeader(
                            title = "待决策",
                            count = decisionProducts.size,
                            expanded = uiState.decisionExpanded,
                            onToggle = viewModel::toggleDecisionExpansion,
                            carded = false,
                        )
                    }

                    if (uiState.decisionExpanded) {
                        items(
                            items = decisionProducts,
                            key = { it.id },
                        ) { product ->
                            ProductRow(
                                product = product,
                                onClick = { onProductClick(product.id) },
                                showDivider = false,
                                // 分区标题已表达状态，行内不再重复状态徽标
                                showStatusChip = false,
                                prototypeStyle = true,
                                rowPadding = PaddingValues(
                                    horizontal = Dimens.ProductRowHorizontalPadding,
                                    vertical = Dimens.ProductRowVerticalPadding,
                                ),
                                // 默认 spec 绕过 motionScale，显式传令牌：系统"移除动画"时降级为瞬时
                                modifier = Modifier.animateItem(
                                    fadeInSpec = AnimationTokens.fadeIn(),
                                    fadeOutSpec = AnimationTokens.tweenStandard(),
                                    placementSpec = AnimationTokens.springSettle(),
                                ),
                            )
                        }
                    }

                    // 有决策分区时，为平铺的其余商品加一行小字标签
                    if (restProducts.isNotEmpty()) item(key = "label_all") {
                        Text(
                            text = "其余",
                            style = MaterialTheme.typography.titleSmall,
                            color = AppFgMuted,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }

                items(
                    items = restProducts,
                    key = { it.id },
                ) { product ->
                    ProductRow(
                        product = product,
                        onClick = { onProductClick(product.id) },
                        showDivider = false,
                        prototypeStyle = true,
                        rowPadding = PaddingValues(
                            horizontal = Dimens.ProductRowHorizontalPadding,
                            vertical = Dimens.ProductRowVerticalPadding,
                        ),
                        modifier = Modifier.animateItem(
                            fadeInSpec = AnimationTokens.fadeIn(),
                            fadeOutSpec = AnimationTokens.tweenStandard(),
                            placementSpec = AnimationTokens.springSettle(),
                        ),
                    )
                }

                item(key = "bottom_spacer") {
                    // 悬浮 dock 遮挡区留白（见 Dimens.BottomDockClearance）
                    Spacer(modifier = Modifier.height(Dimens.BottomDockClearance))
                }
            }
        }
    }

    if (uiState.showFilterPanel) {
        ProductFilterPanel(
            lists = uiState.lists,
            unlistedOnly = uiState.unlistedOnly,
            selectedListIds = uiState.selectedListIds,
            activeStatusGroup = uiState.activeStatusGroup,
            activePriority = uiState.activePriorityFilter,
            activePriceRange = uiState.activePriceRange,
            activeFestival = uiState.activeFestivalFilter,
            // 购物节选项用合并列表（含自定义节与改过日期的内置节），而非内置预设
            festivals = uiState.festivals,
            onDismiss = viewModel::dismissFilterPanel,
            onUnlistedToggle = viewModel::onUnlistedToggle,
            onListToggle = viewModel::toggleListFilter,
            onStatusGroupSelected = viewModel::onStatusGroupFilter,
            onPrioritySelected = viewModel::onPriorityFilter,
            onPriceRangeSelected = viewModel::onPriceRangeFilter,
            onFestivalSelected = viewModel::onFestivalFilter,
            onClear = viewModel::clearAllFilters,
            categories = uiState.categories,
            activeCategory = uiState.activeCategoryFilter,
            onCategorySelected = viewModel::onCategoryFilter,
        )
    }
}
