package com.buylater.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import kotlinx.serialization.Serializable

/**
 * 商品与清单的多对多关联表
 */
@Serializable
@Entity(
    tableName = "product_list_cross_ref",
    primaryKeys = ["productId", "listId"],
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = ShoppingListEntity::class,
            parentColumns = ["id"],
            childColumns = ["listId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["listId"]),
        Index(value = ["productId"]),
    ],
)
data class ProductListCrossRef(
    val productId: String,
    val listId: String,
)
