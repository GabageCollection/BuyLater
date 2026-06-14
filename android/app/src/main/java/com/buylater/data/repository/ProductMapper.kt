package com.buylater.data.repository

import com.buylater.data.local.entity.ProductEntity
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.ProductStatus
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant

private val json = Json { ignoreUnknownKeys = true }

fun ProductEntity.toDomain(): Product = Product(
    id = id,
    name = name,
    category = ProductCategory.fromId(category),
    status = ProductStatus.fromId(status),
    currentPrice = currentPrice,
    targetPrice = targetPrice,
    tags = parseStringList(tags),
    festivalTags = parseStringList(festivalTags),
    targetDate = targetDate?.let { Instant.ofEpochMilli(it) },
    releaseDate = releaseDate?.let { Instant.ofEpochMilli(it) },
    coolingDays = coolingDays,
    coolingStart = coolingStart?.let { Instant.ofEpochMilli(it) },
    series = series,
    note = note,
    imagePath = imagePath,
    link = link,
    priority = priority,
    actualPrice = actualPrice,
    purchasedAt = purchasedAt?.let { Instant.ofEpochMilli(it) },
    createdAt = Instant.ofEpochMilli(createdAt),
    updatedAt = Instant.ofEpochMilli(updatedAt),
)

fun Product.toEntity(): ProductEntity = ProductEntity(
    id = id,
    name = name,
    category = category.id,
    status = status.id,
    currentPrice = currentPrice,
    targetPrice = targetPrice,
    tags = json.encodeToString(tags),
    festivalTags = json.encodeToString(festivalTags),
    targetDate = targetDate?.toEpochMilli(),
    releaseDate = releaseDate?.toEpochMilli(),
    coolingDays = coolingDays,
    coolingStart = coolingStart?.toEpochMilli(),
    series = series,
    note = note,
    imagePath = imagePath,
    link = link,
    priority = priority,
    actualPrice = actualPrice,
    purchasedAt = purchasedAt?.toEpochMilli(),
    createdAt = createdAt.toEpochMilli(),
    updatedAt = updatedAt.toEpochMilli(),
)

private fun parseStringList(raw: String?): List<String> = raw?.let {
    try {
        json.decodeFromString<List<String>>(it)
    } catch (e: Exception) {
        emptyList()
    }
} ?: emptyList()
