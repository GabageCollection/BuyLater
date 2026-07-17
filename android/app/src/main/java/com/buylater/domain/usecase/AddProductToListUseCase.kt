package com.buylater.domain.usecase

import com.buylater.domain.repository.ShoppingListRepository
import javax.inject.Inject

class AddProductToListUseCase @Inject constructor(
    private val shoppingListRepository: ShoppingListRepository,
) {
    suspend operator fun invoke(productId: String, listId: String) {
        shoppingListRepository.addProductToList(productId, listId)
    }
}
