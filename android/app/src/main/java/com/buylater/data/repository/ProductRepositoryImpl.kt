package com.buylater.data.repository

import androidx.room.withTransaction
import com.buylater.data.local.AppDatabase
import com.buylater.data.local.DefaultList
import com.buylater.data.local.dao.ProductDao
import com.buylater.data.local.dao.ShoppingListDao
import com.buylater.domain.model.Product
import com.buylater.domain.repository.ProductRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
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
            // insertProduct 是 @Upsert，新增与更新通用且不会触发 REPLACE 的外键级联删除
            productDao.insertProduct(product.toEntity())
            // Empty membership is a deliberate, stable unlisted state; new-product UI selects the default.
            shoppingListDao.replaceProductLists(
                productId = product.id,
                listIds = product.listIds,
                fallbackListId = null,
            )
        }
    }
}
