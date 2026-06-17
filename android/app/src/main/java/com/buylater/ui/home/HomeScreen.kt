package com.buylater.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.ui.home.components.*

@Composable
fun HomeScreen(
    onProductClick: (String) -> Unit = {},
    onViewAllFestivals: () -> Unit = {},
    onViewAllRecent: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // 标题
        item {
            Text(
                "BuyLater",
                style = MaterialTheme.typography.displayLarge,
            )
            Text(
                "先记录下来，等合适的时候再决定。",
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // 决策概览卡片
        item {
            OverviewCard(stats = uiState.overviewStats)
        }

        // 已达到目标价
        if (uiState.priceReachedProducts.isNotEmpty()) {
            item {
                PriceReachedSection(
                    products = uiState.priceReachedProducts,
                    onProductClick = onProductClick,
                )
            }
        }

        // 今日关注
        if (uiState.todayFocus.isNotEmpty()) {
            item {
                TodayFocusSection(
                    items = uiState.todayFocus,
                    onProductClick = onProductClick,
                    onQuickDecision = viewModel::quickDecision,
                )
            }
        }

        // 冷静期即将结束
        if (uiState.coolingEndingProducts.isNotEmpty()) {
            item {
                CoolingEndingSection(
                    products = uiState.coolingEndingProducts,
                    onProductClick = onProductClick,
                )
            }
        }

        // 状态统计网格
        item {
            StatusSummaryGrid(
                statusCounts = uiState.statusCounts,
                totalCount = uiState.totalCount,
                onStatusClick = { },
            )
        }

        // 即将到来的购物节
        item {
            UpcomingFestivalSection(
                festivals = uiState.upcomingFestivals,
                onFestivalClick = onViewAllFestivals,
                onViewAll = onViewAllFestivals,
            )
        }

        // 最近新增
        item {
            RecentItemsSection(
                products = uiState.recentProducts,
                onProductClick = onProductClick,
                onViewAll = onViewAllRecent,
            )
        }
    }
}
