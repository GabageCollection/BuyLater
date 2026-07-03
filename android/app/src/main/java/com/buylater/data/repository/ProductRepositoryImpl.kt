package com.buylater.data.repository

import com.buylater.data.local.dao.ProductDao
import com.buylater.data.local.dao.ShoppingListDao
import com.buylater.data.local.entity.ProductListCrossRef
import com.buylater.domain.model.Product
import com.buylater.domain.model.ShoppingList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProductRepositoryImpl @Inject constructor(
    private val productDao: ProductDao,
    private val shoppingListDao: ShoppingListDao,
) : ProductRepository {

    override fun getAllProducts(): Flow<List<Product>> =
        productDao.getAllProducts().map { items -> items.map { it.toDomain() } }

    override fun getProductById(id: String): Flow<Product?> =
        productDao.getProductById(id).map { it?.toDomain() }

    override fun searchProducts(query: String): Flow<List<Product>> =
        productDao.searchProducts(query).map { items -> items.map { it.toDomain() } }

    override suspend fun insertProduct(product: Product) {
        productDao.insertProduct(product.toEntity())
        syncProductLists(product.id, product.listIds)
    }

    override suspend fun updateProduct(product: Product) {
        productDao.updateProduct(product.toEntity())
        syncProductLists(product.id, product.listIds)
    }

    override suspend fun deleteProduct(product: Product) {
        shoppingListDao.deleteCrossRefsForProduct(product.id)
        productDao.deleteProduct(product.toEntity())
    }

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
        shoppingListDao.deleteCrossRefsForList(list.id)
        shoppingListDao.deleteList(list.toEntity())
    }

    override fun getProductsByListId(listId: String): Flow<List<Product>> =
        productDao.getAllProducts().map { items ->
            items
                .filter { productWithLists -> productWithLists.lists.any { it.id == listId } }
                .map { it.toDomain() }
        }

    override suspend fun addProductToList(productId: String, listId: String) {
        shoppingListDao.insertCrossRef(ProductListCrossRef(productId = productId, listId = listId))
    }

    override suspend fun removeProductFromList(productId: String, listId: String) {
        shoppingListDao.deleteCrossRef(ProductListCrossRef(productId = productId, listId = listId))
    }

    override suspend fun setProductLists(productId: String, listIds: List<String>) {
        syncProductLists(productId, listIds)
    }

    private suspend fun syncProductLists(productId: String, listIds: List<String>) {
        shoppingListDao.deleteCrossRefsForProduct(productId)
        listIds.distinct().forEach { listId ->
            shoppingListDao.insertCrossRef(ProductListCrossRef(productId = productId, listId = listId))
        }
    }
}
