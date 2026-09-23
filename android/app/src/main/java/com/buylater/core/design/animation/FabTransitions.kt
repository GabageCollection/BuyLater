package com.buylater.core.design.animation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.graphics.TransformOrigin

/** FAB 从底部"长出来"的锚点：底部中心，缩放时不裁切文字 */
private val FabTransformOrigin = TransformOrigin(0.5f, 1f)

/**
 * FAB 入场：淡入 + 底部锚点弹簧放大（带回弹过冲）+ 轻微上浮。
 * 全局 FAB 与页内 FAB 共用，保证同类元素物理感一致。
 */
fun fabEnter(): EnterTransition =
    fadeIn(AnimationTokens.fadeIn()) +
        scaleIn(
            initialScale = 0.6f,
            animationSpec = AnimationTokens.springPop(),
            transformOrigin = FabTransformOrigin,
        ) +
        slideInVertically(
            initialOffsetY = { it / 2 },
            animationSpec = AnimationTokens.springSettle(),
        )

/** FAB 离场：淡出 + 快速收回（与 [fabEnter] 配对，时长令牌已随 motionScale 归零） */
fun fabExit(): ExitTransition =
    fadeOut(AnimationTokens.tweenStandard()) +
        scaleOut(
            targetScale = 0.7f,
            animationSpec = AnimationTokens.tweenStandard(),
            transformOrigin = FabTransformOrigin,
        ) +
        slideOutVertically(
            targetOffsetY = { it / 2 },
            animationSpec = AnimationTokens.tweenStandard(),
        )
