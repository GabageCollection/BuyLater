package com.buylater.data.repository

import android.util.Log
import com.buylater.data.local.entity.ProductEntity
import com.buylater.domain.model.Priority
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.PurchaseStrategy
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant

private val json = Json { ignoreUnknownKeys = true }

fun ProductEntity.toDomain(): Product = Product(
    id = id,
    title = title,
    categoryId = categoryId,
    status = ProductStatus.fromId(status),
    priority = Priority.fromId(priority),
    purchaseStrategy = parseStrategyList(purchaseStrategy),
    tags = parseStringList(tags),
    currentPrice = currentPrice,
    targetPrice = targetPrice,
    platform = platform,
    url = url,
    festivalId = festivalId,
    reminderDate = reminderDate?.let { Instant.ofEpochMilli(it) },
    coolingStartAt = coolingStartAt?.let { Instant.ofEpochMilli(it) },
    coolingEndAt = coolingEndAt?.let { Instant.ofEpochMilli(it) },
    seriesName = seriesName,
    budgetGroupId = budgetGroupId,
    note = note,
    createdAt = Instant.ofEpochMilli(createdAt),
    updatedAt = Instant.ofEpochMilli(updatedAt),
    purchasedAt = purchasedAt?.let { Instant.ofEpochMilli(it) },
    purchasedPrice = purchasedPrice,
    abandonedReason = abandonedReason,
)

fun Product.toEntity(): ProductEntity = ProductEntity(
    id = id,
    title = title,
    categoryId = categoryId,
    status = status.id,
    priority = priority.id,
    purchaseStrategy = json.encodeToString(purchaseStrategy.map { it.id }),
    tags = json.encodeToString(tags),
    currentPrice = currentPrice,
    targetPrice = targetPrice,
    platform = platform,
    url = url,
    festivalId = festivalId,
    reminderDate = reminderDate?.toEpochMilli(),
    coolingStartAt = coolingStartAt?.toEpochMilli(),
    coolingEndAt = coolingEndAt?.toEpochMilli(),
    seriesName = seriesName,
    budgetGroupId = budgetGroupId,
    note = note,
    createdAt = createdAt.toEpochMilli(),
    updatedAt = updatedAt.toEpochMilli(),
    purchasedAt = purchasedAt?.toEpochMilli(),
    purchasedPrice = purchasedPrice,
    abandonedReason = abandonedReason,
)

private fun parseStringList(raw: String?): List<String> = raw?.let {
    try {
        json.decodeFromString<List<String>>(it)
    } catch (e: SerializationException) {
        Log.w("ProductMapper", "标签 JSON 解析失败: $raw", e)
        emptyList()
    }
} ?: emptyList()

private fun parseStrategyList(raw: String?): List<PurchaseStrategy> = raw?.let {
    try {
        json.decodeFromString<List<String>>(it).mapNotNull { id -> PurchaseStrategy.fromId(id) }
    } catch (e: SerializationException) {
        Log.w("ProductMapper", "购买策略 JSON 解析失败: $raw", e)
        emptyList()
    }
} ?: emptyList()
