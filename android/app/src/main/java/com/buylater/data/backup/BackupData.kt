package com.buylater.data.backup

import com.buylater.data.local.entity.ProductEntity
import com.buylater.data.local.entity.ProductListCrossRef
import com.buylater.data.local.entity.ShoppingListEntity
import com.buylater.data.local.FestivalDateSnapshot
import com.buylater.data.local.SettingsSnapshot

/**
 * 备份文件格式不合法（解析/校验失败）时抛出；message 面向用户展示。
 */
class BackupFormatException(message: String) : Exception(message)

/**
 * 一份完整备份：商品、清单、关联关系、购物节与应用设置。
 * 筛选状态等可重新生成的界面偏好不在备份范围内。
 */
data class BackupData(
    val products: List<ProductEntity>,
    val shoppingLists: List<ShoppingListEntity>,
    val crossRefs: List<ProductListCrossRef>,
    val festivalDates: FestivalDateSnapshot = FestivalDateSnapshot(),
    val settings: SettingsSnapshot = SettingsSnapshot(),
    /** v1 备份没有偏好字段；恢复它时必须保留当前设备的购物节和设置。 */
    val preferencesIncluded: Boolean = true,
)
