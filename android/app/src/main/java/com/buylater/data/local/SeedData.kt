package com.buylater.data.local

import com.buylater.data.local.entity.BudgetEntity
import com.buylater.data.local.entity.ProductEntity
import com.buylater.data.local.entity.ProductListCrossRef
import com.buylater.data.local.entity.ShoppingListEntity
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private const val DEFAULT_LIST_ID = "default"

private val json = Json { ignoreUnknownKeys = true }

val SAMPLE_PRODUCTS = listOf(
    ProductEntity(
        id = "p001", title = "塞尔达传说：王国之泪", reason = null, categoryId = "game-cart", status = "captured",
        priority = "must", purchaseStrategy = json.encodeToString(listOf("wait_festival")),
        currentPrice = 320.0, targetPrice = 280.0,
        tags = json.encodeToString(listOf("实体卡带", "Switch")),
        platform = "京东", url = null, festivalId = "double11",
        reminderDate = null, coolingStartAt = null, coolingEndAt = null,
        seriesName = "塞尔达系列", budgetGroupId = null,
        note = "等双11好价，不急",
        createdAt = 1716163200000L, updatedAt = 1717977600000L,
        purchasedAt = null, purchasedPrice = null, abandonedReason = null,
    ),
    ProductEntity(
        id = "p002", title = "Steam Deck OLED 512GB", reason = null, categoryId = "game-console", status = "captured",
        priority = "must", purchaseStrategy = json.encodeToString(listOf("wait_price", "wait_festival")),
        currentPrice = 4200.0, targetPrice = 3800.0,
        tags = json.encodeToString(listOf("新品发售", "Steam")),
        platform = "Steam", url = null, festivalId = "618",
        reminderDate = null, coolingStartAt = null, coolingEndAt = null,
        seriesName = null, budgetGroupId = null,
        note = "等618降价，目标3800以下",
        createdAt = 1713139200000L, updatedAt = 1717804800000L,
        purchasedAt = null, purchasedPrice = null, abandonedReason = null,
    ),
    ProductEntity(
        id = "p003", title = "飞利浦空气炸锅 HD9650", reason = null, categoryId = "daily", status = "cooling",
        priority = "optional", purchaseStrategy = json.encodeToString(emptyList<String>()),
        currentPrice = 299.0, targetPrice = null,
        tags = json.encodeToString(listOf("朋友推荐")),
        platform = null, url = null, festivalId = null,
        reminderDate = null, coolingStartAt = 1718024400000L, coolingEndAt = 1718283600000L,
        seriesName = null, budgetGroupId = null,
        note = "被同事种草，先冷静3天",
        createdAt = 1718024400000L, updatedAt = 1718024400000L,
        purchasedAt = null, purchasedPrice = null, abandonedReason = null,
    ),
    ProductEntity(
        id = "p004", title = "AirPods Pro 第三代", reason = null, categoryId = "digital", status = "captured",
        priority = "must", purchaseStrategy = json.encodeToString(listOf("wait_festival")),
        currentPrice = 1899.0, targetPrice = 1600.0,
        tags = json.encodeToString(listOf("新品发售")),
        platform = "Apple Store", url = null, festivalId = "double11",
        reminderDate = null, coolingStartAt = null, coolingEndAt = null,
        seriesName = "Apple 生态", budgetGroupId = null,
        note = "等双11折扣，心理价位1600",
        createdAt = 1709251200000L, updatedAt = 1717200000000L,
        purchasedAt = null, purchasedPrice = null, abandonedReason = null,
    ),
    ProductEntity(
        id = "p005", title = "空洞骑士：丝之歌", reason = null, categoryId = "digital-game", status = "captured",
        priority = "optional", purchaseStrategy = json.encodeToString(listOf("wait_festival")),
        currentPrice = 168.0, targetPrice = 100.0,
        tags = json.encodeToString(listOf("数字版", "Steam")),
        platform = "Steam", url = null, festivalId = "steam-summer",
        reminderDate = null, coolingStartAt = null, coolingEndAt = null,
        seriesName = null, budgetGroupId = null,
        note = "等发售+夏促折扣",
        createdAt = 1717200000000L, updatedAt = 1717200000000L,
        purchasedAt = null, purchasedPrice = null, abandonedReason = null,
    ),
    ProductEntity(
        id = "p006", title = "Keychron K8 Pro 机械键盘", reason = null, categoryId = "peripheral", status = "captured",
        priority = "must", purchaseStrategy = json.encodeToString(listOf("wait_festival")),
        currentPrice = 598.0, targetPrice = 550.0,
        tags = json.encodeToString(listOf("新品发售")),
        platform = "京东", url = null, festivalId = "618",
        reminderDate = 1718832000000L, coolingStartAt = null, coolingEndAt = null,
        seriesName = null, budgetGroupId = null,
        note = "旧键盘坏了，618必买",
        createdAt = 1717545600000L, updatedAt = 1718150400000L,
        purchasedAt = null, purchasedPrice = null, abandonedReason = null,
    ),
    ProductEntity(
        id = "p007", title = "宝可梦 朱", reason = null, categoryId = "game-cart", status = "captured",
        priority = "casual", purchaseStrategy = json.encodeToString(emptyList<String>()),
        currentPrice = 280.0, targetPrice = null,
        tags = json.encodeToString(listOf("实体卡带", "Switch")),
        platform = null, url = null, festivalId = null,
        reminderDate = null, coolingStartAt = null, coolingEndAt = null,
        seriesName = "宝可梦系列", budgetGroupId = null,
        note = "想补课但手头游戏太多",
        createdAt = 1715328000000L, updatedAt = 1715328000000L,
        purchasedAt = null, purchasedPrice = null, abandonedReason = null,
    ),
    ProductEntity(
        id = "p008", title = "Nintendo Switch OLED", reason = null, categoryId = "game-console", status = "bought",
        priority = "must", purchaseStrategy = json.encodeToString(listOf("wait_festival")),
        currentPrice = 2100.0, targetPrice = 1900.0,
        tags = json.encodeToString(listOf("新品发售", "Switch")),
        platform = "京东", url = null, festivalId = "618",
        reminderDate = null, coolingStartAt = null, coolingEndAt = null,
        seriesName = null, budgetGroupId = null,
        note = "618已入手",
        createdAt = 1713571200000L, updatedAt = 1718668800000L,
        purchasedAt = 1718668800000L, purchasedPrice = 1899.0, abandonedReason = null,
    ),
    ProductEntity(
        id = "p009", title = "Dell 27寸 4K 显示器 U2723QE", reason = null, categoryId = "peripheral", status = "abandoned",
        priority = "optional", purchaseStrategy = json.encodeToString(emptyList<String>()),
        currentPrice = 1599.0, targetPrice = null,
        tags = json.encodeToString(emptyList<String>()),
        platform = null, url = null, festivalId = null,
        reminderDate = null, coolingStartAt = null, coolingEndAt = null,
        seriesName = null, budgetGroupId = null,
        note = "桌子不够大，放弃了",
        createdAt = 1710460800000L, updatedAt = 1716163200000L,
        purchasedAt = null, purchasedPrice = null, abandonedReason = "桌面空间不足",
    ),
    ProductEntity(
        id = "p010", title = "初音未来 十周年纪念手办", reason = null, categoryId = "collectible", status = "captured",
        priority = "optional", purchaseStrategy = json.encodeToString(listOf("wait_festival")),
        currentPrice = 899.0, targetPrice = 700.0,
        tags = json.encodeToString(listOf("限定版")),
        platform = null, url = null, festivalId = "double11",
        reminderDate = null, coolingStartAt = null, coolingEndAt = null,
        seriesName = "初音系列", budgetGroupId = null,
        note = "限定版，双11蹲好价",
        createdAt = 1717804800000L, updatedAt = 1717804800000L,
        purchasedAt = null, purchasedPrice = null, abandonedReason = null,
    ),
    ProductEntity(
        id = "p011", title = "花王洗衣液 替换装 3包装", reason = null, categoryId = "daily", status = "captured",
        priority = "casual", purchaseStrategy = json.encodeToString(listOf("wait_festival")),
        currentPrice = 45.0, targetPrice = null,
        tags = json.encodeToString(listOf("囤货")),
        platform = null, url = null, festivalId = "double12",
        reminderDate = null, coolingStartAt = null, coolingEndAt = null,
        seriesName = null, budgetGroupId = null,
        note = "家里快用完了，双12囤",
        createdAt = 1717977600000L, updatedAt = 1717977600000L,
        purchasedAt = null, purchasedPrice = null, abandonedReason = null,
    ),
    ProductEntity(
        id = "p012", title = "进击的巨人 全套漫画", reason = null, categoryId = "collectible", status = "captured",
        priority = "must", purchaseStrategy = json.encodeToString(listOf("wait_festival")),
        currentPrice = 680.0, targetPrice = 550.0,
        tags = json.encodeToString(listOf("新品发售")),
        platform = null, url = null, festivalId = "618",
        reminderDate = null, coolingStartAt = null, coolingEndAt = null,
        seriesName = "进击的巨人", budgetGroupId = null,
        note = "收全套，618蹲折扣",
        createdAt = 1716854400000L, updatedAt = 1717286400000L,
        purchasedAt = null, purchasedPrice = null, abandonedReason = null,
    ),
)

