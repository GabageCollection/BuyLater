package com.buylater.data.local.dao

import androidx.room.*
import com.buylater.data.local.entity.ProductListCrossRef
import com.buylater.data.local.entity.ShoppingListEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ShoppingListDao {

    @Query("SELECT * FROM shopping_lists ORDER BY name ASC")
    fun getAllLists(): Flow<List<ShoppingListEntity>>

    @Query("SELECT * FROM shopping_lists WHERE id = :id")
    fun getListById(id: String): Flow<ShoppingListEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertList(list: ShoppingListEntity)

    @Update
    suspend fun updateList(list: ShoppingListEntity)

    @Delete
    suspend fun deleteList(list: ShoppingListEntity)

    /** 查询某个商品所属的所有清单 ID */
    @Query("SELECT listId FROM product_list_cross_ref WHERE productId = :productId")
    fun getListIdsForProduct(productId: String): Flow<List<String>>

    /** 查询某个清单下的所有商品 ID */
    @Query("SELECT productId FROM product_list_cross_ref WHERE listId = :listId")
    fun getProductIdsForList(listId: String): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCrossRef(crossRef: ProductListCrossRef)

    @Delete
    suspend fun deleteCrossRef(crossRef: ProductListCrossRef)

    @Query("DELETE FROM product_list_cross_ref WHERE productId = :productId")
    suspend fun deleteCrossRefsForProduct(productId: String)

    @Query("DELETE FROM product_list_cross_ref WHERE listId = :listId")
    suspend fun deleteCrossRefsForList(listId: String)
}
