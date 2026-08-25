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
 * 统一的按压反馈：按下时缩放到 [AnimationTokens.PressScale] 并触发轻触觉反馈。
 * 用于卡片/胶囊等主要可点击元素，替代裸 `clickable`。
 */
@Composable
fun Modifier.pressableClickable(
    onClick: () -> Unit,
    role: Role? = Role.Button,
    haptic: Boolean = true,
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) AnimationTokens.PressScale else 1f,
        animationSpec = AnimationTokens.tweenFast(),
        label = "pressScale",
    )
    val haptics = LocalHapticFeedback.current
    this.graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = interactionSource, indication = null, role = role) {
            if (haptic) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        }
}
