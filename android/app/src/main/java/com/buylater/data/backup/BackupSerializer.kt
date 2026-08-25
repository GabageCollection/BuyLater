package com.buylater.data.backup

import com.buylater.data.local.entity.ProductEntity
import com.buylater.data.local.entity.ProductListCrossRef
import com.buylater.data.local.entity.ShoppingListEntity
import com.buylater.data.local.FestivalDateSnapshot
import com.buylater.data.local.SettingsSnapshot
import com.buylater.domain.model.CustomFestivalEntry
import java.time.LocalDate

/**
 * 备份数据的纯 Kotlin 序列化/反序列化（BackupData ↔ Map 结构）。
 *
 * 不依赖 org.json / Android SDK，因此可以在纯 JVM 单元测试中覆盖全部校验逻辑；
 * JSON 文本 ↔ Map 的桥接见 [BackupJson]。
 *
 * 备份格式（v2）：
 * ```json
 * {
 *   "version": 1,
 *   "exportedAt": 1752800000000,
 *   "products": [ { ...ProductEntity 全部字段, 可空字段为 null } ],
 *   "shoppingLists": [ { ...ShoppingListEntity 全部字段 } ],
 *   "crossRefs": [ { "productId": "...", "listId": "..." } ],
 *   "festivalDates": { ... },
 *   "settings": { ... }
 * }
 * ```
 *
 * 容错策略：缺可空字段用默认值、忽略未知字段；缺必填字段/类型错误/版本不支持
 * 抛 [BackupFormatException]（恢复方在写库前完成全部解析，保证全有或全无）。
 */
object BackupSerializer {

    const val BACKUP_VERSION = 2

    // 与数据库迁移中的既有默认保持一致
    private const val DEFAULT_CATEGORY_ID = "other"       // ProductCategory.OTHER.id
    private const val DEFAULT_STATUS = "captured"         // ProductStatus.CAPTURED 的存储 id
    private const val DEFAULT_PRIORITY = "casual"         // Priority.CASUAL 的存储 id
    private const val DEFAULT_LIST_COLOR = "0xFF0A84FF"   // 默认清单颜色（见 MIGRATION_3_4）
    private const val DEFAULT_SORT_RULE = "created_desc"

    // ---- 序列化 ----

    fun toMap(data: BackupData, exportedAt: Long = System.currentTimeMillis()): Map<String, Any?> = mapOf(
        "version" to BACKUP_VERSION,
        "exportedAt" to exportedAt,
        "products" to data.products.map(::productToMap),
        "shoppingLists" to data.shoppingLists.map(::listToMap),
        "crossRefs" to data.crossRefs.map {
            mapOf("productId" to it.productId, "listId" to it.listId)
        },
        "festivalDates" to festivalDatesToMap(data.festivalDates),
        "settings" to settingsToMap(data.settings),
    )

    private fun productToMap(p: ProductEntity): Map<String, Any?> = mapOf(
        "id" to p.id,
        "title" to p.title,
        "reason" to p.reason,
        "categoryId" to p.categoryId,
        "status" to p.status,
        "priority" to p.priority,
        "purchaseStrategy" to p.purchaseStrategy,
        "tags" to p.tags,
        "currentPrice" to p.currentPrice,
        "targetPrice" to p.targetPrice,
        "platform" to p.platform,
        "url" to p.url,
        "festivalId" to p.festivalId,
        "reminderDate" to p.reminderDate,
        "coolingStartAt" to p.coolingStartAt,
        "coolingEndAt" to p.coolingEndAt,
        "seriesName" to p.seriesName,
        "budgetGroupId" to p.budgetGroupId,
        "note" to p.note,
        "createdAt" to p.createdAt,
        "updatedAt" to p.updatedAt,
        "purchasedAt" to p.purchasedAt,
        "purchasedPrice" to p.purchasedPrice,
        "abandonedReason" to p.abandonedReason,
        "lastActionAt" to p.lastActionAt,
    )

    private fun listToMap(l: ShoppingListEntity): Map<String, Any?> = mapOf(
        "id" to l.id,
        "name" to l.name,
        "colorHex" to l.colorHex,
        "budgetCap" to l.budgetCap,
        "sortRule" to l.sortRule,
        "description" to l.description,
    )

    // ---- 反序列化 ----

