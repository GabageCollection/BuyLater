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

    /** 一次性读取（后台任务用）：不做清单关联，避免多余的 JOIN 与 Flow 订阅 */
    @Query("SELECT * FROM products ORDER BY createdAt DESC")
    suspend fun getAllProductsOnce(): List<ProductEntity>

    /** 一次性读取商品及关联清单（备份导出单事务快照用） */
    @Transaction
    @Query("SELECT * FROM products ORDER BY createdAt DESC")
    suspend fun getAllProductsWithListsOnce(): List<ProductWithLists>

    @Transaction
    @Query("SELECT * FROM products WHERE id = :id")
    fun getProductById(id: String): Flow<ProductWithLists?>

    @Upsert
    suspend fun insertProduct(product: ProductEntity)

    /** 备份恢复用：批量写入，避免逐行 INSERT 及 REPLACE 触发级联删除 */
    @Upsert
    suspend fun insertProducts(products: List<ProductEntity>)

    @Query("DELETE FROM products")
    suspend fun deleteAllProducts()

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
