package com.buylater.domain.usecase

import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductAction
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.PurchaseIntent
import java.time.Instant
import javax.inject.Inject

/**
 * 执行商品操作，返回更新后的商品（不持久化）。
 *
 * 将商品状态转换逻辑从 ViewModel 收敛到 Domain 层，便于测试和复用。
 */
class ExecuteProductActionUseCase @Inject constructor() {

    operator fun invoke(
        product: Product,
        action: ProductAction,
        now: Instant = Instant.now(),
        actualPrice: Double? = null,
        abandonReason: String? = null,
        coolingDays: Int = 7,
    ): Product = when (action) {
        ProductAction.MarkAsBought -> product.copy(
            status = ProductStatus.BOUGHT,
            purchasedPrice = actualPrice ?: product.currentPrice,
            purchasedAt = now,
            updatedAt = now,
        )

        ProductAction.Abandon -> product.copy(
            status = ProductStatus.ABANDONED,
            abandonedReason = abandonReason,
            updatedAt = now,
        )

        ProductAction.CoolAgain, ProductAction.SwitchToWant -> product.copy(
            intent = PurchaseIntent.WANT,
            status = ProductStatus.COOLING,
            coolingStartAt = now,
            coolingEndAt = now.plusSeconds(coolingDays * 24L * 60L * 60L),
            updatedAt = now,
        )

        ProductAction.SwitchToNeed -> product.copy(
            intent = PurchaseIntent.NEED,
            status = ProductStatus.CAPTURED,
            coolingStartAt = null,
            coolingEndAt = null,
            updatedAt = now,
        )

        ProductAction.SkipCooling -> product.copy(
            status = ProductStatus.REVIEW_DUE,
            coolingStartAt = null,
            coolingEndAt = null,
            updatedAt = now,
        )

        ProductAction.ReCapture -> product.copy(
            status = ProductStatus.CAPTURED,
            purchasedAt = null,
            purchasedPrice = null,
            abandonedReason = null,
            festivalId = null,
            festivalDate = null,
            targetPrice = null,
            reminderDate = null,
            coolingStartAt = null,
            coolingEndAt = null,
            updatedAt = now,
        )

        // 编辑条件 / 删除商品不改变状态
        ProductAction.EditConditions, ProductAction.DeleteProduct -> product
    }
}
