package com.buylater.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.core.design.animation.StaggeredVisibility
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
        item(key = "header") {
            StaggeredVisibility(visible = true, index = 0) {
                Column {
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
            }
        }

        // 决策概览卡片
        item(key = "overview") {
            StaggeredVisibility(visible = true, index = 1) {
                OverviewCard(stats = uiState.overviewStats)
            }
        }

        // 已达到目标价
        if (uiState.priceReachedProducts.isNotEmpty()) {
            item(key = "price_reached") {
                StaggeredVisibility(visible = true, index = 2) {
                    PriceReachedSection(
                        products = uiState.priceReachedProducts,
                        onProductClick = onProductClick,
                    )
                }
            }
        }

        // 今日关注
        if (uiState.todayFocus.isNotEmpty()) {
            item(key = "today_focus") {
                StaggeredVisibility(visible = true, index = 3) {
                    TodayFocusSection(
                        items = uiState.todayFocus,
                        onProductClick = onProductClick,
                        onQuickDecision = viewModel::quickDecision,
                    )
                }
            }
        }

        // 冷静期即将结束
        if (uiState.coolingEndingProducts.isNotEmpty()) {
            item(key = "cooling_ending") {
                StaggeredVisibility(visible = true, index = 4) {
                    CoolingEndingSection(
                        products = uiState.coolingEndingProducts,
                        onProductClick = onProductClick,
                    )
                }
            }
        }

        // 状态统计网格
        item(key = "status_summary") {
            StaggeredVisibility(visible = true, index = 5) {
                StatusSummaryGrid(
                    statusCounts = uiState.statusCounts,
                    totalCount = uiState.totalCount,
                    onStatusClick = { },
                )
            }
        }

        // 最近新增
        item(key = "recent_items") {
            StaggeredVisibility(visible = true, index = 6) {
                RecentItemsSection(
                    products = uiState.recentProducts,
                    onProductClick = onProductClick,
                    onViewAll = onViewAllRecent,
                )
            }
        }

        // 即将到来的购物节
        item(key = "upcoming_festivals") {
            StaggeredVisibility(visible = true, index = 7) {
                UpcomingFestivalSection(
                    festivals = uiState.upcomingFestivals,
                    onFestivalClick = onViewAllFestivals,
                    onViewAll = onViewAllFestivals,
                )
            }
        }
    }
}
