package com.buylater.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 购物清单实体
 */
@Entity(tableName = "shopping_lists")
data class ShoppingListEntity(
    @PrimaryKey val id: String,
    val name: String,
    val iconName: String,
    val colorHex: String,
    val budgetCap: Double?,
    val sortRule: String,
    val description: String?,
)
