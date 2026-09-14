@file:OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.buylater.ui.wishlist

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.core.design.AppSearchBar
import com.buylater.core.design.BudgetBar
import com.buylater.core.design.Dimens
import com.buylater.core.design.EmptyState
import com.buylater.core.design.ProductRow
import com.buylater.core.design.SkeletonRows
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.theme.*
import com.buylater.domain.model.PRESET_FESTIVALS
import com.buylater.domain.model.ShoppingList
import com.buylater.domain.model.SmartGroup

import com.buylater.ui.wishlist.components.FilterPill
import com.buylater.ui.wishlist.components.GroupHeader
import com.buylater.ui.wishlist.components.ListCard
import com.buylater.ui.wishlist.components.ListsView
import com.buylater.ui.wishlist.components.WishlistTabRow

@Composable
fun WishlistScreen(
    onListClick: (String) -> Unit,
    onProductClick: (String) -> Unit,
    viewModel: WishlistViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize().background(AppWarmBg)) {
        // 顶部 Tab + 新建按钮
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WishlistTabRow(
                selectedTab = uiState.selectedTab,
                onTabSelected = viewModel::onTabSelected,
            )
            // 新建清单入口只在清单 tab 下显示，避免在"全部商品"下语义混淆
            if (uiState.selectedTab == WishlistTab.LISTS) {
                IconButton(
                    onClick = viewModel::showAddSheet,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(AppSubtleBg),
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "新建清单",
                        tint = AppFg,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        when (uiState.selectedTab) {
            WishlistTab.LISTS -> ListsView(
                uiState = uiState,
                onListClick = onListClick,
                onEditList = viewModel::showEditSheet,
            )
            WishlistTab.ALL_PRODUCTS -> AllProductsView(
                uiState = uiState,
                onSearch = viewModel::onSearch,
                onQuickTagSelected = viewModel::onQuickTagSelected,
                onShowFilterPanel = viewModel::showFilterPanel,
                onProductClick = onProductClick,
                onToggleGroup = viewModel::toggleGroupExpansion,
            )
        }
    }

    if (uiState.showAddSheet) {
        val editing = uiState.editingList
        AddEditListSheet(
            list = editing,
            onDismiss = viewModel::dismissSheet,
            onSave = { name, color, budget, sortRuleId, desc ->
                if (editing != null) {
                    viewModel.updateList(
                        editing.copy(
                            name = name,
                            colorHex = color,
                            budgetCap = budget,
                            sortRule = com.buylater.domain.model.ListSortRule.fromId(sortRuleId),
                            description = desc,
                        )
                    )
                } else {
                    viewModel.createList(name, color, budget, sortRuleId, desc)
                }
            },
            // 默认清单不可删除（数据层另有保护，这里隐藏 UI 入口）
            onDelete = editing?.takeIf { it.id != "default" }?.let { { viewModel.deleteList(it); viewModel.dismissSheet() } },
        )
    }

    if (uiState.showFilterPanel) {
        ProductFilterPanel(
            lists = uiState.lists,
            selectedListIds = uiState.selectedListIds,
            activeStatus = uiState.activeStatusFilter,
            activePriority = uiState.activePriorityFilter,
            activePriceRange = uiState.activePriceRange,
            activeFestival = uiState.activeFestivalFilter,
            festivals = PRESET_FESTIVALS,
            onDismiss = viewModel::dismissFilterPanel,
            onListToggle = viewModel::toggleListFilter,
            onStatusSelected = viewModel::onStatusFilter,
            onPrioritySelected = viewModel::onPriorityFilter,
            onPriceRangeSelected = viewModel::onPriceRangeFilter,
            onFestivalSelected = viewModel::onFestivalFilter,
            onClear = viewModel::clearAdvancedFilters,
        )
    }
}


@Composable
internal fun AllProductsView(
    uiState: WishlistUiState,
    onSearch: (String) -> Unit,
    onQuickTagSelected: (QuickTag) -> Unit,
    onShowFilterPanel: () -> Unit,
    onProductClick: (String) -> Unit,
    onToggleGroup: (SmartGroup) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // 搜索栏 + 筛选按钮
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppSearchBar(
                query = uiState.searchQuery,
                onQueryChange = onSearch,
                modifier = Modifier.weight(1f),
                placeholder = "搜索想买的商品...",
            )
            Box {
                IconButton(
                    onClick = onShowFilterPanel,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (uiState.hasAdvancedFilters) AppSubtleBg else AppCardBg)
                        .border(1.dp, AppBorder, RoundedCornerShape(14.dp)),
                ) {
                    Icon(
                        imageVector = Icons.Default.FilterList,
                        contentDescription = "筛选",
                        tint = if (uiState.hasAdvancedFilters) AppFg else AppFgMuted,
                        modifier = Modifier.size(22.dp),
                    )
                }
                if (uiState.activeFilterCount > 0) {
                    Badge(
                        containerColor = AppAccent,
                        modifier = Modifier.align(Alignment.TopEnd),
                    ) {
                        Text(
                            uiState.activeFilterCount.toString(),
                            fontSize = 10.sp,
                            color = AppCardBg,
                        )
                    }
                }
            }
        }

        // 快速标签
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QuickTag.entries.forEach { tag ->
                val selected = uiState.quickTag == tag
                FilterPill(
                    label = tag.label,
                    selected = selected,
                    onClick = { onQuickTagSelected(tag) },
                )
            }
        }

        // 分组商品列表
        val grouped = uiState.groupedProducts
        val hasProducts = grouped.values.any { it.isNotEmpty() }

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
                message = if (uiState.allProducts.isEmpty()) "还没有添加想法\n点击右下角 + 开始记录" else "没有匹配的商品",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                SmartGroup.entries.forEach { group ->
                    val products = grouped[group] ?: emptyList()
                    if (products.isEmpty()) return@forEach

                    val expanded = group in uiState.expandedGroups

                    item(key = "header_${group.name}") {
                        GroupHeader(
                            group = group,
                            count = products.size,
                            expanded = expanded,
                            onToggle = { onToggleGroup(group) },
                        )
                    }

                    if (expanded) {
                        // key 加分组前缀：同一商品可同时属于多个智能分组，避免展开多个分组时 key 重复崩溃
                        items(
                            items = products,
                            key = { "${group.name}_${it.id}" },
                        ) { product ->
                            ProductRow(
                                product = product,
                                onClick = { onProductClick(product.id) },
                                showDivider = false,
                                modifier = Modifier.animateItem(),
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }

                item(key = "bottom_spacer") {
                    // 悬浮 dock 遮挡区留白（见 Dimens.BottomDockClearance）
                    Spacer(modifier = Modifier.height(Dimens.BottomDockClearance))
                }
            }
        }
    }
}

