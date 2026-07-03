package com.buylater.domain.usecase

import com.buylater.data.repository.ProductRepository
import javax.inject.Inject

class RemoveProductFromListUseCase @Inject constructor(
    private val productRepository: ProductRepository,
) {
    suspend operator fun invoke(productId: String, listId: String) {
        productRepository.removeProductFromList(productId, listId)
    }
}
