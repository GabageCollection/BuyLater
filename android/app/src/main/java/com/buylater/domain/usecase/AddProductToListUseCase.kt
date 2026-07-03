package com.buylater.domain.usecase

import com.buylater.data.repository.ProductRepository
import javax.inject.Inject

class AddProductToListUseCase @Inject constructor(
    private val productRepository: ProductRepository,
) {
    suspend operator fun invoke(productId: String, listId: String) {
        productRepository.addProductToList(productId, listId)
    }
}
