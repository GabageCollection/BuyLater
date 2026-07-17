package com.buylater.domain.usecase

import com.buylater.domain.repository.ShoppingListRepository
import javax.inject.Inject

/**
 * 重置某个商品所属的清单集合
 */
class SetProductListsUseCase @Inject constructor(
    private val shoppingListRepository: ShoppingListRepository,
) {
    suspend operator fun invoke(productId: String, listIds: List<String>) {
        shoppingListRepository.setProductLists(productId, listIds)
    }
}