    /**
     * @param raw 解析后的 JSON 结构（Map/List/基本类型）
     * @param now 缺失的 createdAt/updatedAt 的填充值，测试可注入固定值
     * @throws BackupFormatException 结构不合法时
     */
    fun fromMap(raw: Any?, now: Long = System.currentTimeMillis()): BackupData {
        val root = raw as? Map<*, *> ?: throw invalid("不是备份对象")

        val version = (root["version"] as? Number)?.toInt()
            ?: throw invalid("缺少版本号")
        if (version < 1 || version > BACKUP_VERSION) {
            throw invalid("不支持的备份版本 v$version")
        }

        val products = parseArray(root, "products") { item, i -> productFromMap(item, i, now) }
        val lists = parseArray(root, "shoppingLists") { item, i -> listFromMap(item, i) }
        val crossRefs = parseArray(root, "crossRefs") { item, i -> crossRefFromMap(item, i) }
        val data = BackupData(
            products = products,
            shoppingLists = lists,
            crossRefs = crossRefs,
            festivalDates = festivalDatesFromMap(root["festivalDates"]),
            settings = settingsFromMap(root["settings"]),
            preferencesIncluded = version >= 2,
        )
        validate(data)
        return data
    }

    private fun productFromMap(raw: Any?, index: Int, now: Long): ProductEntity {
        val ctx = "第 ${index + 1} 个商品"
        val m = raw as? Map<*, *> ?: throw invalid("$ctx 不是对象")
        return ProductEntity(
            id = reqString(m, "id", ctx),
            title = reqString(m, "title", ctx),
            reason = optString(m, "reason"),
            categoryId = optString(m, "categoryId") ?: DEFAULT_CATEGORY_ID,
            status = optString(m, "status") ?: DEFAULT_STATUS,
            priority = optString(m, "priority") ?: DEFAULT_PRIORITY,
            purchaseStrategy = optString(m, "purchaseStrategy"),
            tags = optString(m, "tags"),
            currentPrice = optDouble(m, "currentPrice"),
            targetPrice = optDouble(m, "targetPrice"),
            platform = optString(m, "platform"),
            url = optString(m, "url"),
            festivalId = optString(m, "festivalId"),
            reminderDate = optLong(m, "reminderDate"),
            coolingStartAt = optLong(m, "coolingStartAt"),
            coolingEndAt = optLong(m, "coolingEndAt"),
            seriesName = optString(m, "seriesName"),
            budgetGroupId = optString(m, "budgetGroupId"),
            note = optString(m, "note"),
            createdAt = optLong(m, "createdAt") ?: now,
            updatedAt = optLong(m, "updatedAt") ?: now,
            purchasedAt = optLong(m, "purchasedAt"),
            purchasedPrice = optDouble(m, "purchasedPrice"),
            abandonedReason = optString(m, "abandonedReason"),
            lastActionAt = optLong(m, "lastActionAt"),
        )
    }

    private fun listFromMap(raw: Any?, index: Int): ShoppingListEntity {
        val ctx = "第 ${index + 1} 个清单"
        val m = raw as? Map<*, *> ?: throw invalid("$ctx 不是对象")
        return ShoppingListEntity(
            id = reqString(m, "id", ctx),
            name = reqString(m, "name", ctx),
            colorHex = optString(m, "colorHex") ?: DEFAULT_LIST_COLOR,
            budgetCap = optDouble(m, "budgetCap"),
            sortRule = optString(m, "sortRule") ?: DEFAULT_SORT_RULE,
            description = optString(m, "description"),
        )
    }

    private fun crossRefFromMap(raw: Any?, index: Int): ProductListCrossRef {
        val ctx = "第 ${index + 1} 条商品-清单关联"
        val m = raw as? Map<*, *> ?: throw invalid("$ctx 不是对象")
        return ProductListCrossRef(
            productId = reqString(m, "productId", ctx),
            listId = reqString(m, "listId", ctx),
        )
    }

    private fun festivalDatesToMap(snapshot: FestivalDateSnapshot): Map<String, Any?> = mapOf(
        "customDates" to snapshot.customDates,
        "customFestivals" to snapshot.customFestivals.map {
            mapOf("id" to it.id, "name" to it.name, "date" to it.date, "color" to it.color)
        },
        "deletedPresetIds" to snapshot.deletedPresetIds.toList(),
    )

    private fun festivalDatesFromMap(raw: Any?): FestivalDateSnapshot {
        val map = raw as? Map<*, *> ?: return FestivalDateSnapshot()
        val dates = (map["customDates"] as? Map<*, *>)
            ?.mapNotNull { (id, date) ->
                val key = id as? String
                val value = date as? String
                if (key.isNullOrBlank() || value.isNullOrBlank()) null else key to value
            }?.toMap().orEmpty()
        val custom = (map["customFestivals"] as? List<*>)?.mapIndexed { index, item ->
            val entry = item as? Map<*, *> ?: throw invalid("第 ${index + 1} 个自定义购物节不是对象")
            CustomFestivalEntry(
                id = reqString(entry, "id", "第 ${index + 1} 个自定义购物节"),
                name = reqString(entry, "name", "第 ${index + 1} 个自定义购物节"),
                date = reqString(entry, "date", "第 ${index + 1} 个自定义购物节"),
                color = (entry["color"] as? Number)?.toLong()
                    ?: throw invalid("第 ${index + 1} 个自定义购物节缺少颜色"),
            )
        }.orEmpty()
        val deleted = (map["deletedPresetIds"] as? List<*>)
            ?.mapNotNull { it as? String }
            ?.filter { it.isNotBlank() }
            ?.toSet().orEmpty()
        return FestivalDateSnapshot(dates, custom, deleted)
    }

