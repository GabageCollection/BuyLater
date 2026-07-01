package com.buylater.core.design.animation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.runtime.Composable
import androidx.compose.animation.core.tween
import androidx.compose.ui.Modifier

@Composable
fun StaggeredVisibility(
    visible: Boolean,
    index: Int,
    modifier: Modifier = Modifier,
    delayMillisPerItem: Int = 50,
    content: @Composable () -> Unit,
) {
    val delayMillis = index * delayMillisPerItem
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(
            animationSpec = tween(
                durationMillis = AnimationTokens.DurationSlow,
                delayMillis = delayMillis,
                easing = AnimationTokens.EasingEmphasized,
            ),
        ) + slideInVertically(
            initialOffsetY = { it / 4 },
            animationSpec = tween(
                durationMillis = AnimationTokens.DurationSlow,
                delayMillis = delayMillis,
                easing = AnimationTokens.EasingEmphasized,
            ),
        ),
    ) {
        content()
    }
}
