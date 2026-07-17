package com.buylater.domain.repository

import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductStatus
import kotlinx.coroutines.flow.Flow
import java.time.Instant

interface ProductRepository {
    fun getAllProducts(): Flow<List<Product>>
    fun getProductById(id: String): Flow<Product?>
    fun searchProducts(query: String): Flow<List<Product>>
    suspend fun insertProduct(product: Product)
    suspend fun updateProduct(product: Product)
    suspend fun deleteProduct(product: Product)

    /** 保存商品并同步其清单关联（同一事务，新增/更新通用） */
    suspend fun saveProductWithLists(product: Product)

    /** 仅更新商品状态（后台刷新用），不更新 updatedAt */
    suspend fun updateProductStatus(productId: String, status: ProductStatus, lastActionAt: Instant?)
}
