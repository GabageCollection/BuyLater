package com.buylater.data.repository

import androidx.room.withTransaction
import com.buylater.data.local.AppDatabase
import com.buylater.data.local.dao.ProductDao
import com.buylater.data.local.dao.ShoppingListDao
import com.buylater.data.local.entity.ProductListCrossRef
import com.buylater.domain.model.Product
import com.buylater.domain.model.ShoppingList
import com.buylater.domain.repository.ShoppingListRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** 内置默认清单 ID（与 MIGRATION_3_4 中创建的保持一致），不可删除 */
private const val DEFAULT_LIST_ID = "default"

@Singleton
class ShoppingListRepositoryImpl @Inject constructor(
    private val productDao: ProductDao,
    private val shoppingListDao: ShoppingListDao,
    private val db: AppDatabase,
) : ShoppingListRepository {

    override fun getAllLists(): Flow<List<ShoppingList>> =
        shoppingListDao.getAllLists().map { items -> items.map { it.toDomain() } }

    override fun getListById(id: String): Flow<ShoppingList?> =
        shoppingListDao.getListById(id).map { it?.toDomain() }

    override suspend fun insertList(list: ShoppingList) {
        shoppingListDao.insertList(list.toEntity())
    }

    override suspend fun updateList(list: ShoppingList) {
        shoppingListDao.updateList(list.toEntity())
    }

    override suspend fun deleteList(list: ShoppingList) {
        // 默认清单被商品关联引用，删除会产生悬空引用，静默忽略
        if (list.id == DEFAULT_LIST_ID) return
        db.withTransaction {
            shoppingListDao.deleteCrossRefsForList(list.id)
            shoppingListDao.deleteList(list.toEntity())
        }
    }

    override fun getProductsByListId(listId: String): Flow<List<Product>> =
        productDao.getProductsByListId(listId).map { items -> items.map { it.toDomain() } }

    override suspend fun addProductToList(productId: String, listId: String) {
        shoppingListDao.insertCrossRef(ProductListCrossRef(productId = productId, listId = listId))
    }

    override suspend fun removeProductFromList(productId: String, listId: String) {
        shoppingListDao.deleteCrossRef(ProductListCrossRef(productId = productId, listId = listId))
    }

    override suspend fun setProductLists(productId: String, listIds: List<String>) {
        db.withTransaction {
            shoppingListDao.deleteCrossRefsForProduct(productId)
            listIds.distinct().forEach { listId ->
                shoppingListDao.insertCrossRef(ProductListCrossRef(productId = productId, listId = listId))
            }
        }
    }
}
