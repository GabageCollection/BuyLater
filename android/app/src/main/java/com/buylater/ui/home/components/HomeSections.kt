package com.buylater.ui.home.components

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
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.design.ProductRow
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import com.buylater.core.theme.*
import com.buylater.ui.home.HomeUiState
import com.buylater.core.util.formatPrice
import com.buylater.domain.model.FestivalSummary
import com.buylater.domain.model.Product

internal const val DAYS_IN_WEEK = 7

internal val QuickInputCorner = PillCorner
internal val QuickButtonCorner = 20.dp
internal val CardCornerRadius = CardCorner

@Composable
internal fun HeroSection(
    uiState: HomeUiState,
    modifier: Modifier = Modifier,
    onSettingsClick: () -> Unit = {},
) {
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
            text = uiState.headerTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = AppFg,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 28.dp),
        )
    }
}

@Composable
internal fun QuickInputCard(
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
internal fun QuickRecordButton(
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
                text = "快速记录",
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
internal fun DecisionSection(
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
internal fun ViewAllChip(onClick: () -> Unit) {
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
internal fun UpcomingFestivalsSection(
    festivals: List<FestivalSummary>,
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
internal fun FestivalCard(festival: FestivalSummary, modifier: Modifier = Modifier) {
    val daysUntil = com.buylater.domain.model.getDaysUntil(festival.festival.date)
    val daysLabel = when (daysUntil) {
        0 -> "今天"
        1 -> "明天"
        else -> "还有 ${daysUntil} 天"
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
            Text(
                text = festival.festival.name.take(1),
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(festival.festival.color),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = festival.festival.name,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = AppFg,
            )
            Text(
                text = "${festival.totalCount} 件商品 · 目标 ${formatPrice(festival.products.sumOf { it.targetPrice ?: it.currentPrice ?: 0.0 })}",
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
internal fun ReviewStatsSection(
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
        val purchasedSubtext = if (stats.purchasedCount == 0) "暂无冲动购买" else "冲动购买 ${stats.purchasedCount} 件"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(CardCornerRadius))
                .border(1.dp, AppBorder, RoundedCornerShape(CardCornerRadius))
                .background(AppCardBg)
                .padding(18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            ReviewStat("已购", stats.purchasedCount.toString(), purchasedSubtext)
            ReviewStat("放弃", stats.abandonedCount.toString(), "省下 ${formatPrice(stats.abandonedTotalSaved)}")
            ReviewStat("达目标价", stats.priceReachedCount.toString(), "推荐关注")
        }
    }
}

@Composable
internal fun ReviewStat(label: String, value: String, subtext: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        // 数值变化时向上滚动切换，强化"复盘数据在变化"的感知
        AnimatedContent(
            targetState = value,
            transitionSpec = {
                (slideInVertically(animationSpec = AnimationTokens.enter()) { it / 2 } + fadeIn(AnimationTokens.fadeIn())) togetherWith
                    (slideOutVertically(animationSpec = AnimationTokens.exit()) { -it / 2 } + fadeOut(AnimationTokens.tweenStandard()))
            },
            label = "reviewStatValue",
        ) { v ->
            Text(v, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = AppFg)
        }
        Spacer(Modifier.height(3.dp))
        Text(label, fontSize = 12.sp, color = AppFgMuted)
        Spacer(Modifier.height(2.dp))
        Text(subtext, fontSize = 11.sp, color = AppFgSecondary)
    }
}

@Composable
internal fun RecentSection(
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
                text = "最近记录的",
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
                message = "最近有想买的东西吗？\n先在这里记下来，等合适的时候再决定。",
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
