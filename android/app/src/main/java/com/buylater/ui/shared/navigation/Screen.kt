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

    companion object {
        val tabs: List<Screen> = listOf(Home, Wishlist, FestivalPlan)
    }
}
