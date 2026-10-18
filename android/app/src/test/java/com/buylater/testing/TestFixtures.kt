package com.buylater.testing

import com.buylater.data.local.entity.ProductEntity
import com.buylater.data.local.entity.ShoppingListEntity
import com.buylater.domain.model.ListSortRule
import com.buylater.domain.model.Priority
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.ShoppingFestival
import com.buylater.domain.model.ShoppingList
import java.time.Instant

/**
 * 测试夹具：统一的构造入口，默认值齐全，各测试只覆盖自己关心的字段。
 * 新增 Product/ProductEntity 字段时只改这里，不用改十几个测试文件。
 */

fun product(
    id: String = "p1",
    title: String = "测试商品",
    status: ProductStatus = ProductStatus.CAPTURED,
    createdAt: Instant = Instant.parse("2026-01-01T00:00:00Z"),
    updatedAt: Instant = createdAt,
    reason: String? = null,
    categoryId: String = ProductCategory.OTHER.id,
    priority: Priority = Priority.OPTIONAL,
    tags: List<String> = emptyList(),
    currentPrice: Double? = null,
    targetPrice: Double? = null,
    platform: String? = null,
    url: String? = null,
    festivalId: String? = null,
    reminderDate: Instant? = null,
    coolingStartAt: Instant? = null,
    coolingEndAt: Instant? = null,
    seriesName: String? = null,
    listIds: List<String> = emptyList(),
    note: String? = null,
    purchasedAt: Instant? = null,
    purchasedPrice: Double? = null,
    abandonedReason: String? = null,
    festivalDate: String? = null,
): Product = Product(
    id = id,
    title = title,
    createdAt = createdAt,
    updatedAt = updatedAt,
    reason = reason,
    categoryId = categoryId,
    status = status,
    priority = priority,
    tags = tags,
    currentPrice = currentPrice,
    targetPrice = targetPrice,
    platform = platform,
    url = url,
    festivalId = festivalId,
    reminderDate = reminderDate,
    coolingStartAt = coolingStartAt,
    coolingEndAt = coolingEndAt,
    seriesName = seriesName,
    listIds = listIds,
    note = note,
    purchasedAt = purchasedAt,
    purchasedPrice = purchasedPrice,
    abandonedReason = abandonedReason,
    festivalDate = festivalDate,
)

fun productEntity(
    id: String = "p1",
    title: String = "测试商品",
    status: String = ProductStatus.CAPTURED.id,
    createdAt: Long = 1735689600000L, // 2026-01-01T00:00:00Z
    updatedAt: Long = createdAt,
    reason: String? = null,
    categoryId: String = ProductCategory.OTHER.id,
    priority: String = Priority.OPTIONAL.id,
    purchaseStrategy: String? = null,
    tags: String? = null,
    currentPrice: Double? = null,
    targetPrice: Double? = null,
    platform: String? = null,
    url: String? = null,
    festivalId: String? = null,
    reminderDate: Long? = null,
    coolingStartAt: Long? = null,
    coolingEndAt: Long? = null,
    seriesName: String? = null,
    budgetGroupId: String? = null,
    note: String? = null,
    purchasedAt: Long? = null,
    purchasedPrice: Double? = null,
    abandonedReason: String? = null,
    lastActionAt: Long? = null,
    festivalDate: String? = null,
): ProductEntity = ProductEntity(
    id = id,
    title = title,
    reason = reason,
    categoryId = categoryId,
    status = status,
    priority = priority,
    purchaseStrategy = purchaseStrategy,
    tags = tags,
    currentPrice = currentPrice,
    targetPrice = targetPrice,
    platform = platform,
    url = url,
    festivalId = festivalId,
    reminderDate = reminderDate,
    coolingStartAt = coolingStartAt,
    coolingEndAt = coolingEndAt,
    seriesName = seriesName,
    budgetGroupId = budgetGroupId,
    note = note,
    createdAt = createdAt,
    updatedAt = updatedAt,
    purchasedAt = purchasedAt,
    purchasedPrice = purchasedPrice,
    abandonedReason = abandonedReason,
    festivalDate = festivalDate,
    lastActionAt = lastActionAt,
)

fun shoppingList(
    id: String = "l1",
    name: String = "测试清单",
    colorHex: String = "0xFF0A84FF",
    budgetCap: Double? = null,
    sortRule: ListSortRule = ListSortRule.CREATED_DESC,
    description: String? = null,
): ShoppingList = ShoppingList(
    id = id,
    name = name,
    colorHex = colorHex,
    budgetCap = budgetCap,
    sortRule = sortRule,
    description = description,
)

fun shoppingListEntity(
    id: String = "l1",
    name: String = "测试清单",
    colorHex: String = "0xFF0A84FF",
    budgetCap: Double? = null,
    sortRule: String = ListSortRule.CREATED_DESC.id,
    description: String? = null,
): ShoppingListEntity = ShoppingListEntity(
    id = id,
    name = name,
    colorHex = colorHex,
    budgetCap = budgetCap,
    sortRule = sortRule,
    description = description,
)

fun festival(
    id: String = "f1",
    name: String = "测试购物节",
    date: String = "2026-11-11",
    color: Long = 0xFFF59E0B,
): ShoppingFestival = ShoppingFestival(id = id, name = name, date = date, color = color)
