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
import com.buylater.core.design.EmptyState
import com.buylater.core.design.ProductRow
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.theme.*
import com.buylater.domain.model.PRESET_FESTIVALS
import com.buylater.domain.model.ShoppingList
import com.buylater.domain.model.SmartGroup

private val TabCornerRadius = SmallPillCorner
private val FilterChipCorner = SmallPillCorner
private val GroupCardCorner = CardCorner
private val ListCardCorner = CardCorner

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
private fun WishlistTabRow(
    selectedTab: WishlistTab,
    onTabSelected: (WishlistTab) -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(TabCornerRadius))
            .background(AppSubtleBg)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        WishlistTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .border(
                        1.dp,
                        if (selected) AppBorder else Color.Transparent,
                        RoundedCornerShape(10.dp),
                    )
                    .background(if (selected) AppCardBg else Color.Transparent)
                    .clickable { onTabSelected(tab) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = tab.label,
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                    color = if (selected) AppFg else AppFgMuted,
                )
            }
        }
    }
}

@Composable
private fun ListsView(
    uiState: WishlistUiState,
    onListClick: (String) -> Unit,
    onEditList: (ShoppingList) -> Unit,
) {
    if (uiState.isLoading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = AppFg)
        }
    } else if (uiState.lists.isEmpty()) {
        EmptyState(
            icon = "📋",
            message = "还没有创建清单\n点右上角 + 创建一个吧",
            modifier = Modifier.fillMaxSize(),
        )
    } else {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(
                items = uiState.lists,
                key = { it.id },
            ) { list ->
                val count = uiState.listProductCounts[list.id] ?: 0
                ListCard(
                    list = list,
                    productCount = count,
                    onClick = { onListClick(list.id) },
                    onEdit = { onEditList(list) },
                    modifier = Modifier.animateItemPlacement(),
                )
            }
        }
    }
}

@Composable
private fun AllProductsView(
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

        if (!hasProducts) {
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
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(80.dp))
                }
            }
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(FilterChipCorner))
            .background(if (selected) AppFg else AppSubtleBg)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 9.dp),
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = if (selected) AppCardBg else AppFgSecondary,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
        )
    }
}

@Composable
private fun GroupHeader(
    group: SmartGroup,
    count: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = AnimationTokens.tweenFast(),
        label = "groupArrowRotation",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(GroupCardCorner))
            .background(AppCardBg)
            .border(1.dp, AppBorder, RoundedCornerShape(GroupCardCorner))
            .clickable(onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(
                text = group.title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = AppFg,
            )
            Text(
                text = "${count} 件 · ${group.description}",
                fontSize = 12.sp,
                color = AppFgMuted,
            )
        }
        Icon(
            imageVector = Icons.Default.KeyboardArrowDown,
            contentDescription = if (expanded) "折叠" else "展开",
            tint = AppFgMuted,
            modifier = Modifier
                .size(20.dp)
                .rotate(rotation),
        )
    }

    AnimatedVisibility(
        visible = expanded,
        enter = expandVertically(
            animationSpec = AnimationTokens.tweenEmphasized(),
        ) + fadeIn(AnimationTokens.fadeIn()),
        exit = shrinkVertically(
            animationSpec = AnimationTokens.tweenStandard(),
        ) + fadeOut(AnimationTokens.tweenStandard()),
    ) {
        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun ListCard(
    list: ShoppingList,
    productCount: Int,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listColor = parseColorHex(list.colorHex)
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(ListCardCorner),
        colors = CardDefaults.cardColors(containerColor = AppCardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, AppBorder),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(listColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = list.name.take(1),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = listColor,
                    )
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "编辑清单",
                        tint = AppFgMuted,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = list.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = AppFg,
                    maxLines = 1,
                )
                Text(
                    text = "$productCount 件商品",
                    fontSize = 13.sp,
                    color = AppFgMuted,
                )
            }

            if (list.budgetCap != null) {
                Text(
                    text = "预算 ¥${String.format("%.0f", list.budgetCap)}",
                    fontSize = 12.sp,
                    color = listColor,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(listColor.copy(alpha = 0.1f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }
}
