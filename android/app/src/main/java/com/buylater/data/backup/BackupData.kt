package com.buylater.data.backup

import com.buylater.data.local.entity.ProductEntity
import com.buylater.data.local.entity.ProductListCrossRef
import com.buylater.data.local.entity.ShoppingListEntity

/**
 * 备份文件格式不合法（解析/校验失败）时抛出；message 面向用户展示。
 */
class BackupFormatException(message: String) : Exception(message)

/**
 * 一份完整备份：products + shopping_lists + product_list_cross_ref 三张表。
 * budgets 等派生/辅助数据不在备份范围内。
 */
data class BackupData(
    val products: List<ProductEntity>,
    val shoppingLists: List<ShoppingListEntity>,
    val crossRefs: List<ProductListCrossRef>,
)
