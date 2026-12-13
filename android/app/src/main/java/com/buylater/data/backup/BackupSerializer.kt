package com.buylater.data.backup

import com.buylater.data.local.FestivalDateSnapshot
import com.buylater.data.local.SettingsSnapshot
import com.buylater.data.local.entity.ProductEntity
import com.buylater.data.local.entity.ProductListCrossRef
import com.buylater.data.local.entity.ShoppingListEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.decodeFromJsonElement
import com.buylater.core.util.MAX_AMOUNT
import com.buylater.domain.model.ProductStatus
import java.time.LocalDate

/**
 * 备份文件（v3，兼容完整的 v1/v2）的顶层结构。
 * ```json
 * {
 *   "version": 3,
 *   "format": "BuyLater",
 *   "exportedAt": 1752800000000,
 *   "products": [ { ...ProductEntity 全部字段 } ],
 *   "shoppingLists": [ { ...ShoppingListEntity 全部字段 } ],
 *   "crossRefs": [ { "productId": "...", "listId": "..." } ],
 *   "festivalDates": { ... },
 *   "settings": { ... }
 * }
 * ```
 * 实体新增字段使用默认值兼容旧记录；顶层版本和三张表结构必须存在，避免把无关 JSON 当成空备份。
 */
@Serializable
data class BackupFile(
    val format: String = "BuyLater",
    val version: Int = BackupSerializer.BACKUP_VERSION,
    val exportedAt: Long = 0L,
    val products: List<ProductEntity> = emptyList(),
    val shoppingLists: List<ShoppingListEntity> = emptyList(),
    val crossRefs: List<ProductListCrossRef> = emptyList(),
    val festivalDates: FestivalDateSnapshot = FestivalDateSnapshot(),
    val settings: SettingsSnapshot = SettingsSnapshot(),
)

/**
 * 备份数据的序列化与校验。
 *
 * 直接用 kotlinx.serialization 映射实体（无中间 Map 层），校验逻辑在写库前完成，
 * 保证"全有或全无"。
 *
 * 容错策略：缺字段用默认值、忽略未知字段；版本不支持/类型错误/校验失败
 * 抛 [BackupFormatException]。
 */
object BackupSerializer {

    const val BACKUP_VERSION = 4

    // 与数据库迁移中的既有默认保持一致
    private const val DEFAULT_CATEGORY_ID = "other"       // ProductCategory.OTHER.id
    private const val DEFAULT_STATUS = "captured"         // ProductStatus.CAPTURED 的存储 id
    private const val DEFAULT_PRIORITY = "casual"         // Priority.CASUAL 的存储 id
    private const val DEFAULT_INTENT = "want"             // PurchaseIntent.WANT 的存储 id

    private val json = Json {
        ignoreUnknownKeys = true   // 向后兼容：新版本新增字段时旧版本仍可读
        encodeDefaults = true      // 与既有导出格式一致：null 字段显式写出
    }

    /** 序列化为 JSON 文本 */
    fun toJson(data: BackupData, exportedAt: Long = System.currentTimeMillis()): String =
        json.encodeToString(
            BackupFile(
                version = BACKUP_VERSION,
                exportedAt = exportedAt,
                products = data.products,
                shoppingLists = data.shoppingLists,
                crossRefs = data.crossRefs,
                festivalDates = data.festivalDates,
                settings = data.settings,
            )
        )

