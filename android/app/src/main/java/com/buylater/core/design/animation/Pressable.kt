package com.buylater.core.design.animation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role

/**
 * 统一的按压反馈：按下时缩放到 [AnimationTokens.PressScale]，可选轻触觉反馈。
 * 卡片/胶囊等主要可点击元素一律用它，替代裸 `clickable` 与各处手写的动画。
 *
 * @param haptic 列表项等密集元素建议传 false，避免连续触发触觉反馈
 * @param enabled 为 false 时不可点击、也不播放按压缩放
 */
@Composable
fun Modifier.pressableClickable(
    onClick: () -> Unit,
    role: Role? = Role.Button,
    haptic: Boolean = true,
    enabled: Boolean = true,
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) AnimationTokens.PressScale else 1f,
        animationSpec = AnimationTokens.tweenFast(),
        label = "pressScale",
    )
    val haptics = LocalHapticFeedback.current
    this.graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            role = role,
            enabled = enabled,
        ) {
            if (haptic) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        }
}
