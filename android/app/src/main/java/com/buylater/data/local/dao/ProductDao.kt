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

    @Query("SELECT * FROM products WHERE status = :status ORDER BY createdAt DESC")
    fun getProductsByStatus(status: String): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE categoryId = :categoryId ORDER BY createdAt DESC")
    fun getProductsByCategory(categoryId: String): Flow<List<ProductEntity>>

    @Transaction
    @Query(
        "SELECT * FROM products WHERE title LIKE '%' || :query || '%' OR note LIKE '%' || :query || '%' ORDER BY createdAt DESC"
    )
    fun searchProducts(query: String): Flow<List<ProductWithLists>>

    @Query("SELECT * FROM products WHERE festivalId = :festivalId ORDER BY createdAt DESC")
    fun getProductsByFestival(festivalId: String): Flow<List<ProductEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity)

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Delete
    suspend fun deleteProduct(product: ProductEntity)
}
