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
import androidx.compose.ui.draw.scale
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
import com.buylater.core.design.Dimens
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.design.animation.fabEnter
import com.buylater.core.design.animation.fabExit
import com.buylater.core.theme.*
import com.buylater.ui.about.AboutScreen
import com.buylater.ui.add.AddProductSheet
import com.buylater.ui.detail.ProductDetailScreen
import com.buylater.ui.lists.ListDetailScreen
import com.buylater.ui.lists.ListsScreen
import com.buylater.ui.products.ProductsScreen
import com.buylater.ui.search.SearchScreen
import com.buylater.ui.settings.SettingsScreen

/** 底部导航的三个 Tab；文件级常量避免每次重组重建列表 */
private data class BottomTab(val route: String, val title: String, @DrawableRes val icon: Int)

private val BottomTabs = listOf(
    BottomTab("lists", "清单", R.drawable.ic_lists),
    BottomTab("products", "商品", R.drawable.ic_products),
    BottomTab("search", "搜索", R.drawable.ic_search),
)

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
        Screen.Lists.route,
        Screen.Products.route,
        Screen.Search.route,
    )
    // 全局 + FAB 只在三个顶层 Tab 显示，避免与清单详情页等页面的自带 FAB 重叠
    val showFab = isTopLevelRoute

    Scaffold(
        containerColor = AppWarmBg,
        // 底栏随顶层 Tab 出现/隐藏：与 FAB 的浮出节奏一致，避免瞬时插拔
        bottomBar = {
            AnimatedVisibility(
                visible = isTopLevelRoute,
                enter = slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = AnimationTokens.springSettle(),
                ) + fadeIn(AnimationTokens.fadeIn()),
                exit = slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = AnimationTokens.exit(),
                ) + fadeOut(AnimationTokens.tweenStandard()),
            ) {
                AppBottomBar(navController)
            }
        },
        floatingActionButton = {
            // 从底部"弹出来"的入场：缩放带回弹过冲 + 无弹跳位移，物理感替代生硬的线性缓动；
            // 出场反向收回，快速但不突兀。底部锚点缩放避免裁切文字。
            AnimatedVisibility(
                visible = showFab,
                enter = fabEnter(),
                exit = fabExit(),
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
                    // 纯圆形加号按钮，默认浮于 dock 栏上方不重叠
                    modifier = Modifier.size(44.dp),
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
            startDestination = Screen.Lists.route,
            // 顶层 Tab 与默认场景统一走淡入淡出；二级页面在各自 composable 里覆盖为横向滑动
            enterTransition = { fadeInTransition() },
            exitTransition = { fadeOutTransition() },
            popEnterTransition = { fadeInTransition() },
            popExitTransition = { fadeOutTransition() },
            modifier = Modifier
                .padding(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    top = innerPadding.calculateTopPadding(),
                    end = innerPadding.calculateEndPadding(layoutDirection),
                ),
        ) {
            composable(Screen.Lists.route) {
                WithNavScope {
                    ListsScreen(
                        onListClick = { id ->
                            navController.navigate(Screen.ListDetail.createRoute(id))
                        },
                        onSettingsClick = { navController.navigate(Screen.Settings.route) },
                    )
                }
            }
            composable(Screen.Products.route) {
                WithNavScope {
                    ProductsScreen(
                        onProductClick = { id ->
                            navController.navigate(Screen.ProductDetail.createRoute(id))
                        },
                    )
                }
            }
            composable(Screen.Search.route) {
                WithNavScope {
                    SearchScreen(
                        onProductClick = { id ->
                            navController.navigate(Screen.ProductDetail.createRoute(id))
                        },
                        onListClick = { id ->
                            navController.navigate(Screen.ListDetail.createRoute(id))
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
private fun AppBottomBar(navController: NavHostController) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val haptic = LocalHapticFeedback.current

    val selectedIndex = BottomTabs.indexOfFirst { tab ->
        currentDestination?.hierarchy?.any { it.route == tab.route } == true
    }.coerceAtLeast(0)

    // 选中图标带回弹缩放
    val iconScaleSpec = AnimationTokens.springPop<Float>()

    // 悬浮胶囊导航栏：左右留白 + 底部浮起，直接浮在页面内容之上，无背板
    Box(
        modifier = Modifier
            .fillMaxWidth()
            // 消费系统导航栏 insets，避免三键导航下 Tab 被遮挡
            .navigationBarsPadding(),
        contentAlignment = Alignment.BottomCenter,
    ) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = Dimens.DockBottomOffset),
        contentAlignment = Alignment.Center,
    ) {
    Surface(
        shape = RoundedCornerShape(DockCorner),
        color = AppCardBg,
        border = BorderStroke(1.dp, AppBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(Dimens.DockHeight),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BottomTabs.forEachIndexed { index, tab ->
                val isSelected = index == selectedIndex

                val iconScale by animateFloatAsState(
                    targetValue = if (isSelected) AnimationTokens.NavIconScale else 1.0f,
                    animationSpec = iconScaleSpec,
                    label = "navIconScale",
                )
                val tint by animateColorAsState(
                    targetValue = if (isSelected) AppFg else AppFgMuted,
                    animationSpec = AnimationTokens.tweenStandard(),
                    label = "navTint",
                )

                val interactionSource = remember { MutableInteractionSource() }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .semantics { selected = isSelected }
                        // 有意例外：Tab 自带图标缩放动画，用裸 clickable 以免叠加 pressableClickable 的按压反馈
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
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