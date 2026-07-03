package com.buylater.data.repository

import com.buylater.domain.model.Product
import com.buylater.domain.model.ShoppingList
import kotlinx.coroutines.flow.Flow

interface ProductRepository {
    fun getAllProducts(): Flow<List<Product>>
    fun getProductById(id: String): Flow<Product?>
    fun searchProducts(query: String): Flow<List<Product>>
    suspend fun insertProduct(product: Product)
    suspend fun updateProduct(product: Product)
    suspend fun deleteProduct(product: Product)

    // 购物清单
    fun getAllLists(): Flow<List<ShoppingList>>
    fun getListById(id: String): Flow<ShoppingList?>
    suspend fun insertList(list: ShoppingList)
    suspend fun updateList(list: ShoppingList)
    suspend fun deleteList(list: ShoppingList)

    /** 查询某个清单下的所有商品 */
    fun getProductsByListId(listId: String): Flow<List<Product>>

    /** 将商品添加到清单 */
    suspend fun addProductToList(productId: String, listId: String)

    /** 将商品从清单中移除 */
    suspend fun removeProductFromList(productId: String, listId: String)

    /** 重置商品所属清单 */
    suspend fun setProductLists(productId: String, listIds: List<String>)
}
