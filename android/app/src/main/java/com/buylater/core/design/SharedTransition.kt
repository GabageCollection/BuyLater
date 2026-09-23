package com.buylater.core.design

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import com.buylater.core.design.animation.AnimationTokens

/**
 * 共享元素过渡的基础设施（列表 → 详情）。
 *
 * MainScaffold 用 SharedTransitionLayout 包裹 NavHost 并提供这两个 CompositionLocal；
 * 组件在 scope 缺失（预览/测试）时自动退化为无动画。
 */
@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }

val LocalNavAnimatedVisibilityScope = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }

/** 商品分类图标：列表卡片与详情页头部之间的共享元素 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedProductIcon(productId: String): Modifier {
    val sharedScope = LocalSharedTransitionScope.current
    val animScope = LocalNavAnimatedVisibilityScope.current
    return if (sharedScope != null && animScope != null) {
        with(sharedScope) {
            this@sharedProductIcon.sharedElement(
                sharedContentState = rememberSharedContentState(key = "product-icon-$productId"),
                animatedVisibilityScope = animScope,
                // 默认 bounds spring 不经过 AnimationTokens，系统"移除动画"时仍会弹动；
                // 换用令牌弹簧，motionScale=0 时降级为瞬时完成
                boundsTransform = { _, _ -> AnimationTokens.springSettle() },
            )
        }
    } else {
        this
    }
}
