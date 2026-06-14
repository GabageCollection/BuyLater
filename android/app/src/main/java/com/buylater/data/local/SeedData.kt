package com.buylater.data.local

import com.buylater.data.local.entity.BudgetEntity
import com.buylater.data.local.entity.ProductEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val json = Json { ignoreUnknownKeys = true }

val SAMPLE_PRODUCTS = listOf(
    ProductEntity(
        id = "p001", name = "塞尔达传说：王国之泪", category = "game-cart", status = "want",
        currentPrice = 320.0, targetPrice = 280.0,
        tags = json.encodeToString(listOf("实体卡带", "Switch")),
        festivalTags = json.encodeToString(listOf("double11")),
        targetDate = null, releaseDate = 1683849600000L, // 2023-05-12
        coolingDays = 0, coolingStart = null,
        series = "塞尔达系列", note = "等双11好价，不急",
        imagePath = null, link = null, priority = 4,
        actualPrice = null, purchasedAt = null,
        createdAt = 1716163200000L, updatedAt = 1717977600000L,
    ),
    ProductEntity(
        id = "p002", name = "Steam Deck OLED 512GB", category = "game-console", status = "wait-price",
        currentPrice = 4200.0, targetPrice = 3800.0,
        tags = json.encodeToString(listOf("新品发售", "Steam")),
        festivalTags = json.encodeToString(listOf("618")),
        targetDate = null, releaseDate = 1700092800000L,
        coolingDays = 0, coolingStart = null, series = null,
        note = "等618降价，目标3800以下", imagePath = null, link = null, priority = 5,
        actualPrice = null, purchasedAt = null,
        createdAt = 1713139200000L, updatedAt = 1717804800000L,
    ),
    ProductEntity(
        id = "p003", name = "飞利浦空气炸锅 HD9650", category = "daily", status = "cooling",
        currentPrice = 299.0, targetPrice = null,
        tags = json.encodeToString(listOf("朋友推荐")), festivalTags = json.encodeToString(emptyList<String>()),
        targetDate = null, releaseDate = null,
        coolingDays = 3, coolingStart = 1718024400000L,
        series = null, note = "被同事种草，先冷静3天",
        imagePath = null, link = null, priority = 3,
        actualPrice = null, purchasedAt = null,
        createdAt = 1718024400000L, updatedAt = 1718024400000L,
    ),
    ProductEntity(
        id = "p004", name = "AirPods Pro 第三代", category = "digital", status = "wait-festival",
        currentPrice = 1899.0, targetPrice = 1600.0,
        tags = json.encodeToString(listOf("新品发售")), festivalTags = json.encodeToString(listOf("double11")),
        targetDate = null, releaseDate = 1726790400000L,
        coolingDays = 0, coolingStart = null, series = "Apple 生态",
        note = "等双11折扣，心理价位1600", imagePath = null, link = null, priority = 4,
        actualPrice = null, purchasedAt = null,
        createdAt = 1709251200000L, updatedAt = 1717200000000L,
    ),
    ProductEntity(
        id = "p005", name = "空洞骑士：丝之歌", category = "digital-game", status = "want",
        currentPrice = 168.0, targetPrice = 100.0,
        tags = json.encodeToString(listOf("数字版", "Steam")), festivalTags = json.encodeToString(listOf("steam-summer")),
        targetDate = null, releaseDate = null, coolingDays = 0, coolingStart = null,
        series = null, note = "等发售+夏促折扣", imagePath = null, link = null, priority = 3,
        actualPrice = null, purchasedAt = null,
        createdAt = 1717200000000L, updatedAt = 1717200000000L,
    ),
    ProductEntity(
        id = "p006", name = "Keychron K8 Pro 机械键盘", category = "peripheral", status = "must-buy",
        currentPrice = 598.0, targetPrice = 550.0,
        tags = json.encodeToString(listOf("新品发售")), festivalTags = json.encodeToString(listOf("618")),
        targetDate = 1718832000000L, releaseDate = null, coolingDays = 0, coolingStart = null,
        series = null, note = "旧键盘坏了，618必买", imagePath = null, link = null, priority = 5,
        actualPrice = null, purchasedAt = null,
        createdAt = 1717545600000L, updatedAt = 1718150400000L,
    ),
    ProductEntity(
        id = "p007", name = "宝可梦 朱", category = "game-cart", status = "maybe",
        currentPrice = 280.0, targetPrice = null,
        tags = json.encodeToString(listOf("实体卡带", "Switch")), festivalTags = json.encodeToString(emptyList<String>()),
        targetDate = null, releaseDate = 1668700800000L,
        coolingDays = 0, coolingStart = null, series = "宝可梦系列",
        note = "想补课但手头游戏太多", imagePath = null, link = null, priority = 2,
        actualPrice = null, purchasedAt = null,
        createdAt = 1715328000000L, updatedAt = 1715328000000L,
    ),
    ProductEntity(
        id = "p008", name = "Nintendo Switch OLED", category = "game-console", status = "purchased",
        currentPrice = 2100.0, targetPrice = 1900.0,
        tags = json.encodeToString(listOf("新品发售", "Switch")), festivalTags = json.encodeToString(listOf("618")),
        targetDate = null, releaseDate = 1633651200000L, coolingDays = 0, coolingStart = null,
        series = null, note = "618已入手", imagePath = null, link = null, priority = 5,
        actualPrice = 1899.0, purchasedAt = 1718668800000L,
        createdAt = 1713571200000L, updatedAt = 1718668800000L,
    ),
    ProductEntity(
        id = "p009", name = "Dell 27寸 4K 显示器 U2723QE", category = "peripheral", status = "abandoned",
        currentPrice = 1599.0, targetPrice = null,
        tags = json.encodeToString(emptyList<String>()), festivalTags = json.encodeToString(emptyList<String>()),
        targetDate = null, releaseDate = null, coolingDays = 0, coolingStart = null,
        series = null, note = "桌子不够大，放弃了", imagePath = null, link = null, priority = 3,
        actualPrice = null, purchasedAt = null,
        createdAt = 1710460800000L, updatedAt = 1716163200000L,
    ),
    ProductEntity(
        id = "p010", name = "初音未来 十周年纪念手办", category = "collectible", status = "want",
        currentPrice = 899.0, targetPrice = 700.0,
        tags = json.encodeToString(listOf("限定版")), festivalTags = json.encodeToString(listOf("double11")),
        targetDate = null, releaseDate = null,
        coolingDays = 14, coolingStart = null, // 设置了14天冷静期但未开始
        series = "初音系列", note = "限定版，双11蹲好价", imagePath = null, link = null, priority = 3,
        actualPrice = null, purchasedAt = null,
        createdAt = 1717804800000L, updatedAt = 1717804800000L,
    ),
    ProductEntity(
        id = "p011", name = "花王洗衣液 替换装 3包装", category = "daily", status = "want",
        currentPrice = 45.0, targetPrice = null,
        tags = json.encodeToString(listOf("囤货")), festivalTags = json.encodeToString(listOf("double12")),
        targetDate = null, releaseDate = null, coolingDays = 0, coolingStart = null,
        series = null, note = "家里快用完了，双12囤", imagePath = null, link = null, priority = 2,
        actualPrice = null, purchasedAt = null,
        createdAt = 1717977600000L, updatedAt = 1717977600000L,
    ),
    ProductEntity(
        id = "p012", name = "进击的巨人 全套漫画", category = "collectible", status = "wait-festival",
        currentPrice = 680.0, targetPrice = 550.0,
        tags = json.encodeToString(listOf("新品发售")), festivalTags = json.encodeToString(listOf("618")),
        targetDate = null, releaseDate = null, coolingDays = 0, coolingStart = null,
        series = "进击的巨人", note = "收全套，618蹲折扣", imagePath = null, link = null, priority = 4,
        actualPrice = null, purchasedAt = null,
        createdAt = 1716854400000L, updatedAt = 1717286400000L,
    ),
)

val SAMPLE_BUDGETS = listOf(
    BudgetEntity(id = "b001", name = "618 预算", amount = 5000.0, type = "festival", festivalTag = "618", month = null),
    BudgetEntity(id = "b002", name = "双11 预算", amount = 3000.0, type = "festival", festivalTag = "double11", month = null),
    BudgetEntity(id = "b003", name = "6月月度预算", amount = 1500.0, type = "monthly", festivalTag = null, month = "2026-06"),
)

fun seedData(database: AppDatabase) {
    CoroutineScope(Dispatchers.IO).launch {
        val productDao = database.productDao()
        val budgetDao = database.budgetDao()

        // 只在首次启动时插入（通过检查是否已有数据）
        val existing = productDao.getAllProducts().first()
        if (existing.isEmpty()) {
            SAMPLE_PRODUCTS.forEach { productDao.insertProduct(it) }
            SAMPLE_BUDGETS.forEach { budgetDao.insertBudget(it) }
        }
    }
}
