package com.buylater.domain.usecase

import com.buylater.domain.repository.ShoppingListRepository
import com.buylater.domain.model.Product
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetProductsByListUseCase @Inject constructor(
    private val shoppingListRepository: ShoppingListRepository,
) {
    operator fun invoke(listId: String): Flow<List<Product>> =
        shoppingListRepository.getProductsByListId(listId)
}
