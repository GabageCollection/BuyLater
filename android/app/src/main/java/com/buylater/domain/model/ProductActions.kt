package com.buylater.domain.model

import java.time.Instant

sealed class ProductAction(val label: String) {
    object MarkAsBought : ProductAction("标记已购买")
    object Abandon : ProductAction("放弃")
    object CoolAgain : ProductAction("再冷静 7 天")
    object SkipCooling : ProductAction("结束冷静，回顾一下")
    object EditConditions : ProductAction("调整计划")
    object SwitchToNeed : ProductAction("转入需要买")
    object SwitchToWant : ProductAction("转入再想想")
    object ReCapture : ProductAction("重新想买")
    object DeleteProduct : ProductAction("删除商品")
}

data class ProductActionItem(val action: ProductAction, val isPrimary: Boolean = false)

fun getAvailableActions(
    product: Product,
    now: Instant = Instant.now(),
    festivals: List<ShoppingFestival> = PRESET_FESTIVALS,
): List<ProductActionItem> {
    val status = getProductStatus(product, now, festivals)
    if (product.intent == PurchaseIntent.NEED && !product.isTerminal()) {
        return listOf(
            ProductActionItem(ProductAction.MarkAsBought, true),
            ProductActionItem(ProductAction.SwitchToWant),
            ProductActionItem(ProductAction.Abandon),
            ProductActionItem(ProductAction.DeleteProduct),
        )
    }
    val primary = when (status) {
        ProductStatus.CAPTURED -> ProductAction.CoolAgain
        ProductStatus.COOLING, ProductStatus.WAITING_PRICE,
        ProductStatus.WAITING_FESTIVAL, ProductStatus.WAITING_DATE -> ProductAction.EditConditions
        ProductStatus.REVIEW_DUE, ProductStatus.READY_TO_BUY -> ProductAction.MarkAsBought
        ProductStatus.BOUGHT, ProductStatus.ABANDONED -> ProductAction.ReCapture
    }
    val secondary = when (status) {
        ProductStatus.BOUGHT, ProductStatus.ABANDONED -> listOf(ProductAction.DeleteProduct)
        ProductStatus.COOLING -> listOf(
            ProductAction.SkipCooling,
            ProductAction.SwitchToNeed,
            ProductAction.MarkAsBought,
            ProductAction.Abandon,
            ProductAction.DeleteProduct,
        )
        else -> listOfNotNull(
            ProductAction.CoolAgain.takeUnless { primary == it },
            ProductAction.MarkAsBought.takeUnless { primary == it },
            ProductAction.SwitchToNeed,
            ProductAction.Abandon,
            ProductAction.DeleteProduct,
        )
    }
    return listOf(ProductActionItem(primary, true)) + secondary.map { ProductActionItem(it) }
}
