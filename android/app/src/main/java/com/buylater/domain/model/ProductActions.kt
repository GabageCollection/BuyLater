package com.buylater.domain.model

import java.time.Instant

/**
 * 详情页可用操作
 */
sealed class ProductAction(val label: String) {
    object MarkAsBought : ProductAction("标记已购买")
    object Abandon : ProductAction("放弃")
    object CoolAgain : ProductAction("再冷静 7 天")
    object WaitForPrice : ProductAction("等降价")
    object WaitForFestival : ProductAction("等购物节")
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
 * @param now 当前时间；测试时应显式传入，避免日界/时区导致的偶发失败
 * @param festivals 合并后的购物节列表（含自定义节与改过日期的内置节）
 *
 * 列表中 isPrimary=true 的项为主按钮（最多一个），其余为次操作；
 * 编辑条件入口在详情页 TopBar，不在操作列表中。
 * DeleteProduct 在所有状态都可用。
 */
fun getAvailableActions(
    product: Product,
    now: Instant = Instant.now(),
    festivals: List<ShoppingFestival> = PRESET_FESTIVALS,
): List<ProductActionItem> {
    val effectiveStatus = getProductStatus(product, now, festivals)

    return when (effectiveStatus) {
        // 刚记录的商品没有底部栏下一步动作（设置条件走 TopBar 编辑入口），无主按钮
        ProductStatus.CAPTURED -> listOf(
            ProductActionItem(ProductAction.Abandon),
            ProductActionItem(ProductAction.DeleteProduct)
        )

        ProductStatus.COOLING -> listOf(
            ProductActionItem(ProductAction.SkipCooling, true),
            ProductActionItem(ProductAction.Abandon),
            ProductActionItem(ProductAction.DeleteProduct)
        )

        ProductStatus.REVIEW_DUE -> listOf(
            ProductActionItem(ProductAction.MarkAsBought, true),
            ProductActionItem(ProductAction.CoolAgain),
            ProductActionItem(ProductAction.Abandon),
            ProductActionItem(ProductAction.DeleteProduct)
        )

        ProductStatus.WAITING_PRICE -> listOf(
            ProductActionItem(ProductAction.BuyEarly, true),
            ProductActionItem(ProductAction.WaitForFestival),
            ProductActionItem(ProductAction.Abandon),
            ProductActionItem(ProductAction.DeleteProduct)
        )

        ProductStatus.WAITING_FESTIVAL -> listOf(
            ProductActionItem(ProductAction.BuyEarly, true),
            ProductActionItem(ProductAction.WaitForPrice),
            ProductActionItem(ProductAction.Abandon),
            ProductActionItem(ProductAction.DeleteProduct)
        )

        ProductStatus.READY_TO_BUY -> listOf(
            ProductActionItem(ProductAction.MarkAsBought, true),
            ProductActionItem(ProductAction.CoolAgain),
            ProductActionItem(ProductAction.Abandon),
            ProductActionItem(ProductAction.DeleteProduct)
        )

        ProductStatus.BOUGHT,
        ProductStatus.ABANDONED -> listOf(
            ProductActionItem(ProductAction.ReCapture, true),
            ProductActionItem(ProductAction.DeleteProduct)
        )
    }
}
