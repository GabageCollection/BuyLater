package com.buylater.data.local

import com.buylater.data.local.entity.ShoppingListEntity
import com.buylater.domain.model.DEFAULT_LIST_ID

/**
 * 内置默认清单的唯一定义点（与 MIGRATION_3_4 / MIGRATION_8_9 中创建的行保持一致）。
 * 迁移里的历史 SQL 保持字面量不动（迁移应当冻结），此处供"当前"代码引用。
 */
object DefaultList {
    const val ID = DEFAULT_LIST_ID
    const val NAME = "默认清单"
    const val COLOR_HEX = "0xFF0A84FF"
    const val SORT_RULE = "created_desc"

    val ENTITY = ShoppingListEntity(
        id = ID,
        name = NAME,
        colorHex = COLOR_HEX,
        budgetCap = null,
        sortRule = SORT_RULE,
        description = null,
    )

    /** onCreate 回调与 MIGRATION_8_9 共用；列与 v6 之后（无 iconName）的 schema 一致 */
    const val INSERT_SQL = """
        INSERT OR IGNORE INTO shopping_lists (id, name, colorHex, budgetCap, sortRule, description)
        VALUES ('$ID', '$NAME', '$COLOR_HEX', NULL, '$SORT_RULE', NULL)
    """
}
