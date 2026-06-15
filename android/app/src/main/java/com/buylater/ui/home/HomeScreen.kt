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
import com.buylater.ui.home.components.RecentItemsSection
import com.buylater.ui.home.components.StatusSummaryGrid
import com.buylater.ui.home.components.UpcomingFestivalSection

@Composable
fun HomeScreen(
    onProductClick: (String) -> Unit = {},
    onViewAllFestivals: () -> Unit = {},
    onViewAllRecent: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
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
        item {
            StatusSummaryGrid(
                statusCounts = uiState.statusCounts,
                totalCount = uiState.totalCount,
                onStatusClick = { /* 可以后续实现导航到清单筛选 */ },
            )
        }
        item {
            UpcomingFestivalSection(
                festivals = uiState.upcomingFestivals,
                onFestivalClick = onViewAllFestivals,
                onViewAll = onViewAllFestivals,
            )
        }
        item {
            RecentItemsSection(
                products = uiState.recentProducts,
                onProductClick = onProductClick,
                onViewAll = onViewAllRecent,
            )
        }
    }
}
