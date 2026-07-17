package com.buylater.domain.usecase

import com.buylater.domain.repository.ProductRepository
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.ShoppingFestival
import com.buylater.domain.model.computePersistentStatus
import kotlinx.coroutines.flow.first
import java.time.Instant
import javax.inject.Inject

/**
 * 刷新所有商品的数据库状态。
 *
 * 每日运行，将已满足购买条件的商品（如冷静期到期、目标价达成、购物节到达）
 * 从 CAPTURED / COOLING / WAITING_PRICE / WAITING_FESTIVAL 更新为 READY_TO_BUY，
 * 或从 COOLING 更新为 REVIEW_DUE。
 */
class UpdateProductStatusUseCase @Inject constructor(
    private val productRepository: ProductRepository,
) {

    suspend operator fun invoke(
        now: Instant = Instant.now(),
        festivals: List<ShoppingFestival> = com.buylater.domain.model.PRESET_FESTIVALS,
    ) {
        val products = productRepository.getAllProducts().first()
        products.forEach { product ->
            val newStatus = computePersistentStatus(product, now, festivals)
            if (newStatus != product.status) {
                // 后台刷新只改状态，不更新 updatedAt，避免把用户没碰过的商品顶进"最近编辑"
                productRepository.updateProductStatus(product.id, newStatus, lastActionAt = now)
            }
        }
    }
}
