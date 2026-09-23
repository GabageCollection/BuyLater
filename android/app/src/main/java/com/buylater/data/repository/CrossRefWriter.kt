package com.buylater.data.repository

import com.buylater.data.local.DefaultList
import com.buylater.data.local.dao.ShoppingListDao
import com.buylater.data.local.entity.ProductListCrossRef

/**
 * 重置商品-清单关联（清空后按给定列表重建）。
 *
 * product_list_cross_ref 自 v8 起有外键约束，所以这里统一过滤掉已被删除的清单 ID，
 * 避免脏数据导致 FOREIGN KEY 写入失败。
 *
 * @param fallbackListId 过滤后没有有效清单时兜底关联的清单；传 null 表示允许"不属于任何清单"
 *                       （此时不会写任何关联，例如用户主动清空清单归属）
 *
 * 调用方必须在外层事务中使用（RoomDatabase.withTransaction）。
 */
internal suspend fun ShoppingListDao.replaceProductLists(
    productId: String,
    listIds: List<String>,
    fallbackListId: String? = null,
) {
    deleteCrossRefsForProduct(productId)
    val candidates = listIds.distinct()
    val existing = getExistingListIds(candidates).toSet()
    var validListIds = candidates.filter { it in existing }
    if (validListIds.isEmpty() && fallbackListId != null) {
        // 仅当确实要回退到默认清单时才保证它存在（INSERT OR IGNORE；历史库可能缺失，见 MIGRATION_8_9）
        insertListIfAbsent(DefaultList.ENTITY)
        validListIds = listOf(fallbackListId)
    }
    validListIds.forEach { listId ->
        insertCrossRef(ProductListCrossRef(productId = productId, listId = listId))
    }
}
