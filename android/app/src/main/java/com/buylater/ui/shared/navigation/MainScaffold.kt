package com.buylater.ui.shared.navigation

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.runtime.CompositionLocalProvider
import com.buylater.core.design.LocalNavAnimatedVisibilityScope
import com.buylater.core.design.LocalSharedTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.buylater.R
import com.buylater.core.design.animation.AnimationTokens
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild
import com.buylater.core.theme.*
import com.buylater.ui.about.AboutScreen
import com.buylater.ui.add.AddProductSheet
import com.buylater.ui.detail.ProductDetailScreen
import com.buylater.ui.festival.FestivalPlanScreen
import com.buylater.ui.home.HomeScreen
import com.buylater.ui.settings.SettingsScreen
import com.buylater.ui.wishlist.ListDetailScreen
import com.buylater.ui.wishlist.WishlistScreen

/** FAB 从屏幕底部浮出/收回时的缩放锚点（底部中心） */
private val FabTransformOrigin = TransformOrigin(0.5f, 1f)

private fun fadeInTransition() = fadeIn(AnimationTokens.fadeIn())
private fun fadeOutTransition() = fadeOut(AnimationTokens.tweenStandard())

// 页面级滑动：入场减速（EaseOut, 300ms）+ 快速淡入；出场加速（EaseIn, 220ms），
// 位移与淡入淡出节奏错开，整屏过渡才显得"落地"而不是"撞上来"
private fun AnimatedContentTransitionScope<*>.slideInFromRight(): EnterTransition =
    slideInHorizontally(initialOffsetX = { it }, animationSpec = AnimationTokens.enter(AnimationTokens.DurationScreen))
        .plus(fadeIn(AnimationTokens.fadeIn()))

private fun AnimatedContentTransitionScope<*>.slideOutToLeft(): ExitTransition =
    slideOutHorizontally(targetOffsetX = { -it }, animationSpec = AnimationTokens.exit(AnimationTokens.DurationSlow))
        .plus(fadeOut(AnimationTokens.tweenStandard()))

private fun AnimatedContentTransitionScope<*>.slideInFromLeft(): EnterTransition =
    slideInHorizontally(initialOffsetX = { -it }, animationSpec = AnimationTokens.enter(AnimationTokens.DurationScreen))
        .plus(fadeIn(AnimationTokens.fadeIn()))

private fun AnimatedContentTransitionScope<*>.slideOutToRight(): ExitTransition =
    slideOutHorizontally(targetOffsetX = { it }, animationSpec = AnimationTokens.exit(AnimationTokens.DurationSlow))
        .plus(fadeOut(AnimationTokens.tweenStandard()))

