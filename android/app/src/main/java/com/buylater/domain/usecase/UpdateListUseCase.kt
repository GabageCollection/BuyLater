package com.buylater.domain.usecase

import com.buylater.domain.repository.ShoppingListRepository
import com.buylater.domain.model.ShoppingList
import javax.inject.Inject

class UpdateListUseCase @Inject constructor(
    private val shoppingListRepository: ShoppingListRepository,
) {
    suspend operator fun invoke(list: ShoppingList) {
        shoppingListRepository.updateList(list)
    }
}
