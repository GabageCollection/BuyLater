package com.buylater.domain.model

/**
 * 详情页可用操作
 */
sealed class ProductAction(val label: String) {
    object MarkAsBought : ProductAction("标记已购买")
    object Abandon : ProductAction("放弃")
    object CoolAgain : ProductAction("再冷静 7 天")
    object WaitForPrice : ProductAction("等降价")
    object WaitForFestival : ProductAction("等购物节")
    object ContinueWaiting : ProductAction("继续等待")
    object SkipCooling : ProductAction("跳过冷静期")
    object EditConditions : ProductAction("编辑条件")
    object BuyEarly : ProductAction("提前购买")
    object ReCapture : ProductAction("重新想买")
    object DeleteProduct : ProductAction("删除商品")
}

/**
 * 包装后的操作项，包含是否为主按钮。
 */
data class ProductActionItem(
    val action: ProductAction,
    val isPrimary: Boolean = false
)

/**
 * 根据商品当前有效状态返回可用操作列表。
 *
 * 每个列表的第一个元素为主按钮（isPrimary=true），其余为次按钮。
 */
fun getAvailableActions(product: Product): List<ProductActionItem> {
    val effectiveStatus = getProductStatus(product)

    return when (effectiveStatus) {
        ProductStatus.CAPTURED -> listOf(
            ProductActionItem(ProductAction.ContinueWaiting, true),
            ProductActionItem(ProductAction.EditConditions)
        )

        ProductStatus.COOLING -> listOf(
            ProductActionItem(ProductAction.ContinueWaiting, true),
            ProductActionItem(ProductAction.SkipCooling),
            ProductActionItem(ProductAction.EditConditions)
        )

        ProductStatus.REVIEW_DUE -> listOf(
            ProductActionItem(ProductAction.MarkAsBought, true),
            ProductActionItem(ProductAction.Abandon),
            ProductActionItem(ProductAction.CoolAgain),
            ProductActionItem(ProductAction.WaitForPrice),
            ProductActionItem(ProductAction.WaitForFestival),
            ProductActionItem(ProductAction.ContinueWaiting)
        )

        ProductStatus.WAITING_PRICE -> listOf(
            ProductActionItem(ProductAction.ContinueWaiting, true),
            ProductActionItem(ProductAction.Abandon),
            ProductActionItem(ProductAction.WaitForFestival)
        )

        ProductStatus.WAITING_FESTIVAL -> listOf(
            ProductActionItem(ProductAction.ContinueWaiting, true),
            ProductActionItem(ProductAction.WaitForPrice),
            ProductActionItem(ProductAction.BuyEarly),
            ProductActionItem(ProductAction.Abandon)
        )

        ProductStatus.READY_TO_BUY -> listOf(
            ProductActionItem(ProductAction.MarkAsBought, true),
            ProductActionItem(ProductAction.ContinueWaiting),
            ProductActionItem(ProductAction.Abandon)
        )

        ProductStatus.BOUGHT,
        ProductStatus.ABANDONED -> listOf(
            ProductActionItem(ProductAction.ReCapture),
            ProductActionItem(ProductAction.DeleteProduct)
        )
    }
}
