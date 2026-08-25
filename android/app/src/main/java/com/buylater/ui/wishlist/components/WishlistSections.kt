@file:OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.buylater.ui.wishlist.components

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
import com.buylater.core.design.SkeletonRows
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.theme.*
import com.buylater.ui.wishlist.QuickTag
import com.buylater.ui.wishlist.WishlistTab
import com.buylater.ui.wishlist.WishlistUiState
import com.buylater.ui.wishlist.parseColorHex
import com.buylater.domain.model.PRESET_FESTIVALS
import com.buylater.domain.model.ShoppingList
import com.buylater.domain.model.SmartGroup

internal val TabCornerRadius = SmallPillCorner
internal val FilterChipCorner = SmallPillCorner
internal val GroupCardCorner = CardCorner
internal val ListCardCorner = CardCorner

@Composable
internal fun WishlistTabRow(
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
internal fun ListsView(
    uiState: WishlistUiState,
    onListClick: (String) -> Unit,
    onEditList: (ShoppingList) -> Unit,
) {
    if (uiState.isLoading) {
        // 骨架屏替代转圈：与内容结构一致，加载完成后无跳变感
        SkeletonRows(
            count = 4,
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
        )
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
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}


@Composable
internal fun FilterPill(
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
internal fun GroupHeader(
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
internal fun ListCard(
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
