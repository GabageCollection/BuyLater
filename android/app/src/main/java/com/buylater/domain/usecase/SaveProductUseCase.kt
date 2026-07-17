package com.buylater.domain.usecase

import com.buylater.domain.repository.ProductRepository
import com.buylater.domain.model.Product
import javax.inject.Inject

/**
 * 保存商品：持久化商品本身，并同步其所属清单关联。
 * 写入与关联同步在仓库层同一事务中完成。
 */
class SaveProductUseCase @Inject constructor(
    private val productRepository: ProductRepository,
) {
    suspend fun insert(product: Product) {
        productRepository.saveProductWithLists(product)
    }

    suspend fun update(product: Product) {
        productRepository.saveProductWithLists(product)
    }
}
