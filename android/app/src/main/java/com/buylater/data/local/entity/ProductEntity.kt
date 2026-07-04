package com.buylater.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val title: String,
    val reason: String?,                    // 新增：为什么想买
    val categoryId: String,
    val status: String,
    val priority: String,
    val purchaseStrategy: String?,
    val tags: String?,
    val currentPrice: Double?,
    val targetPrice: Double?,
    val platform: String?,
    val url: String?,
    val festivalId: String?,
    val reminderDate: Long?,
    val coolingStartAt: Long?,
    val coolingEndAt: Long?,
    val seriesName: String?,
    val budgetGroupId: String?,
    val note: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val purchasedAt: Long?,
    val purchasedPrice: Double?,
    val abandonedReason: String?,
    val lastActionAt: Long? = null,
)
