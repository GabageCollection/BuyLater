package com.buylater.core.design

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.theme.AppCardBg
import com.buylater.core.theme.AppDisabledBg
import com.buylater.core.theme.AppShapes

@Composable
fun Placeholder(
    modifier: Modifier = Modifier,
    shape: CornerBasedShape = AppShapes.extraSmall,
    baseColor: Color = AppDisabledBg,
    highlightColor: Color = AppCardBg,
) {
    // 系统"移除动画"时不启动 shimmer 无限循环，直接渲染静态底色
    if (!AnimationTokens.isMotionEnabled) {
        Box(modifier = modifier.clip(shape).background(baseColor))
        return
    }
    val infiniteTransition = rememberInfiniteTransition(label = "placeholderShimmer")
    val translateAnim by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                (1200 * AnimationTokens.motionScale).toInt(),
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "placeholderTranslate",
    )

    val brush = Brush.linearGradient(
        colors = listOf(baseColor, highlightColor, baseColor),
        start = Offset(translateAnim - 200, 0f),
        end = Offset(translateAnim, 0f),
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(brush),
    )
}
