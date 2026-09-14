package com.buylater.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.core.design.Dimens
import com.buylater.core.design.EmptyState
import com.buylater.core.design.ProductRow
import com.buylater.core.design.SkeletonRows
import com.buylater.core.theme.*
import com.buylater.core.util.formatPrice
import com.buylater.domain.model.FestivalSummary
import com.buylater.domain.model.Product

import com.buylater.ui.home.components.DecisionSection
import com.buylater.ui.home.components.HeroSection
import com.buylater.ui.home.components.QuickInputCard
import com.buylater.ui.home.components.RecentSection
import com.buylater.ui.home.components.ReviewStatsSection
import com.buylater.ui.home.components.UpcomingFestivalsSection

/**
 * 首页：决策仪表盘
 *
 * 一眼告诉用户"本周需要我做什么决定"，同时保留快速记录入口。
 */
@Composable
fun HomeScreen(
    onProductClick: (String) -> Unit = {},
    onViewAllRecent: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 28.dp, bottom = Dimens.BottomDockClearance),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(AppWarmBg),
    ) {
        item(key = "hero") {
            HeroSection(uiState, onSettingsClick = onSettingsClick)
        }

        item(key = "quick_input") {
            QuickInputCard(
                value = uiState.quickInput,
                onValueChange = viewModel::onQuickInputChange,
                onSubmit = viewModel::quickRecord,
                isSaving = uiState.isSaving,
            )
        }

        if (uiState.isLoading) {
            // 冷启动加载：骨架屏避免白屏
            item(key = "loading_skeleton") {
                SkeletonRows(count = 4)
            }
        } else {
        item(key = "this_week_decision") {
            DecisionSection(
                title = "本周需决策",
                subtitle = if (uiState.thisWeekDecision.isEmpty()) "没有需要本周决定的事情" else "${uiState.thisWeekDecision.size} 件东西需要你做出决定",
                accent = if (uiState.thisWeekDecision.isEmpty()) AppStatusDot else AppStatusAttention,
                products = uiState.thisWeekDecision,
                onProductClick = onProductClick,
                onViewAll = onViewAllRecent,
            )
        }

        item(key = "this_week_review") {
            DecisionSection(
                title = "本周待复盘",
                subtitle = if (uiState.thisWeekReview.isEmpty()) "没有需要本周复盘的事情" else "${uiState.thisWeekReview.size} 件东西值得再想想",
                accent = AppStatusDot,
                products = uiState.thisWeekReview,
                onProductClick = onProductClick,
                onViewAll = onViewAllRecent,
            )
        }

        item(key = "cooling") {
            DecisionSection(
                title = "冷静期中",
                subtitle = if (uiState.inCooling.isEmpty()) "没有东西在冷静期" else "${uiState.inCooling.size} 件东西在冷静，暂不急于决定",
                accent = AppStatusDot,
                products = uiState.inCooling,
                onProductClick = onProductClick,
                onViewAll = onViewAllRecent,
            )
        }

        item(key = "festivals") {
            UpcomingFestivalsSection(
                festivals = uiState.upcomingFestivals,
            )
        }

        item(key = "review") {
            ReviewStatsSection(stats = uiState.reviewStats)
        }

        item(key = "recent") {
            RecentSection(
                products = uiState.recent,
                onProductClick = onProductClick,
                onViewAll = onViewAllRecent,
            )
        }
        }
    }
}

