package com.buylater.data.local.entity

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation

/**
 * 商品与其所属清单的 Room 关系对象
 */
data class ProductWithLists(
    @Embedded val product: ProductEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = ProductListCrossRef::class,
            parentColumn = "productId",
            entityColumn = "listId",
        ),
    )
    val lists: List<ShoppingListEntity>,
)

/**
 * 清单与其包含商品的 Room 关系对象
 */
data class ListWithProducts(
    @Embedded val list: ShoppingListEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = ProductListCrossRef::class,
            parentColumn = "listId",
            entityColumn = "productId",
        ),
    )
    val products: List<ProductEntity>,
)
