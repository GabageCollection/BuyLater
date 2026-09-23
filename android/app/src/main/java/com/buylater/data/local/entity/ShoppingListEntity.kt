package com.buylater.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * 购物清单实体。默认值用于 JSON 备份的反序列化容错。
 */
@Serializable
@Entity(tableName = "shopping_lists")
data class ShoppingListEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorHex: String = "0xFF0A84FF",
    val budgetCap: Double? = null,
    val sortRule: String = "created_desc",
    val description: String? = null,
)
