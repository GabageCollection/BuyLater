package com.buylater.core.design

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.material3.Badge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.theme.AppCardBg
import com.buylater.core.theme.AppFg
import com.buylater.core.theme.AppNumBadge

/**
 * 筛选生效数量徽标：有筛选条件时带回弹缩放出现，清空筛选时淡出。
 * 商品概览页与清单详情页的筛选入口共用。
 */
@Composable
fun FilterCountBadge(
    count: Int,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = count > 0,
        modifier = modifier,
        enter = fadeIn(AnimationTokens.fadeIn()) + scaleIn(
            initialScale = 0.6f,
            animationSpec = AnimationTokens.springPop(),
        ),
        exit = fadeOut(AnimationTokens.tweenStandard()),
    ) {
        Badge(containerColor = AppFg) {
            Text(
                count.toString(),
                style = AppNumBadge,
                color = AppCardBg,
            )
        }
    }
}
