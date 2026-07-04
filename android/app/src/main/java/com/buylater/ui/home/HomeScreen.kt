package com.buylater.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import com.buylater.core.design.EmptyState
import com.buylater.core.design.ProductRow
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.theme.*
import com.buylater.core.util.formatPrice
import com.buylater.domain.model.Product
import com.buylater.domain.model.UpcomingFestival
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private const val DAYS_IN_WEEK = 7

private val QuickInputCorner = PillCorner
private val QuickButtonCorner = 20.dp
private val CardCornerRadius = CardCorner

/**
 * 首页：决策仪表盘
 *
 * 一眼告诉用户“本周需要我做什么决定”，同时保留快速记录入口。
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
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(AppWarmBg),
    ) {
        item(key = "hero") {
            HeroSection(uiState, onSettingsClick)
        }

        item(key = "quick_input") {
            QuickInputCard(
                value = uiState.quickInput,
                onValueChange = viewModel::onQuickInputChange,
                onSubmit = viewModel::quickRecord,
                isSaving = uiState.isSaving,
            )
        }

        item(key = "this_week") {
            ThisWeekSection(
                products = uiState.thisWeekDecisions,
                onProductClick = onProductClick,
                onViewAll = onViewAllRecent,
            )
        }

        item(key = "cooling") {
            CoolingSection(
                products = uiState.coolingProducts,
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
            RecentUndecidedSection(
                products = uiState.recentUndecidedProducts,
                onProductClick = onProductClick,
                onViewAll = onViewAllRecent,
            )
        }
    }
}

@Composable
private fun HeroSection(
    uiState: HomeUiState,
    onSettingsClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val summary = buildSummary(uiState)
    Box(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "BuyLater",
            style = MaterialTheme.typography.bodyMedium,
            color = AppFgMuted,
            modifier = Modifier.align(Alignment.TopCenter),
        )
        IconButton(
            onClick = onSettingsClick,
            modifier = Modifier.align(Alignment.TopEnd),
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "设置",
                tint = AppFgMuted,
                modifier = Modifier.size(22.dp),
            )
        }
        Text(
            text = summary,
            style = MaterialTheme.typography.headlineMedium,
            color = AppFg,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 28.dp),
        )
    }
}

private fun buildSummary(uiState: HomeUiState): String {
    val decisionCount = uiState.thisWeekDecisions.size
    val coolingCount = uiState.coolingProducts.size
    val upcomingCount = uiState.upcomingFestivals.size

    return when {
        decisionCount > 0 -> "本周有 ${decisionCount} 件东西值得再想想"
        coolingCount > 0 -> "有 ${coolingCount} 件东西正在冷静中"
        upcomingCount > 0 -> "${upcomingCount} 个购物节快到了"
        uiState.totalCount > 0 -> "暂时没有紧迫的决策，保持关注就好"
        else -> "有什么想买但暂时没买的东西？"
    }
}

@Composable
private fun QuickInputCard(
    value: String,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit,
    isSaving: Boolean,
    modifier: Modifier = Modifier,
) {
    val hasInput = value.isNotBlank()

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .clip(RoundedCornerShape(QuickInputCorner))
                .border(1.dp, AppBorder, RoundedCornerShape(QuickInputCorner))
                .background(AppCardBg),
            contentAlignment = Alignment.Center,
        ) {
            TextField(
                value = value,
                onValueChange = onValueChange,
                placeholder = {
                    Text(
                        "想买什么？先写下来…",
                        fontSize = 16.sp,
                        color = AppFgMuted,
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                colors = TextFieldDefaults.colors(
                    unfocusedContainerColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                    errorIndicatorColor = Color.Transparent,
                ),
                textStyle = LocalTextStyle.current.copy(
                    fontSize = 16.sp,
                    color = AppFg,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        QuickRecordButton(
            hasInput = hasInput,
            isSaving = isSaving,
            onClick = onSubmit,
        )
    }
}

@Composable
private fun QuickRecordButton(
    hasInput: Boolean,
    isSaving: Boolean,
    onClick: () -> Unit,
) {
    val containerColor = when {
        isSaving -> AppDisabledBg
        hasInput -> AppFg
        else -> AppDisabledBg
    }
    val contentColor = when {
        isSaving -> AppFgMuted
        hasInput -> AppCardBg
        else -> AppFgMuted
    }

    Button(
        onClick = onClick,
        enabled = hasInput && !isSaving,
        shape = RoundedCornerShape(QuickButtonCorner),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor,
            disabledContentColor = contentColor,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp),
    ) {
        if (isSaving) {
            CircularProgressIndicator(
                color = AppFgMuted,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp),
            )
        } else {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "+ 快速记录",
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun ThisWeekSection(
    products: List<Product>,
    onProductClick: (String) -> Unit,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DecisionSection(
        modifier = modifier,
        title = "本周需决策",
        subtitle = if (products.isEmpty()) "没有需要本周决定的事情" else "${products.size} 件东西需要你关注",
        accent = if (products.isEmpty()) AppStatusDot else AppStatusAttention,
        products = products,
        onProductClick = onProductClick,
        onViewAll = onViewAll,
    )
}

@Composable
private fun CoolingSection(
    products: List<Product>,
    onProductClick: (String) -> Unit,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DecisionSection(
        modifier = modifier,
        title = "冷静期中",
        subtitle = if (products.isEmpty()) "没有东西在冷静期" else "${products.size} 件东西在冷静，暂不急于决定",
        accent = AppStatusDot,
        products = products,
        onProductClick = onProductClick,
        onViewAll = onViewAll,
    )
}

@Composable
private fun DecisionSection(
    title: String,
    subtitle: String,
    accent: Color,
    products: List<Product>,
    onProductClick: (String) -> Unit,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(accent, RoundedCornerShape(50)),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = AppFg,
                )
            }
            if (products.isNotEmpty()) {
                ViewAllChip(onClick = onViewAll)
            }
        }

        if (products.isEmpty()) {
            Text(
                text = subtitle,
                fontSize = 14.sp,
                color = AppFgMuted,
            )
        } else {
            Column {
                products.take(3).forEachIndexed { index, product ->
                    ProductRow(
                        product = product,
                        onClick = { onProductClick(product.id) },
                        showDivider = index < products.lastIndex.coerceAtMost(2),
                    )
                }
            }
        }
    }
}

@Composable
private fun ViewAllChip(onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(
            text = "查看全部",
            fontSize = 13.sp,
            color = AppFgMuted,
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = AppFgMuted,
            modifier = Modifier.size(14.dp),
        )
    }
}

@Composable
private fun UpcomingFestivalsSection(
    festivals: List<UpcomingFestival>,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "快到了的购物节",
            style = MaterialTheme.typography.titleMedium,
            color = AppFg,
        )
        Spacer(modifier = Modifier.height(12.dp))

        if (festivals.isEmpty()) {
            Text(
                text = "7 天内没有关联商品的购物节",
                fontSize = 14.sp,
                color = AppFgMuted,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                festivals.forEach { festival ->
                    FestivalCard(festival = festival)
                }
            }
        }
    }
}

@Composable
private fun FestivalCard(festival: UpcomingFestival, modifier: Modifier = Modifier) {
    val daysLabel = when (festival.daysUntil) {
        0 -> "今天"
        1 -> "明天"
        else -> "还有 ${festival.daysUntil} 天"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(CardCornerRadius))
            .border(1.dp, AppBorder, RoundedCornerShape(CardCornerRadius))
            .background(AppCardBg)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .background(AppSubtleBg, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(festival.festival.emoji, fontSize = 22.sp)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = festival.festival.name,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = AppFg,
            )
            Text(
                text = "${festival.productCount} 件商品 · 目标 ¥${formatPrice(festival.targetTotal)}",
                fontSize = 12.sp,
                color = AppFgMuted,
            )
        }
        Box(
            modifier = Modifier
                .background(AppSubtleBg, RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Text(
                text = daysLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = AppFgSecondary,
            )
        }
    }
}

@Composable
private fun ReviewStatsSection(
    stats: com.buylater.ui.festival.ReviewStats,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "决策复盘",
            style = MaterialTheme.typography.titleMedium,
            color = AppFg,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(CardCornerRadius))
                .border(1.dp, AppBorder, RoundedCornerShape(CardCornerRadius))
                .background(AppCardBg)
                .padding(18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            ReviewStat("已购", stats.purchasedCount.toString(), "暂无冲动购买")
            ReviewStat("放弃", stats.abandonedCount.toString(), "省下 ¥${formatPrice(stats.abandonedTotalSaved)}")
            ReviewStat("达目标价", stats.priceReachedCount.toString(), "推荐关注")
        }
    }
}

@Composable
private fun ReviewStat(label: String, value: String, subtext: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = AppFg)
        Spacer(Modifier.height(3.dp))
        Text(label, fontSize = 12.sp, color = AppFgMuted)
        Spacer(Modifier.height(2.dp))
        Text(subtext, fontSize = 11.sp, color = AppFgSecondary)
    }
}

@Composable
private fun RecentUndecidedSection(
    products: List<Product>,
    onProductClick: (String) -> Unit,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "最近犹豫的",
                style = MaterialTheme.typography.titleMedium,
                color = AppFg,
            )
            if (products.isNotEmpty()) {
                ViewAllChip(onClick = onViewAll)
            }
        }

        if (products.isEmpty()) {
            EmptyState(
                icon = "🤔",
                message = "最近有犹豫要不要买的东西吗？\n先在这里记下来，等合适的时候再决定。",
            )
        } else {
            Column {
                products.forEachIndexed { index, product ->
                    ProductRow(
                        product = product,
                        onClick = { onProductClick(product.id) },
                        showDivider = index < products.lastIndex,
                    )
                }
            }
        }
    }
}

private fun formatListDate(instant: Instant?): String? {
    if (instant == null) return null
    return instant.atZone(ZoneId.systemDefault())
        .toLocalDateTime()
        .format(DateTimeFormatter.ofPattern("M/d"))
}
