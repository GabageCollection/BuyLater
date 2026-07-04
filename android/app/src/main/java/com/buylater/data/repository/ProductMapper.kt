package com.buylater.data.repository

import android.util.Log
import com.buylater.data.local.entity.ProductEntity
import com.buylater.data.local.entity.ProductListCrossRef
import com.buylater.data.local.entity.ProductWithLists
import com.buylater.data.local.entity.ShoppingListEntity
import com.buylater.domain.model.ListSortRule
import com.buylater.domain.model.Priority
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.PurchaseStrategy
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
    listIds = listIds,
    note = note,
    createdAt = Instant.ofEpochMilli(createdAt),
    updatedAt = Instant.ofEpochMilli(updatedAt),
    purchasedAt = purchasedAt?.let { Instant.ofEpochMilli(it) },
    purchasedPrice = purchasedPrice,
    abandonedReason = abandonedReason,
    lastActionAt = lastActionAt?.let { Instant.ofEpochMilli(it) },
)

fun ProductWithLists.toDomain(): Product = product.toDomain(listIds = lists.map { it.id })

fun Product.toEntity(): ProductEntity = ProductEntity(
    id = id,
    title = title,
    reason = reason,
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
    lastActionAt = lastActionAt?.toEpochMilli(),
)

fun ShoppingListEntity.toDomain(): ShoppingList = ShoppingList(
    id = id,
    name = name,
    iconName = iconName,
    colorHex = colorHex,
    budgetCap = budgetCap,
    sortRule = ListSortRule.fromId(sortRule),
    description = description,
)

fun ShoppingList.toEntity(): ShoppingListEntity = ShoppingListEntity(
    id = id,
    name = name,
    iconName = iconName,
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

private fun parseStrategyList(raw: String?): List<PurchaseStrategy> = raw?.let {
    try {
        json.decodeFromString<List<String>>(it).mapNotNull { id -> PurchaseStrategy.fromId(id) }
    } catch (e: SerializationException) {
        Log.w("ProductMapper", "购买策略 JSON 解析失败: $raw", e)
        emptyList()
    }
} ?: emptyList()
