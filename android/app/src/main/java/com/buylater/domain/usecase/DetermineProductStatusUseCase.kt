package com.buylater.domain.usecase

import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.ShoppingFestival
import com.buylater.domain.model.computePersistentStatus
import java.time.Instant
import javax.inject.Inject

/**
 * 确定商品应持久化到数据库的状态。
 *
 * 用于：
 * 1. 新增商品时根据购买条件计算初始状态
 * 2. 编辑商品时重新计算状态
 * 3. 后台任务刷新所有商品状态
 */
class DetermineProductStatusUseCase @Inject constructor() {

    operator fun invoke(
        product: Product,
        now: Instant = Instant.now(),
        festivals: List<ShoppingFestival> = com.buylater.domain.model.PRESET_FESTIVALS,
    ): ProductStatus = computePersistentStatus(product, now, festivals)
}
