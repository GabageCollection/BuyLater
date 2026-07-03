package com.buylater.domain.model

/**
 * 购物清单
 *
 * @param id 唯一标识
 * @param name 清单名称
 * @param iconName 图标名称，固定图标集合中的 key
 * @param colorHex 颜色十六进制字符串，如 "0xFF0A84FF"
 * @param budgetCap 预算上限，可选
 * @param sortRule 清单内默认排序规则
 * @param description 描述/备注
 */
data class ShoppingList(
    val id: String,
    val name: String,
    val iconName: String,
    val colorHex: String,
    val budgetCap: Double?,
    val sortRule: ListSortRule,
    val description: String?,
)
