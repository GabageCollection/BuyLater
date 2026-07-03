package com.buylater.domain.usecase

import com.buylater.data.repository.ProductRepository
import com.buylater.domain.model.ShoppingList
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetListByIdUseCase @Inject constructor(
    private val productRepository: ProductRepository,
) {
    operator fun invoke(id: String): Flow<ShoppingList?> = productRepository.getListById(id)
}