val SAMPLE_BUDGETS = listOf(
    BudgetEntity(id = "b001", name = "618 预算", amount = 5000.0, type = "festival", festivalTag = "618", month = null),
    BudgetEntity(id = "b002", name = "双11 预算", amount = 3000.0, type = "festival", festivalTag = "double11", month = null),
    BudgetEntity(id = "b003", name = "6月月度预算", amount = 1500.0, type = "monthly", festivalTag = null, month = "2026-06"),
)

suspend fun seedData(database: AppDatabase) {
    val productDao = database.productDao()
    val budgetDao = database.budgetDao()
    val listDao = database.shoppingListDao()

    // 只在首次启动时插入（通过检查是否已有数据）
    val existing = productDao.getAllProducts().first()
    if (existing.isEmpty()) {
        // 确保默认清单存在
        val lists = listDao.getAllLists().first()
        if (lists.none { it.id == DEFAULT_LIST_ID }) {
            listDao.insertList(
                ShoppingListEntity(
                    id = DEFAULT_LIST_ID,
                    name = "默认清单",
                    iconName = "list",
                    colorHex = "0xFF0A84FF",
                    budgetCap = null,
                    sortRule = "created_desc",
                    description = null,
                )
            )
        }

        SAMPLE_PRODUCTS.forEach { product ->
            productDao.insertProduct(product)
            listDao.insertCrossRef(
                ProductListCrossRef(productId = product.id, listId = DEFAULT_LIST_ID)
            )
        }
        SAMPLE_BUDGETS.forEach { budgetDao.insertBudget(it) }
    }
}
