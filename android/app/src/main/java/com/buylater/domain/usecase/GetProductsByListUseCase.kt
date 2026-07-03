package com.buylater.domain.usecase

import com.buylater.data.repository.ProductRepository
import com.buylater.domain.model.Product
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetProductsByListUseCase @Inject constructor(
    private val productRepository: ProductRepository,
) {
    operator fun invoke(listId: String): Flow<List<Product>> =
        productRepository.getProductsByListId(listId)
}
