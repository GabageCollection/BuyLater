package com.buylater.data.repository

import androidx.room.withTransaction
import com.buylater.data.local.AppDatabase
import com.buylater.data.local.dao.ProductDao
import com.buylater.data.local.dao.ShoppingListDao
import com.buylater.data.local.entity.ProductListCrossRef
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.repository.ProductRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProductRepositoryImpl @Inject constructor(
    private val productDao: ProductDao,
    private val shoppingListDao: ShoppingListDao,
    private val db: AppDatabase,
) : ProductRepository {

    override fun getAllProducts(): Flow<List<Product>> =
        productDao.getAllProducts().map { items -> items.map { it.toDomain() } }

    override fun getProductById(id: String): Flow<Product?> =
        productDao.getProductById(id).map { it?.toDomain() }

    override fun searchProducts(query: String): Flow<List<Product>> =
        productDao.searchProducts(escapeLikeWildcards(query)).map { items -> items.map { it.toDomain() } }

    override suspend fun insertProduct(product: Product) {
        productDao.insertProduct(product.toEntity())
    }

    override suspend fun updateProduct(product: Product) {
        productDao.updateProduct(product.toEntity())
    }

    override suspend fun deleteProduct(product: Product) {
        // 连带清理清单关联，避免 product_list_cross_ref 积累孤儿行
        db.withTransaction {
            shoppingListDao.deleteCrossRefsForProduct(product.id)
            productDao.deleteProduct(product.toEntity())
        }
    }

    override suspend fun saveProductWithLists(product: Product) {
        db.withTransaction {
            // insertProduct 是 OnConflictStrategy.REPLACE，新增与更新通用
            productDao.insertProduct(product.toEntity())
            shoppingListDao.deleteCrossRefsForProduct(product.id)
            product.listIds.distinct().forEach { listId ->
                shoppingListDao.insertCrossRef(ProductListCrossRef(productId = product.id, listId = listId))
            }
        }
    }

    override suspend fun updateProductStatus(productId: String, status: ProductStatus, lastActionAt: Instant?) {
        productDao.updateStatus(productId, status.id, lastActionAt?.toEpochMilli())
    }

    /** 转义 LIKE 通配符（与 ProductDao.searchProducts 的 ESCAPE '\' 配套） */
    private fun escapeLikeWildcards(query: String): String = buildString(query.length) {
        for (c in query) {
            if (c == '\\' || c == '%' || c == '_') append('\\')
            append(c)
        }
    }
}
