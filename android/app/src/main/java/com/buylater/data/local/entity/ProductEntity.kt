package com.buylater.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * 商品表实体。
 *
 * 可空字段与带默认值的字段同时用于 JSON 备份的反序列化容错（缺字段按默认值处理），
 * 因此新增字段时务必给出默认值，否则旧备份会解析失败。
 */
@Serializable
@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val title: String,
    val reason: String? = null,             // 为什么想买
    val categoryId: String = "other",
    val status: String = "captured",
    val priority: String = "casual",
    val purchaseStrategy: String? = null,
    val tags: String? = null,
    val currentPrice: Double? = null,
    val targetPrice: Double? = null,
    val platform: String? = null,
    val url: String? = null,
    val festivalId: String? = null,
    val reminderDate: Long? = null,
    val coolingStartAt: Long? = null,
    val coolingEndAt: Long? = null,
    val seriesName: String? = null,
    val budgetGroupId: String? = null,
    val note: String? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val purchasedAt: Long? = null,
    val purchasedPrice: Double? = null,
    val abandonedReason: String? = null,
    val lastActionAt: Long? = null,
    @androidx.room.ColumnInfo(defaultValue = "NULL")
    val festivalDate: String? = null,
)
