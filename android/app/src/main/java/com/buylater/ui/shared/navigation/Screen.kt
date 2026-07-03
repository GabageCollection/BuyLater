package com.buylater.ui.shared.navigation

import androidx.annotation.DrawableRes
import com.buylater.R

sealed class Screen(
    val route: String,
    val title: String,
    @DrawableRes val selectedIcon: Int,
    @DrawableRes val unselectedIcon: Int,
) {
    object Home : Screen("home", "首页", R.drawable.ic_home, R.drawable.ic_home)
    object Wishlist : Screen("wishlist", "想买清单", R.drawable.ic_wishlist, R.drawable.ic_wishlist)
    object FestivalPlan : Screen("festival", "信息汇总", R.drawable.ic_festival, R.drawable.ic_festival)
    object ProductDetail : Screen("detail/{productId}", "商品详情", R.drawable.ic_home, R.drawable.ic_home) {
        fun createRoute(productId: String) = "detail/$productId"
    }
    object ListDetail : Screen("listDetail/{listId}", "清单详情", R.drawable.ic_wishlist, R.drawable.ic_wishlist) {
        fun createRoute(listId: String) = "listDetail/$listId"
    }

    object Settings : Screen("settings", "设置", R.drawable.ic_home, R.drawable.ic_home) {
        fun createRoute() = "settings"
    }
    object About : Screen("about", "关于", R.drawable.ic_home, R.drawable.ic_home) {
        fun createRoute() = "about"
    }

    companion object {
        val tabs: List<Screen> = listOf(Home, Wishlist, FestivalPlan)
    }
}
