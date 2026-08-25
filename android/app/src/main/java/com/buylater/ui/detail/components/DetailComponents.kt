@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.buylater.ui.detail.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.core.design.EmptyState
import com.buylater.core.design.InfoRow
import com.buylater.core.design.SectionCard
import com.buylater.core.design.StatusChip
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.theme.*
import com.buylater.core.util.*
import com.buylater.domain.model.Priority
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductAction
import com.buylater.domain.model.ProductActionItem
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.getAvailableActions
import com.buylater.ui.detail.components.ProductDetailSkeleton

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun DetailActionBar(
    actions: List<ProductActionItem>,
    onAction: (ProductAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val primaryAction = actions.firstOrNull { it.isPrimary }?.action
    val secondaryActions = actions.filter { !it.isPrimary }.map { it.action }
    // 决策动作带轻触觉反馈，强化"做了一个决定"的确认感
    val haptics = LocalHapticFeedback.current
    val hapticAction: (ProductAction) -> Unit = { action ->
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        onAction(action)
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shadowElevation = 0.dp,
        color = AppCardBg,
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppCardBg)
                .border(
                    width = 1.dp,
                    color = AppBorder,
                    shape = RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                    ),
                )
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // 主按钮
            if (primaryAction != null) {
                Button(
                    onClick = { hapticAction(primaryAction) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppFg,
                        contentColor = AppCardBg,
                    ),
                ) {
                    Text(
                        primaryAction.label,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = AppCardBg,
                    )
                }
            }
            // 次按钮：横向滚动，避免过多时换行导致高度过大
            if (secondaryActions.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(secondaryActions.size) { index ->
                        val action = secondaryActions[index]
                        OutlinedButton(
                            onClick = { hapticAction(action) },
                            modifier = Modifier.height(42.dp),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, AppBorder),
                            contentPadding = PaddingValues(horizontal = 14.dp),
                        ) {
                            Text(
                                action.label,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = AppFgSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}
// ===== 一句话决策总结 =====
@Composable
internal fun DecisionSummaryLine(product: Product, modifier: Modifier = Modifier) {
    val (title, subtitle) = when {
        product.status == ProductStatus.BOUGHT ->
            "已购买" to "这件商品已经购买完成"
        product.status == ProductStatus.ABANDONED ->
            "已放弃" to (product.abandonedReason ?: "已经决定不买")
        product.isPriceReached ->
            "可以考虑购买" to "当前价格已达到或低于目标价"
        calculateCooling(product.coolingStartAt, product.coolingEndAt)?.expired == false ->
            "还在冷静期" to "先不急着决定，等冷静期结束再评估"
        product.targetPrice != null && product.currentPrice != null && product.currentPrice > product.targetPrice ->
            "再等等" to "还没达到目标价，可以继续关注价格"
        product.festivalId != null ->
            "等购物节" to "可以等到购物节再决定"
        product.reminderDate != null ->
            "已设提醒" to "到提醒日期再来看"
        else ->
            "暂无明确条件" to "可以设置目标价或提醒日期，帮助自己做决定"
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(AppAccentStrong, RoundedCornerShape(50)),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = AppFg,
            )
            Text(
                subtitle,
                fontSize = 12.sp,
                color = AppFgMuted,
            )
        }
    }
}
@Composable
internal fun DetailTagChip(text: String) {
    Text(
        text = text,
        fontSize = 12.sp,
        color = AppFg,
        modifier = Modifier
            .background(AppSubtleBg, RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 5.dp),
    )
}
@Composable
internal fun DetailListChip(name: String) {
    Text(
        text = name,
        fontSize = 12.sp,
        color = AppFgSecondary,
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(AppSubtleBg)
            .padding(horizontal = 12.dp, vertical = 5.dp),
    )
}
