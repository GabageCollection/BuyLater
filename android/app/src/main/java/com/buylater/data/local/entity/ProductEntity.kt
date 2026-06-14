package com.buylater.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val status: String,
    val currentPrice: Double?,
    val targetPrice: Double?,
    val tags: String?,
    val festivalTags: String?,
    val targetDate: Long?,
    val releaseDate: Long?,
    val coolingDays: Int?,
    val coolingStart: Long?,
    val series: String?,
    val note: String?,
    val imagePath: String?,
    val link: String?,
    val priority: Int,
    val actualPrice: Double?,
    val purchasedAt: Long?,
    val createdAt: Long,
    val updatedAt: Long,
)
