package com.buylater.ui.shared.navigation

sealed class Screen(val route: String) {
    object Lists : Screen("lists")
    object Products : Screen("products")
    object Search : Screen("search")
    object ProductDetail : Screen("detail/{productId}") {
        fun createRoute(productId: String) = "detail/$productId"
    }
    object ListDetail : Screen("listDetail/{listId}") {
        fun createRoute(listId: String) = "listDetail/$listId"
    }
    object Settings : Screen("settings")
    object About : Screen("about")
}
