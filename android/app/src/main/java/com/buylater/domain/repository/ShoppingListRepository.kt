package com.buylater.domain.repository

import com.buylater.domain.model.Product
import com.buylater.domain.model.ShoppingList
import kotlinx.coroutines.flow.Flow

interface ShoppingListRepository {
    fun getAllLists(): Flow<List<ShoppingList>>
    fun getListById(id: String): Flow<ShoppingList?>
    suspend fun insertList(list: ShoppingList)
    suspend fun updateList(list: ShoppingList)
    suspend fun deleteList(list: ShoppingList)

    /** 查询某个清单下的所有商品 */
    fun getProductsByListId(listId: String): Flow<List<Product>>
}
