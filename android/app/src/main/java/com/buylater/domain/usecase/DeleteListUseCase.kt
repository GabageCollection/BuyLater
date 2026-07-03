package com.buylater.domain.usecase

import com.buylater.data.repository.ProductRepository
import com.buylater.domain.model.ShoppingList
import javax.inject.Inject

class DeleteListUseCase @Inject constructor(
    private val productRepository: ProductRepository,
) {
    suspend operator fun invoke(list: ShoppingList) {
        productRepository.deleteList(list)
    }
}
