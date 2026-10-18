package com.buylater.core.design

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.theme.AppBorder
import com.buylater.core.theme.AppFg
import com.buylater.core.design.Dimens

/**
 * 预算进度条：4dp 细线，深棕灰填充，暖灰轨道。
 */
@Composable
fun BudgetBar(percentage: Int, modifier: Modifier = Modifier) {
    // 进度变化时平滑过渡，而不是跳变
    val animatedFraction by animateFloatAsState(
        targetValue = minOf(percentage, 100).coerceAtLeast(0) / 100f,
        animationSpec = AnimationTokens.tweenStandard(AnimationTokens.DurationSlow),
        label = "budgetProgress",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(Dimens.BudgetBarHeight)
            .clip(com.buylater.core.theme.CapsuleShape)
            .background(AppBorder),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction = animatedFraction)
                .fillMaxHeight()
                .clip(com.buylater.core.theme.CapsuleShape)
                .background(AppFg),
        )
    }
}
