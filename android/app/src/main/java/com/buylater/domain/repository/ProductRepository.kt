package com.buylater.domain.repository

import com.buylater.domain.model.Product
import kotlinx.coroutines.flow.Flow

interface ProductRepository {
    fun getAllProducts(): Flow<List<Product>>
    fun getProductById(id: String): Flow<Product?>
    suspend fun insertProduct(product: Product)
    suspend fun updateProduct(product: Product)
    suspend fun deleteProduct(product: Product)

    /** 保存商品并同步其清单关联（同一事务，新增/更新通用） */
    suspend fun saveProductWithLists(product: Product)
}
