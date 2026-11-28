package com.buylater.data.local.dao

import androidx.room.*
import com.buylater.data.local.entity.ProductListCrossRef
import com.buylater.data.local.entity.ShoppingListEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ShoppingListDao {

    @Query("SELECT * FROM shopping_lists ORDER BY name ASC")
    fun getAllLists(): Flow<List<ShoppingListEntity>>

    /** 一次性读取全部清单（备份导出单事务快照用） */
    @Query("SELECT * FROM shopping_lists ORDER BY name ASC")
    suspend fun getAllListsOnce(): List<ShoppingListEntity>

    @Query("SELECT * FROM shopping_lists WHERE id = :id")
    fun getListById(id: String): Flow<ShoppingListEntity?>

    /** 只查候选集合中真实存在的清单 ID（替代全表读取） */
    @Query("SELECT id FROM shopping_lists WHERE id IN (:ids)")
    suspend fun getExistingListIds(ids: List<String>): List<String>

    /** 仅当清单不存在时插入（用于默认清单兜底，不会覆盖用户改过的名字） */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertListIfAbsent(list: ShoppingListEntity)

    @Upsert
    suspend fun insertList(list: ShoppingListEntity)

    /** 备份恢复用：批量写入，避免逐行 INSERT 及 REPLACE 触发级联删除 */
    @Upsert
    suspend fun insertLists(lists: List<ShoppingListEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCrossRefs(crossRefs: List<ProductListCrossRef>)

    @Query("DELETE FROM shopping_lists")
    suspend fun deleteAllLists()

    @Query("DELETE FROM product_list_cross_ref")
    suspend fun deleteAllCrossRefs()

    @Update
    suspend fun updateList(list: ShoppingListEntity)

    @Delete
    suspend fun deleteList(list: ShoppingListEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCrossRef(crossRef: ProductListCrossRef)

    @Query("DELETE FROM product_list_cross_ref WHERE productId = :productId")
    suspend fun deleteCrossRefsForProduct(productId: String)

    @Query("DELETE FROM product_list_cross_ref WHERE listId = :listId")
    suspend fun deleteCrossRefsForList(listId: String)
}
