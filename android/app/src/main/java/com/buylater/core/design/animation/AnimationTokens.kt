package com.buylater.core.design.animation

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween

object AnimationTokens {
    /** 快速动画时长，单位：毫秒 */
    const val DurationFast = 150
    /** 标准动画时长，单位：毫秒 */
    const val DurationNormal = 250
    /** 慢速动画时长，单位：毫秒 */
    const val DurationSlow = 350

    val EasingStandard: Easing = FastOutSlowInEasing
    val EasingEmphasized: Easing = LinearOutSlowInEasing

    /** 按下时的缩放比例（0.97 = 97%） */
    const val PressScale = 0.97f
    /** 底部导航图标选中时的缩放比例（1.15 = 115%） */
    const val NavIconScale = 1.15f

    fun <T> tweenStandard(durationMillis: Int = DurationNormal): TweenSpec<T> =
        tween(durationMillis, easing = EasingStandard)

    fun <T> tweenEmphasized(durationMillis: Int = DurationSlow): TweenSpec<T> =
        tween(durationMillis, easing = EasingEmphasized)

    fun <T> tweenFast(durationMillis: Int = DurationFast): TweenSpec<T> =
        tween(durationMillis, easing = EasingStandard)
}
