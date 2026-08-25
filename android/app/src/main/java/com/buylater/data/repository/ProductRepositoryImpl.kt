package com.buylater.data.repository

import androidx.room.withTransaction
import com.buylater.data.local.AppDatabase
import com.buylater.data.local.dao.ProductDao
import com.buylater.data.local.dao.ShoppingListDao
import com.buylater.data.local.entity.ProductListCrossRef
import com.buylater.data.local.entity.ShoppingListEntity
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.repository.ProductRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/** 内置默认清单（与 MIGRATION_3_4 / MIGRATION_8_9 中创建的保持一致） */
private const val DEFAULT_LIST_ID = "default"
private val DEFAULT_LIST_ENTITY = ShoppingListEntity(
    id = DEFAULT_LIST_ID,
    name = "默认清单",
    colorHex = "0xFF0A84FF",
    budgetCap = null,
    sortRule = "created_desc",
    description = null,
)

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
            // product_list_cross_ref 自 v8 起有外键约束：
            // 兜底确保默认清单存在（历史数据库可能缺失，见 MIGRATION_8_9），
            // 并过滤掉已被删除的清单 ID，避免脏数据导致 FOREIGN KEY 写入失败
            shoppingListDao.insertListIfAbsent(DEFAULT_LIST_ENTITY)
            val existingIds = shoppingListDao.getAllListIdsOnce().toSet()
            val validListIds = product.listIds.distinct().filter { it in existingIds }
                .ifEmpty { listOf(DEFAULT_LIST_ID) }
            validListIds.forEach { listId ->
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
