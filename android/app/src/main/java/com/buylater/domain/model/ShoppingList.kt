package com.buylater.domain.model

/** 内置默认清单 ID（不可删除；数据库迁移 MIGRATION_3_4 / MIGRATION_8_9 中创建） */
const val DEFAULT_LIST_ID = "default"

/**
 * 购物清单
 *
 * @param id 唯一标识
 * @param name 清单名称
 * @param colorHex 颜色十六进制字符串，如 "0xFF0A84FF"
 * @param budgetCap 预算上限，可选
 * @param sortRule 清单内默认排序规则
 * @param description 描述/备注
 */
data class ShoppingList(
    val id: String,
    val name: String,
    val colorHex: String,
    val budgetCap: Double?,
    val sortRule: ListSortRule,
    val description: String?,
)
