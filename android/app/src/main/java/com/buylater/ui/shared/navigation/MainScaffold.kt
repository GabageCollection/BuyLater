package com.buylater.ui.shared.navigation

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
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
import com.buylater.ui.add.AddProductSheet
import com.buylater.ui.detail.ProductDetailScreen
import com.buylater.ui.festival.FestivalPlanScreen
import com.buylater.ui.home.HomeScreen
import com.buylater.ui.wishlist.WishlistScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScaffold() {
    val navController = rememberNavController()
    var showAddSheet by remember { mutableStateOf(false) }

    Scaffold(
        bottomBar = { BuyLaterBottomBar(navController) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddSheet = true },
                containerColor = MaterialTheme.colorScheme.primary,
            ) {
                Text("+", style = MaterialTheme.typography.headlineMedium)
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Screen.Home.route) {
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
            composable(Screen.Wishlist.route) {
                WishlistScreen(onProductClick = { id ->
                    navController.navigate(Screen.ProductDetail.createRoute(id))
                })
            }
            composable(Screen.FestivalPlan.route) { FestivalPlanScreen() }
            composable(
                route = Screen.ProductDetail.route,
                arguments = listOf(navArgument("productId") { type = NavType.StringType }),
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

    NavigationBar {
        Screen.tabs.forEach { screen ->
            val selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true
            NavigationBarItem(
                selected = selected,
                onClick = {
                    navController.navigate(screen.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = {
                    Image(
                        painter = painterResource(id = screen.selectedIcon),
                        contentDescription = screen.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(24.dp),
                        colorFilter = if (selected) {
                            ColorFilter.tint(Color(0xFF0071E3))
                        } else {
                            ColorFilter.tint(Color(0xFF6E6E73))
                        }
                    )
                },
                label = {
                    Text(
                        screen.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) Color(0xFF0071E3) else Color(0xFF6E6E73),
                    )
                },
            )
        }
    }
}
