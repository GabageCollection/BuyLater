package com.buylater.core.design

import com.buylater.R
import com.buylater.domain.model.ProductCategory
import org.junit.Assert.assertEquals
import org.junit.Test

class ProductCategoryIconTest {
    @Test
    fun everyCategoryUsesItsDedicatedDrawable() {
        val expected = mapOf(
            ProductCategory.GAME_CART to R.drawable.ic_category_game_cart,
            ProductCategory.DIGITAL_GAME to R.drawable.ic_category_digital_game,
            ProductCategory.DLC to R.drawable.ic_category_dlc,
            ProductCategory.GAME_CONSOLE to R.drawable.ic_category_game_console,
            ProductCategory.GAME_ACCESSORY to R.drawable.ic_category_game_accessory,
            ProductCategory.DIGITAL to R.drawable.ic_category_digital_product,
            ProductCategory.PERIPHERAL to R.drawable.ic_category_peripheral,
            ProductCategory.COLLECTIBLE to R.drawable.ic_category_collectible,
            ProductCategory.DAILY to R.drawable.ic_category_daily,
            ProductCategory.FOOD to R.drawable.ic_category_food_drink,
            ProductCategory.OTHER to R.drawable.ic_category_other_items,
        )

        assertEquals(ProductCategory.entries.size, expected.size)
        assertEquals(expected.size, expected.values.toSet().size)
        expected.forEach { (category, drawable) ->
            assertEquals(drawable, category.iconRes())
        }
    }
}
