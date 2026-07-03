package com.buylater.core.design.animation

import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle

/**
 * 数字变化动画：默认 400 ms ease-out-cubic，符合 Claude 柔和节奏
 */
@Composable
fun AnimatedCount(
    count: Int,
    style: TextStyle,
    modifier: Modifier = Modifier,
    durationMillis: Int = AnimationTokens.DurationSlow,
) {
    val animatedCount by animateIntAsState(
        targetValue = count,
        animationSpec = tween(durationMillis, easing = EaseOutCubic),
        label = "animatedCount",
    )

    Text(
        text = animatedCount.toString(),
        style = style,
        modifier = modifier,
    )
}
