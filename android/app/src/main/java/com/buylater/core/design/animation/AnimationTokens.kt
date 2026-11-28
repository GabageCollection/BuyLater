package com.buylater.core.design.animation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue

object AnimationTokens {
    /**
     * 全局动效缩放：1f 正常，0f 关闭。
     * 由 MainActivity 同步系统动画设置（animator/transition/window 三个 scale 取最小值）；
     * 为 0 时所有 tween 时长归零，动画瞬时完成。
     * 注意：无限循环动画（infiniteRepeatable）不会自动归零，需用 [isMotionEnabled] 显式降级。
     */
    var motionScale: Float by mutableFloatStateOf(1f)

    /** 系统"移除动画"（motionScale=0）时为 false；无限循环动画应据此降级为静态呈现 */
    val isMotionEnabled: Boolean get() = motionScale != 0f

    private fun duration(ms: Int): Int = (ms * motionScale).toInt()

    /** 微交互：按压反馈，单位：毫秒 */
    const val DurationFast = 150

    /** 标准元素淡入/切换，单位：毫秒 */
    const val DurationNormal = 200

    /** 页面/卡片展开等稍慢的过渡，单位：毫秒 */
    const val DurationSlow = 220

    /** 页面级导航过渡，单位：毫秒（整屏位移需要比元素淡入更从容） */
    const val DurationScreen = 300

    /** 柔和 ease-out：元素淡入、卡片展开 */
    val EaseOutSoft: Easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

    /** 更克制的 ease-out：页面切换 */
    val EaseOut: Easing = CubicBezierEasing(0.33f, 1f, 0.68f, 1f)

    /** Material 标准 easing */
    val EasingStandard: Easing = FastOutSlowInEasing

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

    /**
     * 离场动画：加速滑出（起步慢、加速离开，避免"匀速滑出"的机械感），
     * 与 [enter] 的减速入场配对使用
     */
    fun <T> exit(durationMillis: Int = DurationNormal): TweenSpec<T> =
        tween(duration(durationMillis), easing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f))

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

    /**
     * 数值变化时的滚动切换：新值向上滑入 + 淡入，旧值向上滑出 + 淡出。
     * 供 SectionCard 等数值展示组件共用，避免各处 transitionSpec 各写一份而随时间漂移。
     */
    fun statValueTransition(): ContentTransform =
        (slideInVertically(animationSpec = enter()) { it / 2 } + fadeIn(fadeIn())).togetherWith(
            slideOutVertically(animationSpec = exit()) { -it / 2 } + fadeOut(tweenStandard()),
        )
}
