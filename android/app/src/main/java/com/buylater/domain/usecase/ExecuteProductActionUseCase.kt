package com.buylater.domain.usecase

import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductAction
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.PurchaseStrategy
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
        ProductAction.MarkAsBought, ProductAction.BuyEarly -> product.copy(
            status = ProductStatus.BOUGHT,
            purchasedPrice = actualPrice ?: product.currentPrice,
            purchasedAt = now,
            updatedAt = now,
            lastActionAt = now,
        )

        ProductAction.Abandon -> product.copy(
            status = ProductStatus.ABANDONED,
            abandonedReason = abandonReason,
            updatedAt = now,
            lastActionAt = now,
        )

        ProductAction.CoolAgain -> product.copy(
            status = ProductStatus.COOLING,
            coolingStartAt = now,
            coolingEndAt = now.plusSeconds(coolingDays * 24L * 60L * 60L),
            updatedAt = now,
            lastActionAt = now,
        )

        ProductAction.WaitForPrice -> product.copy(
            status = ProductStatus.WAITING_PRICE,
            updatedAt = now,
            lastActionAt = now,
        )

        ProductAction.WaitForFestival -> product.copy(
            status = ProductStatus.WAITING_FESTIVAL,
            updatedAt = now,
            lastActionAt = now,
        )

        ProductAction.ContinueWaiting -> product.copy(
            status = ProductStatus.CAPTURED,
            coolingStartAt = null,
            coolingEndAt = null,
            festivalId = null,
            targetPrice = null,
            reminderDate = null,
            updatedAt = now,
            lastActionAt = now,
        )

        ProductAction.SkipCooling -> product.copy(
            status = ProductStatus.REVIEW_DUE,
            coolingStartAt = null,
            coolingEndAt = null,
            updatedAt = now,
            lastActionAt = now,
        )

        ProductAction.ReCapture -> product.copy(
            status = ProductStatus.CAPTURED,
            purchasedAt = null,
            purchasedPrice = null,
            abandonedReason = null,
            festivalId = null,
            targetPrice = null,
            reminderDate = null,
            coolingStartAt = null,
            coolingEndAt = null,
            updatedAt = now,
            lastActionAt = now,
        )

        // 编辑条件 / 删除商品不改变状态
        ProductAction.EditConditions, ProductAction.DeleteProduct -> product
    }
}
