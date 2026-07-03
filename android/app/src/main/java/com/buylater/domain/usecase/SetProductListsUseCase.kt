package com.buylater.domain.usecase

import com.buylater.data.repository.ProductRepository
import javax.inject.Inject

/**
 * 重置某个商品所属的清单集合
 */
class SetProductListsUseCase @Inject constructor(
    private val productRepository: ProductRepository,
) {
    suspend operator fun invoke(productId: String, listIds: List<String>) {
        productRepository.setProductLists(productId, listIds)
    }
}
