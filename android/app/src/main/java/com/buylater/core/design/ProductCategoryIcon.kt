package com.buylater.core.design

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.painterResource
import com.buylater.core.theme.AppFgSecondary
import com.buylater.domain.model.ProductCategory
import com.buylater.R

@DrawableRes
internal fun ProductCategory.iconRes(): Int = when (this) {
    ProductCategory.GAME_CART -> R.drawable.ic_category_game_cart
    ProductCategory.DIGITAL_GAME -> R.drawable.ic_category_digital_game
    ProductCategory.DLC -> R.drawable.ic_category_dlc
    ProductCategory.GAME_CONSOLE -> R.drawable.ic_category_game_console
    ProductCategory.GAME_ACCESSORY -> R.drawable.ic_category_game_accessory
    ProductCategory.DIGITAL -> R.drawable.ic_category_digital_product
    ProductCategory.PERIPHERAL -> R.drawable.ic_category_peripheral
    ProductCategory.COLLECTIBLE -> R.drawable.ic_category_collectible
    ProductCategory.DAILY -> R.drawable.ic_category_daily
    ProductCategory.FOOD -> R.drawable.ic_category_food_drink
    ProductCategory.OTHER -> R.drawable.ic_category_other_items
}

@Composable
fun ProductCategoryIcon(
    categoryId: String,
    modifier: Modifier = Modifier.size(22.dp),
) {
    val category = ProductCategory.fromId(categoryId)
    Icon(
        painter = painterResource(category.iconRes()),
        contentDescription = null,
        tint = AppFgSecondary,
        modifier = modifier,
    )
}
