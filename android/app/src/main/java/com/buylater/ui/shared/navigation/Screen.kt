package com.buylater.ui.shared.navigation

import java.net.URLEncoder

private fun encodeRouteSegment(value: String): String =
    URLEncoder.encode(value, Charsets.UTF_8.name()).replace("+", "%20")

sealed class Screen(val route: String) {
    object Lists : Screen("lists")
    object Products : Screen("products")
    object Search : Screen("search")
    object ProductDetail : Screen("detail/{productId}") {
        fun createRoute(productId: String) = "detail/${encodeRouteSegment(productId)}"
    }
    object ListDetail : Screen("listDetail/{listId}") {
        fun createRoute(listId: String) = "listDetail/${encodeRouteSegment(listId)}"
    }
    object Settings : Screen("settings")
}
