package com.buylater.core.design.animation

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween

object AnimationTokens {
    /**
     * 全局动效缩放：1f 正常，0f 关闭。
     * 由 MainActivity 同步系统"移除动画"（ANIMATOR_DURATION_SCALE）设置；
     * 为 0 时所有 tween 时长归零，动画瞬时完成。
     */
    @Volatile
    var motionScale: Float = 1f

    private fun duration(ms: Int): Int = (ms * motionScale).toInt()

    /** 微交互：按压反馈，单位：毫秒 */
    const val DurationFast = 150

    /** 标准元素淡入/切换，单位：毫秒 */
    const val DurationNormal = 200

    /** 页面/卡片展开等稍慢的过渡，单位：毫秒 */
    const val DurationSlow = 220

    /** Sheet 弹窗展开，单位：毫秒 */
    const val DurationSheet = 220

    /** 错列出现每项延迟，单位：毫秒 */
    const val StaggerDelay = 40

    /** 柔和 ease-out：元素淡入、卡片展开 */
    val EaseOutSoft: Easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

    /** 更克制的 ease-out：页面切换 */
    val EaseOut: Easing = CubicBezierEasing(0.33f, 1f, 0.68f, 1f)

    /** Material 标准 easing */
    val EasingStandard: Easing = FastOutSlowInEasing

    /** 兼容旧名的强调 easing */
    @Deprecated("使用 EaseOutSoft", ReplaceWith("EaseOutSoft"))
    val EasingEmphasized: Easing = EaseOutSoft

    /** 按下时的缩放比例 */
    const val PressScale = 0.98f

    /** 底部导航图标选中时的缩放比例 */
    const val NavIconScale = 1.15f

    fun <T> tweenStandard(durationMillis: Int = DurationNormal): TweenSpec<T> =
        tween(duration(durationMillis), easing = EasingStandard)

    fun <T> tweenEmphasized(durationMillis: Int = DurationSlow): TweenSpec<T> =
        tween(duration(durationMillis), easing = EaseOutSoft)

    fun <T> tweenFast(durationMillis: Int = DurationFast): TweenSpec<T> =
        tween(duration(durationMillis), easing = EasingStandard)

    fun <T> fadeIn(durationMillis: Int = DurationNormal): TweenSpec<T> =
        tween(duration(durationMillis), easing = EaseOutSoft)

    fun <T> enter(durationMillis: Int = DurationSlow): TweenSpec<T> =
        tween(duration(durationMillis), easing = EaseOut)
}
