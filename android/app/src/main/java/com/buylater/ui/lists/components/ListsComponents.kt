package com.buylater.ui.lists.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.buylater.core.design.Dimens
import com.buylater.core.design.EmptyState
import com.buylater.core.design.SkeletonRows
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.design.animation.pressableClickable
import com.buylater.core.design.cardChrome
import com.buylater.core.design.parseColorHex
import com.buylater.core.theme.*
import com.buylater.domain.model.ShoppingList
import com.buylater.ui.lists.ListsUiState

@Composable
internal fun ListsView(
    uiState: ListsUiState,
    onListClick: (String) -> Unit,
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
            modifier = Modifier
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 20.dp,
                // 悬浮 dock 遮挡区留白（见 Dimens.BottomDockClearance）
                bottom = Dimens.BottomDockClearance,
            ),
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
                    // 默认 spec 绕过 motionScale，显式传令牌：系统"移除动画"时降级为瞬时
                    modifier = Modifier.animateItem(
                        fadeInSpec = AnimationTokens.fadeIn(),
                        fadeOutSpec = AnimationTokens.tweenStandard(),
                        placementSpec = AnimationTokens.springSettle(),
                    ),
                )
            }
        }
    }
}

@Composable
internal fun ListCard(
    list: ShoppingList,
    productCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listColor = parseColorHex(list.colorHex)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .cardChrome()
            .pressableClickable(onClick = onClick, haptic = false)
            .padding(Dimens.CardPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(IconTileCorner))
                .background(listColor.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = list.name.take(1),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = listColor,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = list.name,
                style = MaterialTheme.typography.titleMedium,
                color = AppFg,
                maxLines = 1,
            )
            Text(
                text = "$productCount 件商品",
                style = MaterialTheme.typography.bodySmall,
                color = AppFgMuted,
            )
        }
    }
}
