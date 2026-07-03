package com.buylater.core.design.animation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.runtime.Composable
import androidx.compose.animation.core.tween
import androidx.compose.ui.Modifier

/**
 * 错位列出动画：每项延迟 40 ms，淡入 + 轻微上滑
 */
@Composable
fun StaggeredVisibility(
    visible: Boolean,
    index: Int,
    modifier: Modifier = Modifier,
    delayMillisPerItem: Int = AnimationTokens.StaggerDelay,
    content: @Composable () -> Unit,
) {
    val delayMillis = index * delayMillisPerItem
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(
            animationSpec = tween(
                durationMillis = AnimationTokens.DurationNormal,
                delayMillis = delayMillis,
                easing = AnimationTokens.EaseOut,
            ),
        ) + slideInVertically(
            initialOffsetY = { it / 4 },
            animationSpec = tween(
                durationMillis = AnimationTokens.DurationSlow,
                delayMillis = delayMillis,
                easing = AnimationTokens.EaseOut,
            ),
        ),
    ) {
        content()
    }
}
