package com.buylater.data.local.entity

import androidx.room.Entity
import androidx.room.Index

/**
 * 商品与清单的多对多关联表
 */
@Entity(
    tableName = "product_list_cross_ref",
    primaryKeys = ["productId", "listId"],
    indices = [
        Index(value = ["listId"]),
        Index(value = ["productId"]),
    ],
)
data class ProductListCrossRef(
    val productId: String,
    val listId: String,
)
