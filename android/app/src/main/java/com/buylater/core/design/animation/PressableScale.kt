package com.buylater.core.design.animation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput

fun Modifier.pressableScale(
    scale: Float = AnimationTokens.PressScale,
    enabled: Boolean = true,
    onClick: () -> Unit,
): Modifier = composed {
    var isPressed by remember { mutableStateOf(false) }
    val scaleState by animateFloatAsState(
        targetValue = if (isPressed && enabled) scale else 1f,
        animationSpec = AnimationTokens.tweenFast(),
        label = "PressScale",
    )

    this
        .graphicsLayer {
            scaleX = scaleState
            scaleY = scaleState
        }
        .pointerInput(enabled, scale, onClick) {
            if (!enabled) return@pointerInput
            awaitPointerEventScope {
                isPressed = false // 重置状态
                while (true) {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    try {
                        val up = waitForUpOrCancellation()
                        if (up != null) onClick()
                    } finally {
                        isPressed = false
                    }
                }
            }
        }
}