    /**
     * 解析并校验 JSON 文本。
     * @param now 缺失时间戳的填充值，测试可注入固定值
     * @throws BackupFormatException 不是合法备份或内容校验失败时
     */
    fun fromJson(text: String, now: Long = System.currentTimeMillis()): BackupData {
        val file = try {
            val root = json.parseToJsonElement(text) as? JsonObject
                ?: throw invalid("根节点必须是备份对象")
            if ("version" !in root || listOf("products", "shoppingLists", "crossRefs").any { root[it] !is JsonArray }) {
                throw invalid("缺少备份版本或商品、清单、关联数据，不是完整的 BuyLater 备份")
            }
            val parsed = json.decodeFromJsonElement<BackupFile>(root)
            if (parsed.version >= 3 && root["format"]?.jsonPrimitive?.content != "BuyLater") {
                throw invalid("备份标识无效")
            }
            parsed
        } catch (e: SerializationException) {
            throw invalid(e.message?.let { "内容格式不合法（$it）" } ?: "不是合法的 JSON 文件")
        } catch (e: IllegalArgumentException) {
            throw invalid("不是合法的 JSON 文件")
        }

        if (file.version < 1 || file.version > BACKUP_VERSION) {
            throw invalid("不支持的备份版本 v${file.version}")
        }

        val data = BackupData(
            products = file.products.map { it.withFallbackDefaults(now) },
            shoppingLists = file.shoppingLists,
            crossRefs = file.crossRefs,
            festivalDates = file.festivalDates,
            settings = file.settings,
            // v1 备份没有偏好字段；恢复它时必须保留当前设备的购物节和设置
            preferencesIncluded = file.version >= 2,
        )
        validate(data)
        return data
    }

    /** 缺省值兜底：老备份可能没有时间戳，用当前时间填充，避免出现 1970 年；并将 v1 旧状态归一到新版存储 ID */
    private fun ProductEntity.withFallbackDefaults(now: Long): ProductEntity {
        val rawStatus = status.ifBlank { DEFAULT_STATUS }
        val normalizedStatus = ProductStatus.fromIdOrNull(rawStatus)?.id ?: rawStatus
        return copy(
            createdAt = if (createdAt > 0L) createdAt else now,
            updatedAt = if (updatedAt > 0L) updatedAt else now,
            intent = intent.ifBlank { DEFAULT_INTENT },
            categoryId = categoryId.ifBlank { DEFAULT_CATEGORY_ID },
            status = normalizedStatus,
            priority = priority.ifBlank { DEFAULT_PRIORITY },
        )
    }

    private fun isSafeRouteId(id: String): Boolean =
        id.isNotBlank() && id.none { it == '/' || it == '?' || it == '#' || it.isISOControl() }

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

        val priorities = setOf("must", "optional", "casual")
        val intents = setOf("need", "want")
        data.products.forEach { product ->
            product.festivalDate?.let { validateDate(it, "商品购物节日期") }
            if (product.id.isBlank() || product.title.isBlank()) throw invalid("商品 ID 和名称不能为空")
            if (!isSafeRouteId(product.id)) throw invalid("商品 ID「${product.id}」包含非法字符")
            if (product.intent !in intents) throw invalid("商品「${product.title}」的消费意图无效")
            if (ProductStatus.fromIdOrNull(product.status) == null) throw invalid("商品「${product.title}」的状态无效")
            if (product.priority !in priorities) throw invalid("商品「${product.title}」的优先级无效")
            listOf(product.currentPrice, product.targetPrice, product.purchasedPrice).forEach { price ->
                if (price != null && (!price.isFinite() || price < 0 || price > MAX_AMOUNT)) {
                    throw invalid("商品「${product.title}」包含无效价格")
                }
            }
        }
        data.shoppingLists.forEach { list ->
            if (list.id.isBlank() || list.name.isBlank()) throw invalid("清单 ID 和名称不能为空")
            if (!isSafeRouteId(list.id)) throw invalid("清单 ID「${list.id}」包含非法字符")
            if (list.budgetCap != null && (!list.budgetCap.isFinite() || list.budgetCap < 0 || list.budgetCap > MAX_AMOUNT)) {
                throw invalid("清单「${list.name}」包含无效预算")
            }
        }
        data.festivalDates.customDates.values.forEach { date -> validateDate(date, "购物节日期") }
        data.festivalDates.customFestivals.forEach { festival -> validateDate(festival.date, "自定义购物节「${festival.name}」日期") }
    }

    private fun validateDate(value: String, context: String) {
        runCatching { LocalDate.parse(value) }.getOrElse { throw invalid("$context 无效") }
    }

    private fun invalid(detail: String): BackupFormatException =
        BackupFormatException("备份文件无效：$detail")
}
