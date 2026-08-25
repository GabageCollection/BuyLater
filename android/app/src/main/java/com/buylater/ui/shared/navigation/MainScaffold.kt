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
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.buylater.core.theme.*
import com.buylater.ui.about.AboutScreen
import com.buylater.ui.add.AddProductSheet
import com.buylater.ui.detail.ProductDetailScreen
import com.buylater.ui.festival.FestivalPlanScreen
import com.buylater.ui.home.HomeScreen
import com.buylater.ui.settings.SettingsScreen
import com.buylater.ui.wishlist.ListDetailScreen
import com.buylater.ui.wishlist.WishlistScreen

private fun fadeInTransition() = fadeIn(tween(AnimationTokens.DurationNormal))
private fun fadeOutTransition() = fadeOut(tween(AnimationTokens.DurationNormal))

private fun AnimatedContentTransitionScope<*>.slideInFromRight(): EnterTransition =
    slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(AnimationTokens.DurationNormal))
        .plus(fadeIn(tween(AnimationTokens.DurationNormal)))

private fun AnimatedContentTransitionScope<*>.slideOutToLeft(): ExitTransition =
    slideOutHorizontally(targetOffsetX = { -it }, animationSpec = tween(AnimationTokens.DurationNormal))
        .plus(fadeOut(tween(AnimationTokens.DurationNormal)))

private fun AnimatedContentTransitionScope<*>.slideInFromLeft(): EnterTransition =
    slideInHorizontally(initialOffsetX = { -it }, animationSpec = tween(AnimationTokens.DurationNormal))
        .plus(fadeIn(tween(AnimationTokens.DurationNormal)))

private fun AnimatedContentTransitionScope<*>.slideOutToRight(): ExitTransition =
    slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(AnimationTokens.DurationNormal))
        .plus(fadeOut(tween(AnimationTokens.DurationNormal)))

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
        Screen.Home.route,
        Screen.Wishlist.route,
        Screen.FestivalPlan.route,
    )
    // 全局 + FAB 只在三个顶层 Tab 显示，避免与清单详情页等页面的自带 FAB 重叠
    val showFab = isTopLevelRoute

    Scaffold(
        bottomBar = { if (isTopLevelRoute) ClaudeBottomBar(navController) },
        floatingActionButton = {
            AnimatedVisibility(visible = showFab) {
                FloatingActionButton(
                    onClick = { showAddSheet = true },
                    shape = RoundedCornerShape(20.dp),
                    containerColor = AppFg,
                    contentColor = AppCardBg,
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = 0.dp,
                        pressedElevation = 0.dp,
                    ),
                    modifier = Modifier.height(48.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "+ 记下一个想法",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        SharedTransitionLayout {
        CompositionLocalProvider(LocalSharedTransitionScope provides this) {
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding),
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
private fun ClaudeBottomBar(navController: NavHostController) {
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

    val animSpec = tween<Float>(AnimationTokens.DurationNormal)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            // 消费系统导航栏 insets，避免三键导航下 Tab 被遮挡（总高 = 64dp + 导航栏高度）
            .navigationBarsPadding()
            .background(AppWarmBg),
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, tab ->
                val isSelected = index == selectedIndex

                val iconScale by animateFloatAsState(
                    targetValue = if (isSelected) AnimationTokens.NavIconScale else 1.0f,
                    animationSpec = animSpec,
                )
                val tint by animateColorAsState(
                    targetValue = if (isSelected) AppFg else AppFgMuted,
                    animationSpec = tween(AnimationTokens.DurationNormal),
                    label = "navTint",
                )

                val interactionSource = remember { MutableInteractionSource() }
                val indicatorWidth by animateDpAsState(
                    targetValue = if (isSelected) 18.dp else 0.dp,
                    animationSpec = tween(AnimationTokens.DurationFast),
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