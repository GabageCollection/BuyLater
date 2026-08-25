@file:OptIn(ExperimentalMaterial3Api::class)

package com.buylater.ui.festival.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.core.design.BudgetBar
import com.buylater.core.design.EmptyState
import com.buylater.core.design.StatusChip
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.theme.*
import com.buylater.ui.festival.FestivalGroup
import com.buylater.core.util.getCategoryEmoji
import com.buylater.core.util.formatPrice
import com.buylater.domain.model.FESTIVAL_COLOR_OPTIONS
import com.buylater.domain.model.ShoppingFestival
import com.buylater.ui.festival.components.MonthlyReviewCard
import com.buylater.ui.festival.components.ReviewStatsCard
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

internal const val DAYS_IN_WEEK = 7
internal val CardCornerRadius = CardCorner

@Composable
internal fun ExpandableSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = AnimationTokens.tweenFast(),
        label = "expandRotation",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { expanded = !expanded }
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                fontSize = 14.sp,
                color = AppFgMuted,
            )
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = AppFgMuted,
                modifier = Modifier
                    .size(18.dp)
                    .rotate(rotation),
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(AnimationTokens.tweenEmphasized()) + fadeIn(AnimationTokens.fadeIn()),
            exit = shrinkVertically(AnimationTokens.tweenStandard()) + fadeOut(AnimationTokens.tweenStandard()),
        ) {
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FestivalGroupCard(
    group: FestivalGroup,
    onEditDate: (ShoppingFestival) -> Unit,
    onDelete: (ShoppingFestival) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable { mutableStateOf(!group.hasEnded && group.stats.itemCount > 0) }
    val daysLabel = when (group.daysUntil) {
        0 -> "今天"
        1 -> "明天"
        else -> "还有 ${group.daysUntil} 天"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(CardCornerRadius))
            .border(1.dp, AppBorder, RoundedCornerShape(CardCornerRadius))
            .background(AppCardBg)
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(AppSubtleBg, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = group.festival.name.take(1),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(group.festival.color),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    group.festival.name,
                    fontWeight = FontWeight.Medium,
                    fontSize = 16.sp,
                    color = AppFg,
                )
                Text(
                    if (group.stats.itemCount == 0) "暂无商品" else "${group.stats.itemCount} 件商品 · 目标 ¥${formatPrice(group.stats.targetTotal)}",
                    fontSize = 13.sp,
                    color = AppFgMuted,
                )
            }
            Box(
                modifier = Modifier
                    .background(AppSubtleBg, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text(
                    daysLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (group.daysUntil <= 3) AppAccent else AppFgSecondary,
                )
            }
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "修改日期",
                tint = AppFgMuted,
                modifier = Modifier
                    .size(18.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .clickable { onEditDate(group.festival) },
            )
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "删除购物节",
                tint = AppFgMuted,
                modifier = Modifier
                    .size(18.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .clickable { onDelete(group.festival) },
            )
            val rotation by animateFloatAsState(
                targetValue = if (expanded) 180f else 0f,
                animationSpec = AnimationTokens.tweenFast(),
                label = "expandRotation",
            )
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
            enter = expandVertically(AnimationTokens.tweenEmphasized()) + fadeIn(AnimationTokens.fadeIn()),
            exit = shrinkVertically(AnimationTokens.tweenStandard()) + fadeOut(AnimationTokens.tweenStandard()),
        ) {
            Column(modifier = Modifier.padding(top = 14.dp)) {
                if (group.stats.itemCount > 0 && group.stats.targetTotal > 0) {
                    BudgetBar(
                        percentage = minOf(100, ((group.stats.currentTotal / maxOf(1.0, group.stats.targetTotal)) * 100).toInt()),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            "当前 ¥${formatPrice(group.stats.currentTotal)}",
                            fontSize = 12.sp,
                            color = AppFgSecondary,
                        )
                        Text(
                            "目标 ¥${formatPrice(group.stats.targetTotal)}",
                            fontSize = 12.sp,
                            color = AppFgMuted,
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
                group.stats.products.forEach { p ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatusChip(status = p.status)
                        Text(
                            "${getCategoryEmoji(p.categoryId)} ${p.title}",
                            fontSize = 14.sp,
                            color = AppFg,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (p.currentPrice != null) {
                            Text(
                                "¥${formatPrice(p.currentPrice)}",
                                fontSize = 12.sp,
                                color = AppFgMuted,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            )
                        }
                    }
                }
            }
        }
    }
}
