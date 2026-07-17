package com.buylater.domain.usecase

import com.buylater.domain.repository.ShoppingListRepository
import com.buylater.domain.model.ShoppingList
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetListsUseCase @Inject constructor(
    private val shoppingListRepository: ShoppingListRepository,
) {
    operator fun invoke(): Flow<List<ShoppingList>> = shoppingListRepository.getAllLists()
}
