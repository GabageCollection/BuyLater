package com.buylater.data.local.dao

import androidx.room.*
import com.buylater.data.local.entity.ProductEntity
import com.buylater.data.local.entity.ProductWithLists
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Transaction
    @Query("SELECT * FROM products ORDER BY createdAt DESC")
    fun getAllProducts(): Flow<List<ProductWithLists>>

    @Transaction
    @Query("SELECT * FROM products WHERE id = :id")
    fun getProductById(id: String): Flow<ProductWithLists?>

    // query 需由调用方转义 % / _ / \（ESCAPE '\'），否则用户输入通配符会得到错误匹配
    @Transaction
    @Query(
        "SELECT * FROM products WHERE title LIKE '%' || :query || '%' ESCAPE '\\' OR note LIKE '%' || :query || '%' ESCAPE '\\' ORDER BY createdAt DESC"
    )
    fun searchProducts(query: String): Flow<List<ProductWithLists>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity)

    @Update
    suspend fun updateProduct(product: ProductEntity)

    /** 仅更新状态（后台每日刷新用），不触碰 updatedAt，避免污染"最近编辑"排序 */
    @Query("UPDATE products SET status = :status, lastActionAt = :lastActionAt WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, lastActionAt: Long?)

    @Delete
    suspend fun deleteProduct(product: ProductEntity)

    /** 根据清单 ID 查询商品（SQL JOIN） */
    @Transaction
    @Query(
        """
        SELECT p.* FROM products p
        INNER JOIN product_list_cross_ref ref ON p.id = ref.productId
        WHERE ref.listId = :listId
        ORDER BY p.createdAt DESC
        """
    )
    fun getProductsByListId(listId: String): Flow<List<ProductWithLists>>
}
