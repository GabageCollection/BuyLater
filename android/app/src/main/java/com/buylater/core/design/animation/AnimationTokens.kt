package com.buylater.core.design.animation

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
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

    /** 页面级导航过渡，单位：毫秒（整屏位移需要比元素淡入更从容） */
    const val DurationScreen = 300

    /** 错列出现每项延迟，单位：毫秒 */
    const val StaggerDelay = 40

    /** 柔和 ease-out：元素淡入、卡片展开 */
    val EaseOutSoft: Easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

    /** 更克制的 ease-out：页面切换 */
    val EaseOut: Easing = CubicBezierEasing(0.33f, 1f, 0.68f, 1f)

    /** 加速 ease-in：元素离场（起步慢、加速离开，避免"匀速滑出"的机械感） */
    val EaseIn: Easing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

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

    /** 离场动画：加速滑出，与 [enter] 的减速入场配对使用 */
    fun <T> exit(durationMillis: Int = DurationNormal): TweenSpec<T> =
        tween(duration(durationMillis), easing = EaseIn)

    /**
     * 弹性"浮出"入场：轻微过冲（overshoot）后回稳，
     * 用于 FAB、弹层等从屏幕边缘长出来的元素，避免纯 tween 的生硬感。
     * motionScale 为 0（系统"移除动画"）时降级为瞬时完成。
     */
    fun <T> springPop(
        dampingRatio: Float = 0.65f,
        stiffness: Float = Spring.StiffnessMediumLow,
    ): FiniteAnimationSpec<T> =
        if (motionScale == 0f) tween(0) else spring(dampingRatio = dampingRatio, stiffness = stiffness)

    /** 无弹跳弹簧：平滑趋近不回头，适合位移类入场（与 [springPop] 的缩放叠加） */
    fun <T> springSettle(
        stiffness: Float = Spring.StiffnessMediumLow,
    ): FiniteAnimationSpec<T> =
        if (motionScale == 0f) tween(0) else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = stiffness)
}