    private fun settingsToMap(snapshot: SettingsSnapshot): Map<String, Any?> = mapOf(
        "theme" to snapshot.theme,
        "notificationsEnabled" to snapshot.notificationsEnabled,
        "onboardingCompleted" to snapshot.onboardingCompleted,
    )

    private fun settingsFromMap(raw: Any?): SettingsSnapshot {
        val map = raw as? Map<*, *> ?: return SettingsSnapshot()
        return SettingsSnapshot(
            theme = (map["theme"] as? String)?.takeIf { it in setOf("SYSTEM", "LIGHT", "DARK") }
                ?: SettingsSnapshot().theme,
            notificationsEnabled = map["notificationsEnabled"] as? Boolean ?: true,
            onboardingCompleted = map["onboardingCompleted"] as? Boolean ?: false,
        )
    }

    private fun validate(data: BackupData) {
        fun duplicate(values: List<String>): String? = values.groupingBy { it }.eachCount()
            .entries.firstOrNull { it.value > 1 }?.key

        duplicate(data.products.map { it.id })?.let { throw invalid("商品 ID 重复：$it") }
        duplicate(data.shoppingLists.map { it.id })?.let { throw invalid("清单 ID 重复：$it") }
        duplicate(data.crossRefs.map { "${it.productId}\u0000${it.listId}" })
            ?.let { throw invalid("商品与清单关联重复") }

        val productIds = data.products.map { it.id }.toSet()
        val listIds = data.shoppingLists.map { it.id }.toSet()
        data.crossRefs.firstOrNull { it.productId !in productIds || it.listId !in listIds }?.let {
            throw invalid("存在指向不存在商品或清单的关联")
        }

        val statuses = setOf("captured", "cooling", "review_due", "waiting_price", "waiting_festival", "ready_to_buy", "bought", "abandoned")
        val priorities = setOf("must", "optional", "casual")
        data.products.forEach { product ->
            if (product.status !in statuses) throw invalid("商品「${product.title}」的状态无效")
            if (product.priority !in priorities) throw invalid("商品「${product.title}」的优先级无效")
            listOf(product.currentPrice, product.targetPrice, product.purchasedPrice).forEach { price ->
                if (price != null && (!price.isFinite() || price < 0)) {
                    throw invalid("商品「${product.title}」包含无效价格")
                }
            }
        }
        data.shoppingLists.forEach { list ->
            if (list.budgetCap != null && (!list.budgetCap.isFinite() || list.budgetCap < 0)) {
                throw invalid("清单「${list.name}」包含无效预算")
            }
        }
        data.festivalDates.customDates.values.forEach { date -> validateDate(date, "购物节日期") }
        data.festivalDates.customFestivals.forEach { festival -> validateDate(festival.date, "自定义购物节「${festival.name}」日期") }
    }

    private fun validateDate(value: String, context: String) {
        runCatching { LocalDate.parse(value) }.getOrElse { throw invalid("$context 无效") }
    }

    // ---- 字段读取辅助（类型不符按缺失处理，属容错的一部分）----

    private fun <T> parseArray(
        root: Map<*, *>,
        key: String,
        itemParser: (Any?, Int) -> T,
    ): List<T> {
        val raw = root[key] ?: return emptyList()
        val list = raw as? List<*> ?: throw invalid("「$key」应为数组")
        return list.mapIndexed { index, item -> itemParser(item, index) }
    }

    private fun reqString(map: Map<*, *>, key: String, ctx: String): String =
        (map[key] as? String)?.takeIf { it.isNotBlank() }
            ?: throw invalid("$ctx 缺少必填字段「$key」")

    private fun optString(map: Map<*, *>, key: String): String? = map[key] as? String

    private fun optLong(map: Map<*, *>, key: String): Long? = (map[key] as? Number)?.toLong()

    private fun optDouble(map: Map<*, *>, key: String): Double? = (map[key] as? Number)?.toDouble()

    private fun invalid(detail: String): BackupFormatException =
        BackupFormatException("备份文件无效：$detail")
}
