package com.buylater.ui.shared.navigation

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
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
import com.buylater.core.theme.*
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.buylater.ui.add.AddProductSheet
import com.buylater.ui.detail.ProductDetailScreen
import com.buylater.ui.festival.FestivalPlanScreen
import com.buylater.ui.home.HomeScreen
import com.buylater.ui.wishlist.WishlistScreen

@Composable
fun MainScaffold() {
    val navController = rememberNavController()
    var showAddSheet by rememberSaveable { mutableStateOf(false) }

    // 检测当前路由，详情页和信息汇总页隐藏 FAB
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showFab = currentRoute != Screen.FestivalPlan.route && currentRoute != Screen.ProductDetail.route

    Scaffold(
        bottomBar = { BuyLaterBottomBar(navController) },
        floatingActionButton = {
            AnimatedVisibility(visible = showFab) {
                FloatingActionButton(
                    onClick = { showAddSheet = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                ) {
                    Text("+", style = MaterialTheme.typography.headlineMedium)
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(
                Screen.Home.route,
                enterTransition = { fadeIn(tween(AnimationTokens.DurationNormal)) },
                exitTransition = { fadeOut(tween(AnimationTokens.DurationNormal)) },
                popEnterTransition = { fadeIn(tween(AnimationTokens.DurationNormal)) },
                popExitTransition = { fadeOut(tween(AnimationTokens.DurationNormal)) },
            ) {
                HomeScreen(
                    onProductClick = { id ->
                        navController.navigate(Screen.ProductDetail.createRoute(id))
                    },
                    onViewAllFestivals = {
                        navController.navigate(Screen.FestivalPlan.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onViewAllRecent = {
                        navController.navigate(Screen.Wishlist.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
            composable(
                Screen.Wishlist.route,
                enterTransition = { fadeIn(tween(AnimationTokens.DurationNormal)) },
                exitTransition = { fadeOut(tween(AnimationTokens.DurationNormal)) },
                popEnterTransition = { fadeIn(tween(AnimationTokens.DurationNormal)) },
                popExitTransition = { fadeOut(tween(AnimationTokens.DurationNormal)) },
            ) {
                WishlistScreen(onProductClick = { id ->
                    navController.navigate(Screen.ProductDetail.createRoute(id))
                })
            }
            composable(
                Screen.FestivalPlan.route,
                enterTransition = { fadeIn(tween(AnimationTokens.DurationNormal)) },
                exitTransition = { fadeOut(tween(AnimationTokens.DurationNormal)) },
                popEnterTransition = { fadeIn(tween(AnimationTokens.DurationNormal)) },
                popExitTransition = { fadeOut(tween(AnimationTokens.DurationNormal)) },
            ) { FestivalPlanScreen() }
            composable(
                route = Screen.ProductDetail.route,
                arguments = listOf(navArgument("productId") { type = NavType.StringType }),
                enterTransition = {
                    slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(AnimationTokens.DurationNormal))
                        .plus(fadeIn(tween(AnimationTokens.DurationNormal)))
                },
                exitTransition = {
                    slideOutHorizontally(targetOffsetX = { -it }, animationSpec = tween(AnimationTokens.DurationNormal))
                        .plus(fadeOut(tween(AnimationTokens.DurationNormal)))
                },
                popEnterTransition = {
                    slideInHorizontally(initialOffsetX = { -it }, animationSpec = tween(AnimationTokens.DurationNormal))
                        .plus(fadeIn(tween(AnimationTokens.DurationNormal)))
                },
                popExitTransition = {
                    slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(AnimationTokens.DurationNormal))
                        .plus(fadeOut(tween(AnimationTokens.DurationNormal)))
                },
            ) { backStackEntry ->
                val productId = backStackEntry.arguments?.getString("productId") ?: return@composable
                ProductDetailScreen(
                    productId = productId,
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }

    if (showAddSheet) {
        AddProductSheet(onDismiss = { showAddSheet = false })
    }
}

@Composable
private fun BuyLaterBottomBar(navController: NavHostController) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val haptic = LocalHapticFeedback.current

    // 硬编码底部导航项，避免 sealed class 初始化顺序问题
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

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .background(MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, tab ->
                val isSelected = index == selectedIndex

                val iconScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.15f else 1.0f,
                    animationSpec = animSpec,
                )
                val tint by animateColorAsState(
                    targetValue = if (isSelected) BuyLaterAccent else BuyLaterMuted,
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
                            .height(3.dp)
                            .width(indicatorWidth)
                            .clip(RoundedCornerShape(50))
                            .background(if (isSelected) BuyLaterAccent else Color.Transparent),
                    )
                }
            }
        }
    }
}
