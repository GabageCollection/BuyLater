package com.buylater.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * 商品表实体（clean-slate v1）。
 * 同时用于 JSON 备份反序列化，新增字段须提供默认值以保持向后兼容。
 */
@Serializable
@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val title: String,
    val intent: String = "want",
    val reason: String? = null,
    val categoryId: String = "other",
    val status: String = "captured",
    val priority: String = "casual",
    val tags: String? = null,
    val currentPrice: Double? = null,
    val targetPrice: Double? = null,
    val platform: String? = null,
    val url: String? = null,
    val festivalId: String? = null,
    val festivalDate: String? = null,
    val reminderDate: Long? = null,
    val coolingStartAt: Long? = null,
    val coolingEndAt: Long? = null,
    val seriesName: String? = null,
    val note: String? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val purchasedAt: Long? = null,
    val purchasedPrice: Double? = null,
    val abandonedReason: String? = null,
)