@Composable
@OptIn(ExperimentalSharedTransitionApi::class)
fun MainScaffold(notificationProductId: String? = null) {
    val navController = rememberNavController()
    var showAddSheet by rememberSaveable { mutableStateOf(false) }
    // dock 毛玻璃的内容源：页面滚动内容经 haze 记录，dock 的 hazeChild 实时模糊它
    val hazeState = remember { HazeState() }

    LaunchedEffect(notificationProductId) {
        notificationProductId?.let { productId ->
            navController.navigate(Screen.ProductDetail.createRoute(productId)) {
                launchSingleTop = true
            }
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val isTopLevelRoute = currentRoute in listOf(
        Screen.Home.route,
        Screen.Wishlist.route,
        Screen.FestivalPlan.route,
    )
    // 全局 + FAB 只在三个顶层 Tab 显示，避免与清单详情页等页面的自带 FAB 重叠
    val showFab = isTopLevelRoute

    Scaffold(
        containerColor = AppWarmBg,
        bottomBar = { if (isTopLevelRoute) ClaudeBottomBar(navController, hazeState) },
        floatingActionButton = {
            // 从底部"弹出来"的入场：缩放带回弹过冲 + 无弹跳位移，物理感替代生硬的线性缓动；
            // 出场反向收回，快速但不突兀。底部锚点缩放避免裁切文字。
            AnimatedVisibility(
                visible = showFab,
                enter = fadeIn(AnimationTokens.fadeIn()) +
                    scaleIn(
                        initialScale = 0.6f,
                        animationSpec = AnimationTokens.springPop(),
                        transformOrigin = FabTransformOrigin,
                    ) +
                    slideInVertically(
                        initialOffsetY = { it / 2 },
                        animationSpec = AnimationTokens.springSettle(),
                    ),
                exit = fadeOut(AnimationTokens.tweenStandard()) +
                    scaleOut(
                        targetScale = 0.7f,
                        animationSpec = AnimationTokens.tweenStandard(),
                        transformOrigin = FabTransformOrigin,
                    ) +
                    slideOutVertically(
                        targetOffsetY = { it / 2 },
                        animationSpec = AnimationTokens.tweenStandard(),
                    ),
            ) {
                FloatingActionButton(
                    onClick = { showAddSheet = true },
                    shape = CircleShape,
                    containerColor = AppFg,
                    contentColor = AppCardBg,
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = 0.dp,
                        pressedElevation = 0.dp,
                    ),
                    // 下移贴近 dock 栏，纯圆形加号按钮
                    modifier = Modifier
                        .offset(y = 12.dp)
                        .size(44.dp),
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "记下一个想法",
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        },
    ) { innerPadding ->
        // dock 完全悬浮：不消费 bottom padding，内容延伸到导航栏后面滚动；
        // 各顶层页面用 Dimens.BottomDockClearance 自行预留底部留白
        val layoutDirection = LocalLayoutDirection.current
        SharedTransitionLayout {
        CompositionLocalProvider(LocalSharedTransitionScope provides this) {
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier
                .haze(state = hazeState)
                .padding(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    top = innerPadding.calculateTopPadding(),
                    end = innerPadding.calculateEndPadding(layoutDirection),
                ),
        ) {
            composable(
                Screen.Home.route,
                enterTransition = { fadeInTransition() },
                exitTransition = { fadeOutTransition() },
                popEnterTransition = { fadeInTransition() },
                popExitTransition = { fadeOutTransition() },
            ) {
                WithNavScope {
                    HomeScreen(
                        onProductClick = { id ->
                            navController.navigate(Screen.ProductDetail.createRoute(id))
                        },
                        onViewAllRecent = {
                            navController.navigate(Screen.Wishlist.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onSettingsClick = { navController.navigate(Screen.Settings.route) },
                    )
                }
            }
            composable(
                Screen.Wishlist.route,
                enterTransition = { fadeInTransition() },
                exitTransition = { fadeOutTransition() },
                popEnterTransition = { fadeInTransition() },
                popExitTransition = { fadeOutTransition() },
            ) {
                WithNavScope {
                    WishlistScreen(
                        onListClick = { id ->
                            navController.navigate(Screen.ListDetail.createRoute(id))
                        },
                        onProductClick = { id ->
                            navController.navigate(Screen.ProductDetail.createRoute(id))
                        },
                    )
                }
            }
            composable(
                route = Screen.ListDetail.route,
                arguments = listOf(navArgument("listId") { type = NavType.StringType }),
                enterTransition = { slideInFromRight() },
                exitTransition = { slideOutToLeft() },
                popEnterTransition = { slideInFromLeft() },
                popExitTransition = { slideOutToRight() },
            ) {
                WithNavScope {
                    ListDetailScreen(
                        onBack = { navController.popBackStack() },
                        onProductClick = { id ->
                            navController.navigate(Screen.ProductDetail.createRoute(id))
                        },
                    )
                }
            }
            composable(
                Screen.FestivalPlan.route,
                enterTransition = { fadeInTransition() },
                exitTransition = { fadeOutTransition() },
                popEnterTransition = { fadeInTransition() },
                popExitTransition = { fadeOutTransition() },
            ) { WithNavScope { FestivalPlanScreen() } }
            composable(
                route = Screen.ProductDetail.route,
                arguments = listOf(navArgument("productId") { type = NavType.StringType }),
                enterTransition = { slideInFromRight() },
                exitTransition = { slideOutToLeft() },
                popEnterTransition = { slideInFromLeft() },
                popExitTransition = { slideOutToRight() },
            ) { backStackEntry ->
                val productId = backStackEntry.arguments?.getString("productId") ?: return@composable
                WithNavScope {
                    ProductDetailScreen(
                        productId = productId,
                        onBack = { navController.popBackStack() },
                    )
                }
            }
            composable(
                Screen.Settings.route,
                enterTransition = { slideInFromRight() },
                exitTransition = { slideOutToLeft() },
                popEnterTransition = { slideInFromLeft() },
                popExitTransition = { slideOutToRight() },
            ) {
                WithNavScope {
                    SettingsScreen(
                        onBack = { navController.popBackStack() },
                        onAboutClick = { navController.navigate(Screen.About.route) },
                    )
                }
            }
            composable(
                Screen.About.route,
                enterTransition = { slideInFromRight() },
                exitTransition = { slideOutToLeft() },
                popEnterTransition = { slideInFromLeft() },
                popExitTransition = { slideOutToRight() },
            ) {
                WithNavScope {
                    AboutScreen(onBack = { navController.popBackStack() })
                }
            }
        }
        }
        }
    }

    if (showAddSheet) {
        AddProductSheet(onDismiss = { showAddSheet = false })
    }
}

@Composable
private fun ClaudeBottomBar(navController: NavHostController, hazeState: HazeState) {
    val dockBackdropColor = AppWarmBg
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val haptic = LocalHapticFeedback.current

    data class BottomTab(val route: String, val title: String, @DrawableRes val icon: Int)
    val tabs = listOf(
        BottomTab("home", "首页", R.drawable.ic_home),
        BottomTab("wishlist", "想买清单", R.drawable.ic_wishlist),
        BottomTab("festival", "信息汇总", R.drawable.ic_festival),
    )
    val selectedIndex = tabs.indexOfFirst { tab ->
        currentDestination?.hierarchy?.any { it.route == tab.route } == true
    }.coerceAtLeast(0)

    // 选中图标带回弹缩放，指示条用无弹跳弹簧平滑伸展
    val iconScaleSpec = AnimationTokens.springPop<Float>()
    val indicatorSpec = AnimationTokens.springSettle<androidx.compose.ui.unit.Dp>()

    // 悬浮胶囊导航栏：左右留白 + 底部浮起，卡片底 + 淡边框（无投影）
    Box(
        modifier = Modifier
            .fillMaxWidth()
            // 消费系统导航栏 insets，避免三键导航下 Tab 被遮挡
            .navigationBarsPadding(),
        contentAlignment = Alignment.BottomCenter,
    ) {
    // 毛玻璃层：内容滚到 dock 下方时被实时模糊 + 渐隐。
    // haze 渐进式模糊（顶部不糊 → 底部全糊），上面再叠一层背景色渐变保证文字可读；
    // 两层都跟随主题，深色模式自动适配。API < 31 时 haze 自动退化为半透明蒙层。
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(118.dp) // 栏高 64 + 浮起 14 + 向上渐隐延伸 40
            .hazeChild(state = hazeState) {
                // haze 1.0 的 progressive 模式必须指定 backgroundColor，否则抛
                // IllegalArgumentException("backgroundColor not specified")
                backgroundColor = dockBackdropColor
                progressive = HazeProgressive.verticalGradient(
                    startIntensity = 0f,
                    endIntensity = 1f,
                )
            }
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to AppWarmBg.copy(alpha = 0f),
                        0.55f to AppWarmBg.copy(alpha = 0.55f),
                        1.0f to AppWarmBg.copy(alpha = 0.85f),
                    ),
                ),
            ),
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = AppCardBg,
        border = BorderStroke(1.dp, AppBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, tab ->
                val isSelected = index == selectedIndex

                val iconScale by animateFloatAsState(
                    targetValue = if (isSelected) AnimationTokens.NavIconScale else 1.0f,
                    animationSpec = iconScaleSpec,
                )
                val tint by animateColorAsState(
                    targetValue = if (isSelected) AppFg else AppFgMuted,
                    animationSpec = AnimationTokens.tweenStandard(),
                    label = "navTint",
                )

                val interactionSource = remember { MutableInteractionSource() }
                val indicatorWidth by animateDpAsState(
                    targetValue = if (isSelected) 18.dp else 0.dp,
                    animationSpec = indicatorSpec,
                    label = "navIndicator",
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .semantics { selected = isSelected }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = LocalIndication.current,
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Image(
                        painter = painterResource(id = tab.icon),
                        contentDescription = "${tab.title}${if (isSelected) "，已选中" else ""}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(24.dp)
                            .scale(iconScale),
                        colorFilter = ColorFilter.tint(tint),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        tab.title,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = tint,
                    )
                    Box(
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .height(2.dp)
                            .width(indicatorWidth)
                            .clip(RoundedCornerShape(50))
                            .background(if (isSelected) AppFg else Color.Transparent),
                    )
                }
            }
        }
    }
    }
    }
}
/**
 * 把导航目的地的 AnimatedVisibilityScope 提供给子树，
 * 供共享元素过渡（列表 → 详情）使用；非导航场景（预览/测试）自动无动画。
 */
@Composable
private fun AnimatedVisibilityScope.WithNavScope(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
        content()
    }
}