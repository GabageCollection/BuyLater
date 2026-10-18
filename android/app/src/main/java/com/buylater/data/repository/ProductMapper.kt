package com.buylater.data.repository

import android.util.Log
import com.buylater.data.local.entity.ProductEntity
import com.buylater.data.local.entity.ProductWithLists
import com.buylater.data.local.entity.ShoppingListEntity
import com.buylater.domain.model.ListSortRule
import com.buylater.domain.model.Priority
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.ShoppingList
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant

private val json = Json { ignoreUnknownKeys = true }

fun ProductEntity.toDomain(): Product = toDomain(listIds = emptyList())

fun ProductEntity.toDomain(listIds: List<String>): Product = Product(
    id = id,
    title = title,
    reason = reason,
    categoryId = categoryId,
    status = ProductStatus.fromId(status),
    priority = Priority.fromId(priority),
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
    listIds = listIds,
    note = note,
    createdAt = Instant.ofEpochMilli(createdAt),
    updatedAt = Instant.ofEpochMilli(updatedAt),
    purchasedAt = purchasedAt?.let { Instant.ofEpochMilli(it) },
    purchasedPrice = purchasedPrice,
    abandonedReason = abandonedReason,
    festivalDate = festivalDate,
)

fun ProductWithLists.toDomain(): Product = product.toDomain(listIds = lists.map { it.id })

fun Product.toEntity(): ProductEntity = ProductEntity(
    id = id,
    title = title,
    reason = reason,
    categoryId = categoryId,
    status = status.id,
    priority = priority.id,
    purchaseStrategy = null, // 列保留（schema 兼容），领域层已移除该派生字段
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
    budgetGroupId = null, // 列保留（schema 兼容），领域层已移除该死字段
    note = note,
    createdAt = createdAt.toEpochMilli(),
    updatedAt = updatedAt.toEpochMilli(),
    purchasedAt = purchasedAt?.toEpochMilli(),
    purchasedPrice = purchasedPrice,
    abandonedReason = abandonedReason,
    festivalDate = festivalDate,
    // 列保留（schema/备份兼容），领域层不再读该字段，写出恒定值 createdAt
    lastActionAt = createdAt.toEpochMilli(),
)

fun ShoppingListEntity.toDomain(): ShoppingList = ShoppingList(
    id = id,
    name = name,
    colorHex = colorHex,
    budgetCap = budgetCap,
    sortRule = ListSortRule.fromId(sortRule),
    description = description,
)

fun ShoppingList.toEntity(): ShoppingListEntity = ShoppingListEntity(
    id = id,
    name = name,
    colorHex = colorHex,
    budgetCap = budgetCap,
    sortRule = sortRule.id,
    description = description,
)

private fun parseStringList(raw: String?): List<String> = raw?.let {
    try {
        json.decodeFromString<List<String>>(it)
    } catch (e: SerializationException) {
        Log.w("ProductMapper", "标签 JSON 解析失败: $raw", e)
        emptyList()
    }
} ?: emptyList()
