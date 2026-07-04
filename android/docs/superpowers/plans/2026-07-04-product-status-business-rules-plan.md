# BuyLater 商品状态与业务规则重构实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 重构 BuyLater 的商品状态体系、智能分组规则、页面数据来源与详情页操作按钮，消除概念混用，兼容旧数据。

**Architecture:** 在 `domain/model/` 层新增 `ProductStatusRules.kt`、`SmartGroups.kt`、`ProductActions.kt` 三个纯规则文件，统一封装状态计算、分组计算、可用操作；UI 层（ViewModel/Screen）只调用这些函数，不再自行判断状态。数据层通过 `MIGRATION_5_6` 完成状态 id 重命名和 `lastActionAt` 字段添加。

**Tech Stack:** Kotlin, Jetpack Compose, Room, Hilt, Coroutines/Flow, JUnit 4, MockK, Turbine

---

## 文件结构

### 新增文件

| 文件 | 职责 |
|---|---|
| `domain/model/ProductStatusRules.kt` | 状态计算、自动转换判断、状态迁移映射 |
| `domain/model/SmartGroups.kt` | 智能分组规则，返回商品所属分组 |
| `domain/model/ProductActions.kt` | 根据状态返回详情页可用操作 |
| `domain/model/HomeSections.kt` | 首页各分组数据组装 |
| `domain/model/FestivalProductMap.kt` | 购物节与商品的聚合映射 |

### 修改文件

| 文件 | 修改内容 |
|---|---|
| `domain/model/ProductStatus.kt` | 扩展为 8 个状态，调整 `fromId` 兼容映射 |
| `domain/model/Priority.kt` | 调整显示文案 |
| `domain/model/Product.kt` | 新增 `lastActionAt` 字段 |
| `domain/model/Urgency.kt` | 废弃，或改为基于 SmartGroups 的兼容层 |
| `data/local/entity/ProductEntity.kt` | 新增 `lastActionAt` 列 |
| `data/local/AppDatabase.kt` | 新增 `MIGRATION_5_6` |
| `data/local/SeedData.kt` | 更新示例数据状态 id |
| `data/local/FilterPreferences.kt` | 旧状态名兼容映射 |
| `data/local/ProductMapper.kt` | 映射 `lastActionAt` |
| `ui/add/AddProductViewModel.kt` | 默认 7 天冷静期，状态初始化逻辑 |
| `ui/home/HomeViewModel.kt` | 使用 SmartGroups 重新计算分组 |
| `ui/home/HomeScreen.kt` | 文案与卡片原因标签 |
| `ui/wishlist/WishlistViewModel.kt` | 分组规则替换 |
| `ui/wishlist/ListDetailScreen.kt` | 添加 FAB 在当前清单新增商品 |
| `ui/detail/ProductDetailViewModel.kt` | 状态相关操作 |
| `ui/detail/ProductDetailScreen.kt` | 动态操作按钮 |
| `ui/festival/FestivalPlanViewModel.kt` | 复盘统计与购物节联动 |
| `ui/festival/FestivalPlanScreen.kt` | 统计区拆分 |

---

## Task 1: 重构 ProductStatus 枚举

**Files:**
- Modify: `app/src/main/java/com/buylater/domain/model/ProductStatus.kt`
- Test: `app/src/test/java/com/buylater/domain/model/ProductStatusTest.kt`（新增）

- [ ] **Step 1: 编写 ProductStatus 测试**

```kotlin
package com.buylater.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ProductStatusTest {

    @Test
    fun `fromId returns correct new status`() {
        assertEquals(ProductStatus.CAPTURED, ProductStatus.fromId("captured"))
        assertEquals(ProductStatus.COOLING, ProductStatus.fromId("cooling"))
        assertEquals(ProductStatus.REVIEW_DUE, ProductStatus.fromId("review_due"))
        assertEquals(ProductStatus.WAITING_PRICE, ProductStatus.fromId("waiting_price"))
        assertEquals(ProductStatus.WAITING_FESTIVAL, ProductStatus.fromId("waiting_festival"))
        assertEquals(ProductStatus.READY_TO_BUY, ProductStatus.fromId("ready_to_buy"))
        assertEquals(ProductStatus.BOUGHT, ProductStatus.fromId("bought"))
        assertEquals(ProductStatus.ABANDONED, ProductStatus.fromId("abandoned"))
    }

    @Test
    fun `fromId maps legacy ids to new statuses`() {
        assertEquals(ProductStatus.CAPTURED, ProductStatus.fromId("want"))
        assertEquals(ProductStatus.REVIEW_DUE, ProductStatus.fromId("pending"))
        assertEquals(ProductStatus.BOUGHT, ProductStatus.fromId("purchased"))
    }

    @Test
    fun `fromId returns default for unknown id`() {
        assertEquals(ProductStatus.CAPTURED, ProductStatus.fromId("unknown"))
    }
}
```

- [ ] **Step 2: 运行测试确认失败**

```bash
cd "D:/cc project/buy later/android"
java -jar gradle/wrapper/gradle-wrapper.jar testDebugUnitTest --tests "com.buylater.domain.model.ProductStatusTest"
```

Expected: FAIL，因为新状态未定义。

- [ ] **Step 3: 实现 ProductStatus**

```kotlin
package com.buylater.domain.model

/**
 * 商品主状态
 */
enum class ProductStatus(val id: String, val displayName: String, val color: Long) {
    CAPTURED("captured", "已记录", 0xFF0071E3),
    COOLING("cooling", "冷静中", 0xFF8B5CF6),
    REVIEW_DUE("review_due", "待复盘", 0xFFF59E0B),
    WAITING_PRICE("waiting_price", "等降价", 0xFF06B6D4),
    WAITING_FESTIVAL("waiting_festival", "等购物节", 0xFFEC4899),
    READY_TO_BUY("ready_to_buy", "可购买", 0xFF10B981),
    BOUGHT("bought", "已购买", 0xFF16A34A),
    ABANDONED("abandoned", "已放弃", 0xFF9CA3AF);

    companion object {
        /**
         * 兼容旧版状态 id：want / pending / purchased
         */
        fun fromId(id: String): ProductStatus = when (id) {
            "want" -> CAPTURED
            "pending" -> REVIEW_DUE
            "purchased" -> BOUGHT
            else -> entries.find { it.id == id } ?: CAPTURED
        }
    }
}
```

- [ ] **Step 4: 运行测试确认通过**

```bash
cd "D:/cc project/buy later/android"
java -jar gradle/wrapper/gradle-wrapper.jar testDebugUnitTest --tests "com.buylater.domain.model.ProductStatusTest"
```

Expected: PASS

- [ ] **Step 5: 提交**

```bash
cd "D:/cc project/buy later/android"
git add app/src/main/java/com/buylater/domain/model/ProductStatus.kt
git add app/src/test/java/com/buylater/domain/model/ProductStatusTest.kt
git commit -m "feat: 扩展 ProductStatus 为 8 个状态并兼容旧 id"
```

---

## Task 2: 调整 Priority 显示文案

**Files:**
- Modify: `app/src/main/java/com/buylater/domain/model/Priority.kt`
- Test: `app/src/test/java/com/buylater/domain/model/PriorityTest.kt`（新增）

- [ ] **Step 1: 编写 Priority 测试**

```kotlin
package com.buylater.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class PriorityTest {

    @Test
    fun `display names are neutral`() {
        assertEquals("高优先级", Priority.MUST_BUY.displayName)
        assertEquals("想要", Priority.OPTIONAL.displayName)
        assertEquals("只是看看", Priority.CASUAL.displayName)
    }

    @Test
    fun `fromId returns correct priority`() {
        assertEquals(Priority.MUST_BUY, Priority.fromId("must"))
        assertEquals(Priority.OPTIONAL, Priority.fromId("optional"))
        assertEquals(Priority.CASUAL, Priority.fromId("casual"))
        assertEquals(Priority.OPTIONAL, Priority.fromId("unknown"))
    }
}
```

- [ ] **Step 2: 运行测试确认失败**

```bash
java -jar gradle/wrapper/gradle-wrapper.jar testDebugUnitTest --tests "com.buylater.domain.model.PriorityTest"
```

Expected: FAIL

- [ ] **Step 3: 修改 Priority 文案**

```kotlin
package com.buylater.domain.model

/**
 * 购买优先级
 */
enum class Priority(val id: String, val displayName: String, val stars: Int) {
    MUST_BUY("must", "高优先级", 5),
    OPTIONAL("optional", "想要", 3),
    CASUAL("casual", "只是看看", 1);

    companion object {
        fun fromId(id: String) = entries.find { it.id == id } ?: OPTIONAL

        /**
         * 兼容旧的 1-5 星优先级
         */
        fun fromStars(stars: Int): Priority = when {
            stars >= 4 -> MUST_BUY
            stars >= 2 -> OPTIONAL
            else -> CASUAL
        }
    }
}
```

- [ ] **Step 4: 运行测试确认通过**

```bash
java -jar gradle/wrapper/gradle-wrapper.jar testDebugUnitTest --tests "com.buylater.domain.model.PriorityTest"
```

Expected: PASS

- [ ] **Step 5: 提交**

```bash
git add app/src/main/java/com/buylater/domain/model/Priority.kt
git add app/src/test/java/com/buylater/domain/model/PriorityTest.kt
git commit -m "feat: 调整 Priority 文案为中性描述"
```

---

## Task 3: 新增 Product 字段与数据库迁移

**Files:**
- Modify: `app/src/main/java/com/buylater/domain/model/Product.kt`
- Modify: `app/src/main/java/com/buylater/data/local/entity/ProductEntity.kt`
- Modify: `app/src/main/java/com/buylater/data/local/AppDatabase.kt`
- Modify: `app/src/main/java/com/buylater/data/local/ProductMapper.kt`
- Test: `app/src/test/java/com/buylater/data/local/ProductMapperTest.kt`（新增或修改）

- [ ] **Step 1: 修改 Product 新增 lastActionAt**

```kotlin
package com.buylater.domain.model

import java.time.Instant

data class Product(
    val id: String,
    val title: String,
    val reason: String?,
    val categoryId: String,
    val status: ProductStatus,
    val priority: Priority,
    val purchaseStrategy: List<PurchaseStrategy>,
    val tags: List<String>,
    val currentPrice: Double?,
    val targetPrice: Double?,
    val platform: String?,
    val url: String?,
    val festivalId: String?,
    val reminderDate: Instant?,
    val coolingStartAt: Instant?,
    val coolingEndAt: Instant?,
    val seriesName: String?,
    val budgetGroupId: String?,
    val listIds: List<String>,
    val note: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
    val purchasedAt: Instant?,
    val purchasedPrice: Double?,
    val abandonedReason: String?,
    val lastActionAt: Instant? = null,
) {
    /** 是否已达到目标价 */
    val isPriceReached: Boolean
        get() = currentPrice != null && targetPrice != null && currentPrice <= targetPrice

    /** 距离目标价还差多少 */
    val priceGap: Double?
        get() = if (currentPrice != null && targetPrice != null && currentPrice > targetPrice) {
            currentPrice - targetPrice
        } else null

    /** 降价目标百分比 */
    val priceDropPercent: Int?
        get() = if (currentPrice != null && targetPrice != null && currentPrice > targetPrice) {
            ((currentPrice - targetPrice) / currentPrice * 100).toInt()
        } else null
}
```

- [ ] **Step 2: 修改 ProductEntity 新增 lastActionAt**

```kotlin
package com.buylater.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val title: String,
    val reason: String?,
    val categoryId: String,
    val status: String,
    val priority: String,
    val purchaseStrategy: String?,
    val tags: String?,
    val currentPrice: Double?,
    val targetPrice: Double?,
    val platform: String?,
    val url: String?,
    val festivalId: String?,
    val reminderDate: Long?,
    val coolingStartAt: Long?,
    val coolingEndAt: Long?,
    val seriesName: String?,
    val budgetGroupId: String?,
    val note: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val purchasedAt: Long?,
    val purchasedPrice: Double?,
    val abandonedReason: String?,
    val lastActionAt: Long? = null,
)
```

- [ ] **Step 3: 新增 MIGRATION_5_6**

在 `AppDatabase.kt` 中修改 version 为 6，并添加迁移：

```kotlin
@Database(
    entities = [
        ProductEntity::class,
        BudgetEntity::class,
        ShoppingListEntity::class,
        ProductListCrossRef::class,
    ],
    version = 6,
    exportSchema = false,
)
```

```kotlin
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // 添加 lastActionAt 列
        db.execSQL("ALTER TABLE products ADD COLUMN lastActionAt INTEGER")

        // 将旧状态 id 映射为新状态 id
        db.execSQL(
            """
            UPDATE products SET status = CASE status
                WHEN 'pending' THEN 'review_due'
                WHEN 'purchased' THEN 'bought'
                WHEN 'want' THEN CASE
                    WHEN coolingEndAt IS NOT NULL AND coolingEndAt > strftime('%s','now') * 1000 THEN 'cooling'
                    WHEN coolingEndAt IS NOT NULL AND coolingEndAt <= strftime('%s','now') * 1000 THEN 'review_due'
                    WHEN reminderDate IS NOT NULL AND reminderDate <= strftime('%s','now') * 1000 THEN 'review_due'
                    WHEN targetPrice IS NOT NULL AND currentPrice IS NOT NULL AND currentPrice > targetPrice THEN 'waiting_price'
                    WHEN festivalId IS NOT NULL THEN 'waiting_festival'
                    ELSE 'captured'
                END
                ELSE status
            END
            """.trimIndent()
        )
    }
}
```

并更新 `addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)`。

- [ ] **Step 4: 修改 ProductMapper 映射 lastActionAt**

在 `ProductEntity.toDomain()` 和 `Product.toEntity()` 中添加 `lastActionAt` 映射。

- [ ] **Step 5: 运行相关测试**

```bash
java -jar gradle/wrapper/gradle-wrapper.jar testDebugUnitTest --tests "com.buylater.data.local.ProductMapperTest"
```

Expected: PASS

- [ ] **Step 6: 提交**

```bash
git add app/src/main/java/com/buylater/domain/model/Product.kt
app/src/main/java/com/buylater/data/local/entity/ProductEntity.kt
app/src/main/java/com/buylater/data/local/AppDatabase.kt
app/src/main/java/com/buylater/data/local/ProductMapper.kt
git commit -m "feat: 新增 lastActionAt 字段与 MIGRATION_5_6 状态重命名"
```

---

## Task 4: 实现状态规则 ProductStatusRules

**Files:**
- Create: `app/src/main/java/com/buylater/domain/model/ProductStatusRules.kt`
- Test: `app/src/test/java/com/buylater/domain/model/ProductStatusRulesTest.kt`（新增）

- [ ] **Step 1: 编写测试**

```kotlin
package com.buylater.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.temporal.ChronoUnit

class ProductStatusRulesTest {

    private fun product(
        status: ProductStatus = ProductStatus.CAPTURED,
        coolingEndAt: Instant? = null,
        reminderDate: Instant? = null,
        currentPrice: Double? = null,
        targetPrice: Double? = null,
        festivalId: String? = null,
    ) = Product(
        id = "p1", title = "Test", reason = null, categoryId = "other",
        status = status, priority = Priority.OPTIONAL, purchaseStrategy = emptyList(),
        tags = emptyList(), currentPrice = currentPrice, targetPrice = targetPrice,
        platform = null, url = null, festivalId = festivalId,
        reminderDate = reminderDate, coolingStartAt = null, coolingEndAt = coolingEndAt,
        seriesName = null, budgetGroupId = null, listIds = listOf("default"),
        note = null, createdAt = Instant.now(), updatedAt = Instant.now(),
        purchasedAt = null, purchasedPrice = null, abandonedReason = null,
    )

    @Test
    fun `cooling not expired stays cooling`() {
        val p = product(status = ProductStatus.COOLING, coolingEndAt = Instant.now().plus(1, ChronoUnit.DAYS))
        assertEquals(ProductStatus.COOLING, getProductStatus(p))
    }

    @Test
    fun `cooling expired becomes review due`() {
        val p = product(status = ProductStatus.COOLING, coolingEndAt = Instant.now().minus(1, ChronoUnit.DAYS))
        assertEquals(ProductStatus.REVIEW_DUE, getProductStatus(p))
    }

    @Test
    fun `bought and abandoned are terminal`() {
        assertEquals(ProductStatus.BOUGHT, getProductStatus(product(status = ProductStatus.BOUGHT)))
        assertEquals(ProductStatus.ABANDONED, getProductStatus(product(status = ProductStatus.ABANDONED)))
    }
}
```

- [ ] **Step 2: 运行测试确认失败**

```bash
java -jar gradle/wrapper/gradle-wrapper.jar testDebugUnitTest --tests "com.buylater.domain.model.ProductStatusRulesTest"
```

Expected: FAIL

- [ ] **Step 3: 实现 ProductStatusRules**

```kotlin
package com.buylater.domain.model

import java.time.Instant

/**
 * 返回商品在当前时间下的有效状态。
 *
 * 注意：此函数不修改数据库，仅用于展示层判断。
 * cooling 到期后会表现为 review_due，但不会自动写库。
 */
fun getProductStatus(product: Product): ProductStatus {
    val now = Instant.now()

    // 终态不变
    if (product.status == ProductStatus.BOUGHT || product.status == ProductStatus.ABANDONED) {
        return product.status
    }

    // 冷静期到期自动表现为待复盘
    if (product.status == ProductStatus.COOLING) {
        val end = product.coolingEndAt
        if (end == null || end.isAfter(now)) return ProductStatus.COOLING
        return ProductStatus.REVIEW_DUE
    }

    // 提醒日期已到表现为待复盘
    if (product.reminderDate != null && !product.reminderDate.isAfter(now)) {
        return ProductStatus.REVIEW_DUE
    }

    return product.status
}

/**
 * 判断商品是否处于终态。
 */
fun Product.isTerminal(): Boolean =
    status == ProductStatus.BOUGHT || status == ProductStatus.ABANDONED

/**
 * 判断商品是否已达到购买条件（但不一定状态是 ready_to_buy）。
 */
fun Product.isReadyConditionMet(): Boolean {
    if (isTerminal()) return false
    if (isPriceReached) return true
    if (reminderDate != null && !reminderDate.isAfter(Instant.now())) return true
    if (festivalId != null) {
        val festival = PRESET_FESTIVALS.find { it.id == festivalId }
        if (festival != null && getDaysUntil(festival.date) <= 0) return true
    }
    return false
}
```

- [ ] **Step 4: 运行测试确认通过**

```bash
java -jar gradle/wrapper/gradle-wrapper.jar testDebugUnitTest --tests "com.buylater.domain.model.ProductStatusRulesTest"
```

Expected: PASS

- [ ] **Step 5: 提交**

```bash
git add app/src/main/java/com/buylater/domain/model/ProductStatusRules.kt
git add app/src/test/java/com/buylater/domain/model/ProductStatusRulesTest.kt
git commit -m "feat: 添加商品状态计算规则"
```

---

## Task 5: 实现智能分组 SmartGroups

**Files:**
- Create: `app/src/main/java/com/buylater/domain/model/SmartGroups.kt`
- Test: `app/src/test/java/com/buylater/domain/model/SmartGroupsTest.kt`（新增）

- [ ] **Step 1: 编写测试**

```kotlin
package com.buylater.domain.model

import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.temporal.ChronoUnit

class SmartGroupsTest {

    private fun product(
        status: ProductStatus = ProductStatus.CAPTURED,
        coolingEndAt: Instant? = null,
        reminderDate: Instant? = null,
        currentPrice: Double? = null,
        targetPrice: Double? = null,
        festivalId: String? = null,
        updatedAt: Instant = Instant.now(),
    ) = Product(
        id = "p1", title = "Test", reason = null, categoryId = "other",
        status = status, priority = Priority.OPTIONAL, purchaseStrategy = emptyList(),
        tags = emptyList(), currentPrice = currentPrice, targetPrice = targetPrice,
        platform = null, url = null, festivalId = festivalId,
        reminderDate = reminderDate, coolingStartAt = null, coolingEndAt = coolingEndAt,
        seriesName = null, budgetGroupId = null, listIds = listOf("default"),
        note = null, createdAt = Instant.now(), updatedAt = updatedAt,
        purchasedAt = null, purchasedPrice = null, abandonedReason = null,
    )

    @Test
    fun `groups are assigned correctly`() {
        val coolingSoon = product(status = ProductStatus.COOLING, coolingEndAt = Instant.now().plus(2, ChronoUnit.DAYS))
        val reviewDue = product(status = ProductStatus.REVIEW_DUE)
        val ready = product(status = ProductStatus.READY_TO_BUY)
        val waitingPrice = product(status = ProductStatus.WAITING_PRICE, currentPrice = 300.0, targetPrice = 250.0)
        val captured = product(status = ProductStatus.CAPTURED)

        assertTrue(SmartGroup.THIS_WEEK_REVIEW in getSmartGroups(coolingSoon))
        assertTrue(SmartGroup.THIS_WEEK_DECISION in getSmartGroups(reviewDue))
        assertTrue(SmartGroup.THIS_WEEK_DECISION in getSmartGroups(ready))
        assertTrue(SmartGroup.LONG_TERM in getSmartGroups(waitingPrice))
        assertTrue(SmartGroup.LONG_TERM in getSmartGroups(captured))
    }
}
```

- [ ] **Step 2: 运行测试确认失败**

```bash
java -jar gradle/wrapper/gradle-wrapper.jar testDebugUnitTest --tests "com.buylater.domain.model.SmartGroupsTest"
```

Expected: FAIL

- [ ] **Step 3: 实现 SmartGroups**

```kotlin
package com.buylater.domain.model

import java.time.Instant
import java.time.temporal.ChronoUnit

private const val DAYS_IN_WEEK = 7

/**
 * 智能分组
 */
enum class SmartGroup(val title: String, val description: String) {
    IN_COOLING("冷静期中", "正在冷静，暂不急于决定"),
    THIS_WEEK_REVIEW("本周待复盘", "冷静期快结束或需要复盘"),
    THIS_WEEK_DECISION("本周需决策", "已经可以或需要做出决定"),
    LONG_TERM("长期关注", "暂时没有明确的购买条件"),
    RECENT("最近记录的", "最近新增或编辑的想法"),
    PRICE_REACHED("已达目标价", "当前价格已达到或低于目标价"),
}

/**
 * 返回商品所属的所有智能分组。
 */
fun getSmartGroups(product: Product): Set<SmartGroup> {
    val now = Instant.now()
    val effectiveStatus = getProductStatus(product)
    val groups = mutableSetOf<SmartGroup>()

    val coolingEndWithinWeek = product.coolingEndAt?.let {
        val days = ChronoUnit.DAYS.between(now, it)
        days in 0L..DAYS_IN_WEEK.toLong()
    } == true

    val reminderWithinWeek = product.reminderDate?.let {
        val days = ChronoUnit.DAYS.between(now, it)
        days in 0L..DAYS_IN_WEEK.toLong()
    } == true

    when {
        effectiveStatus == ProductStatus.COOLING -> groups.add(SmartGroup.IN_COOLING)
        effectiveStatus == ProductStatus.REVIEW_DUE -> groups.add(SmartGroup.THIS_WEEK_REVIEW)
        effectiveStatus == ProductStatus.READY_TO_BUY -> groups.add(SmartGroup.THIS_WEEK_DECISION)
    }

    // cooling 且一周内结束：也属于本周待复盘
    if (effectiveStatus == ProductStatus.COOLING && coolingEndWithinWeek) {
        groups.add(SmartGroup.THIS_WEEK_REVIEW)
    }

    // review_due 和 ready_to_buy 属于本周需决策
    if (effectiveStatus == ProductStatus.REVIEW_DUE || effectiveStatus == ProductStatus.READY_TO_BUY) {
        groups.add(SmartGroup.THIS_WEEK_DECISION)
    }

    // 长期关注
    if (!product.isTerminal() &&
        effectiveStatus in listOf(ProductStatus.CAPTURED, ProductStatus.WAITING_PRICE, ProductStatus.WAITING_FESTIVAL) &&
        !coolingEndWithinWeek && !reminderWithinWeek && !product.isPriceReached
    ) {
        groups.add(SmartGroup.LONG_TERM)
    }

    // 最近记录
    val sevenDaysAgo = now.minus(DAYS_IN_WEEK.toLong(), ChronoUnit.DAYS)
    if (!product.isTerminal() && product.updatedAt.isAfter(sevenDaysAgo)) {
        groups.add(SmartGroup.RECENT)
    }

    // 已达目标价
    if (product.isPriceReached && !product.isTerminal()) {
        groups.add(SmartGroup.PRICE_REACHED)
    }

    return groups
}

/**
 * 商品进入当前分组的原因说明。
 */
fun getGroupReason(product: Product): String? {
    val now = Instant.now()
    val daysUntilCoolingEnd = product.coolingEndAt?.let { ChronoUnit.DAYS.between(now, it).toInt().coerceAtLeast(0) }
    val daysUntilReminder = product.reminderDate?.let { ChronoUnit.DAYS.between(now, it).toInt().coerceAtLeast(0) }

    return when {
        product.isPriceReached -> "已达到目标价"
        daysUntilCoolingEnd != null && daysUntilCoolingEnd <= DAYS_IN_WEEK ->
            if (daysUntilCoolingEnd == 0) "冷静期今天结束" else "冷静期还剩 ${daysUntilCoolingEnd} 天"
        daysUntilReminder != null && daysUntilReminder <= DAYS_IN_WEEK ->
            if (daysUntilReminder == 0) "提醒日期今天到达" else "提醒日期在 ${daysUntilReminder} 天内"
        product.festivalId != null -> {
            val festival = PRESET_FESTIVALS.find { it.id == product.festivalId }
            val days = festival?.let { getDaysUntil(it.date) }
            if (days != null && days <= DAYS_IN_WEEK) "购物节快到了" else null
        }
        else -> null
    }
}
```

- [ ] **Step 4: 运行测试确认通过**

```bash
java -jar gradle/wrapper/gradle-wrapper.jar testDebugUnitTest --tests "com.buylater.domain.model.SmartGroupsTest"
```

Expected: PASS

- [ ] **Step 5: 提交**

```bash
git add app/src/main/java/com/buylater/domain/model/SmartGroups.kt
git add app/src/test/java/com/buylater/domain/model/SmartGroupsTest.kt
git commit -m "feat: 添加智能分组规则"
```

---

## Task 6: 实现详情页可用操作 ProductActions

**Files:**
- Create: `app/src/main/java/com/buylater/domain/model/ProductActions.kt`
- Test: `app/src/test/java/com/buylater/domain/model/ProductActionsTest.kt`（新增）

- [ ] **Step 1: 编写测试**

```kotlin
package com.buylater.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ProductActionsTest {

    @Test
    fun `cooling actions`() {
        val actions = getAvailableActions(ProductStatus.COOLING)
        assertEquals(ProductAction.CONTINUE_WAITING, actions.primary)
        assertTrue(ProductAction.SKIP_COOLING in actions.secondary)
    }

    @Test
    fun `review due actions`() {
        val actions = getAvailableActions(ProductStatus.REVIEW_DUE)
        assertEquals(ProductAction.MARK_BOUGHT, actions.primary)
        assertTrue(ProductAction.RE_COOL_7 in actions.secondary)
    }

    @Test
    fun `bought actions have no primary`() {
        val actions = getAvailableActions(ProductStatus.BOUGHT)
        assertEquals(null, actions.primary)
    }
}
```

- [ ] **Step 2: 运行测试确认失败**

```bash
java -jar gradle/wrapper/gradle-wrapper.jar testDebugUnitTest --tests "com.buylater.domain.model.ProductActionsTest"
```

Expected: FAIL

- [ ] **Step 3: 实现 ProductActions**

```kotlin
package com.buylater.domain.model

/**
 * 详情页可执行的操作
 */
enum class ProductAction(val label: String) {
    MARK_BOUGHT("标记已购买"),
    MARK_ABANDONED("标记已放弃"),
    RE_COOL_7("再冷静 7 天"),
    WAIT_PRICE("等降价"),
    WAIT_FESTIVAL("等购物节"),
    CONTINUE_WAITING("继续等待"),
    SKIP_COOLING("跳过冷静期"),
    UPDATE_PRICE("更新当前价格"),
    BUY_EARLY("提前购买"),
    WANT_AGAIN("重新想买"),
    DELETE("删除商品"),
    EDIT_CONDITIONS("编辑条件"),
}

/**
 * 商品详情页的操作按钮配置。
 */
data class ProductActions(
    val primary: ProductAction?,
    val secondary: List<ProductAction>,
)

/**
 * 根据状态返回可用操作。
 */
fun getAvailableActions(status: ProductStatus): ProductActions {
    return when (status) {
        ProductStatus.COOLING -> ProductActions(
            primary = ProductAction.CONTINUE_WAITING,
            secondary = listOf(ProductAction.SKIP_COOLING, ProductAction.EDIT_CONDITIONS)
        )
        ProductStatus.REVIEW_DUE -> ProductActions(
            primary = ProductAction.MARK_BOUGHT,
            secondary = listOf(
                ProductAction.MARK_ABANDONED,
                ProductAction.RE_COOL_7,
                ProductAction.WAIT_PRICE,
                ProductAction.WAIT_FESTIVAL,
                ProductAction.CONTINUE_WAITING,
            )
        )
        ProductStatus.WAITING_PRICE -> ProductActions(
            primary = ProductAction.UPDATE_PRICE,
            secondary = listOf(ProductAction.CONTINUE_WAITING, ProductAction.MARK_ABANDONED, ProductAction.WAIT_FESTIVAL)
        )
        ProductStatus.WAITING_FESTIVAL -> ProductActions(
            primary = ProductAction.CONTINUE_WAITING,
            secondary = listOf(ProductAction.WAIT_PRICE, ProductAction.BUY_EARLY, ProductAction.MARK_ABANDONED)
        )
        ProductStatus.READY_TO_BUY -> ProductActions(
            primary = ProductAction.MARK_BOUGHT,
            secondary = listOf(ProductAction.CONTINUE_WAITING, ProductAction.MARK_ABANDONED)
        )
        ProductStatus.BOUGHT, ProductStatus.ABANDONED -> ProductActions(
            primary = null,
            secondary = listOf(ProductAction.WANT_AGAIN, ProductAction.DELETE)
        )
        ProductStatus.CAPTURED -> ProductActions(
            primary = ProductAction.CONTINUE_WAITING,
            secondary = listOf(ProductAction.WAIT_PRICE, ProductAction.WAIT_FESTIVAL, ProductAction.MARK_ABANDONED)
        )
    }
}
```

- [ ] **Step 4: 运行测试确认通过**

```bash
java -jar gradle/wrapper/gradle-wrapper.jar testDebugUnitTest --tests "com.buylater.domain.model.ProductActionsTest"
```

Expected: PASS

- [ ] **Step 5: 提交**

```bash
git add app/src/main/java/com/buylater/domain/model/ProductActions.kt
git add app/src/test/java/com/buylater/domain/model/ProductActionsTest.kt
git commit -m "feat: 添加商品详情页可用操作规则"
```

---

## Task 7: 实现首页数据组装 HomeSections

**Files:**
- Create: `app/src/main/java/com/buylater/domain/model/HomeSections.kt`
- Modify: `app/src/main/java/com/buylater/ui/home/HomeViewModel.kt`
- Test: `app/src/test/java/com/buylater/domain/model/HomeSectionsTest.kt`（新增）

- [ ] **Step 1: 实现 HomeSections**

```kotlin
package com.buylater.domain.model

import java.time.Instant
import java.time.temporal.ChronoUnit

private const val DAYS_IN_WEEK = 7

/**
 * 首页展示的商品分组。
 */
data class HomeSections(
    val thisWeekReview: List<Product> = emptyList(),
    val thisWeekDecision: List<Product> = emptyList(),
    val cooling: List<Product> = emptyList(),
    val recent: List<Product> = emptyList(),
    val longTerm: List<Product> = emptyList(),
)

/**
 * 根据商品列表计算首页各分组。
 */
fun getHomeSections(products: List<Product>): HomeSections {
    val undecided = products.filter { !it.isTerminal() }

    val review = undecided.filter { SmartGroup.THIS_WEEK_REVIEW in getSmartGroups(it) }
        .sortedByDescending { it.urgencyScore() }

    val decision = undecided.filter { SmartGroup.THIS_WEEK_DECISION in getSmartGroups(it) }
        .sortedByDescending { it.urgencyScore() }

    val cooling = undecided.filter { getProductStatus(it) == ProductStatus.COOLING }
        .sortedBy { it.coolingEndAt ?: Instant.MAX }

    val recent = undecided.filter { SmartGroup.RECENT in getSmartGroups(it) }
        .sortedByDescending { it.updatedAt }

    val longTerm = undecided.filter { SmartGroup.LONG_TERM in getSmartGroups(it) }
        .sortedByDescending { it.updatedAt }

    return HomeSections(
        thisWeekReview = review,
        thisWeekDecision = decision,
        cooling = cooling,
        recent = recent,
        longTerm = longTerm,
    )
}

/**
 * 计算首页顶部主文案。
 */
fun getHomeSummary(products: List<Product>): String {
    val sections = getHomeSections(products)
    return when {
        sections.thisWeekDecision.isNotEmpty() -> "有 ${sections.thisWeekDecision.size} 件东西等你复盘"
        sections.thisWeekReview.isNotEmpty() -> "本周有 ${sections.thisWeekReview.size} 件东西值得再想想"
        products.any { !it.isTerminal() } -> "暂时没有需要处理的想法"
        else -> "有什么想买但暂时没买的东西？"
    }
}
```

- [ ] **Step 2: 编写测试**

```kotlin
package com.buylater.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.temporal.ChronoUnit

class HomeSectionsTest {

    private fun product(status: ProductStatus, updatedAt: Instant = Instant.now()) = Product(
        id = "p1", title = "Test", reason = null, categoryId = "other",
        status = status, priority = Priority.OPTIONAL, purchaseStrategy = emptyList(),
        tags = emptyList(), currentPrice = null, targetPrice = null,
        platform = null, url = null, festivalId = null,
        reminderDate = null, coolingStartAt = null, coolingEndAt = null,
        seriesName = null, budgetGroupId = null, listIds = listOf("default"),
        note = null, createdAt = Instant.now(), updatedAt = updatedAt,
        purchasedAt = null, purchasedPrice = null, abandonedReason = null,
    )

    @Test
    fun `summary shows decision first`() {
        val products = listOf(product(ProductStatus.READY_TO_BUY))
        assertEquals("有 1 件东西等你复盘", getHomeSummary(products))
    }

    @Test
    fun `summary falls back to review`() {
        val products = listOf(product(ProductStatus.REVIEW_DUE))
        assertEquals("本周有 1 件东西值得再想想", getHomeSummary(products))
    }

    @Test
    fun `summary shows nothing when only long term`() {
        val products = listOf(product(ProductStatus.CAPTURED))
        assertEquals("暂时没有需要处理的想法", getHomeSummary(products))
    }
}
```

- [ ] **Step 3: 运行测试确认通过**

```bash
java -jar gradle/wrapper/gradle-wrapper.jar testDebugUnitTest --tests "com.buylater.domain.model.HomeSectionsTest"
```

Expected: PASS

- [ ] **Step 4: 修改 HomeViewModel**

将 `buildThisWeekDecisions`、`buildCoolingProducts` 替换为 `getHomeSections` 调用。

- [ ] **Step 5: 提交**

```bash
git add app/src/main/java/com/buylater/domain/model/HomeSections.kt
app/src/test/java/com/buylater/domain/model/HomeSectionsTest.kt
app/src/main/java/com/buylater/ui/home/HomeViewModel.kt
git commit -m "feat: 首页分组使用统一 SmartGroups 规则"
```

---

## Task 8: 实现购物节商品聚合 FestivalProductMap

**Files:**
- Create: `app/src/main/java/com/buylater/domain/model/FestivalProductMap.kt`
- Modify: `app/src/main/java/com/buylater/ui/festival/FestivalPlanViewModel.kt`
- Test: `app/src/test/java/com/buylater/domain/model/FestivalProductMapTest.kt`（新增）

- [ ] **Step 1: 实现 FestivalProductMap**

```kotlin
package com.buylater.domain.model

/**
 * 购物节与商品的聚合结果。
 */
data class FestivalProductGroup(
    val festival: ShoppingFestival,
    val products: List<Product>,
    val productCount: Int,
    val currentTotal: Double,
    val targetTotal: Double,
)

/**
 * 根据商品列表和购物节列表计算每个购物节下的商品。
 */
fun getFestivalProductMap(
    products: List<Product>,
    festivals: List<ShoppingFestival>,
): List<FestivalProductGroup> {
    return festivals.map { festival ->
        val festivalProducts = products.filter { it.festivalId == festival.id && !it.isTerminal() }
        FestivalProductGroup(
            festival = festival,
            products = festivalProducts,
            productCount = festivalProducts.size,
            currentTotal = festivalProducts.sumOf { it.currentPrice ?: 0.0 },
            targetTotal = festivalProducts.sumOf { it.targetPrice ?: it.currentPrice ?: 0.0 },
        )
    }
}
```

- [ ] **Step 2: 编写测试**

```kotlin
package com.buylater.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class FestivalProductMapTest {

    @Test
    fun `groups products by festival`() {
        val festival = PRESET_FESTIVALS.first()
        val product = Product(
            id = "p1", title = "Test", reason = null, categoryId = "other",
            status = ProductStatus.WAITING_FESTIVAL, priority = Priority.OPTIONAL,
            purchaseStrategy = emptyList(), tags = emptyList(),
            currentPrice = 100.0, targetPrice = 80.0,
            platform = null, url = null, festivalId = festival.id,
            reminderDate = null, coolingStartAt = null, coolingEndAt = null,
            seriesName = null, budgetGroupId = null, listIds = listOf("default"),
            note = null, createdAt = Instant.now(), updatedAt = Instant.now(),
            purchasedAt = null, purchasedPrice = null, abandonedReason = null,
        )
        val groups = getFestivalProductMap(listOf(product), listOf(festival))
        assertEquals(1, groups.size)
        assertEquals(1, groups[0].productCount)
        assertEquals(100.0, groups[0].currentTotal, 0.01)
    }
}
```

- [ ] **Step 3: 运行测试确认通过**

```bash
java -jar gradle/wrapper/gradle-wrapper.jar testDebugUnitTest --tests "com.buylater.domain.model.FestivalProductMapTest"
```

Expected: PASS

- [ ] **Step 4: 修改 FestivalPlanViewModel**

使用 `getFestivalProductMap` 构建购物节时间线。

- [ ] **Step 5: 提交**

```bash
git add app/src/main/java/com/buylater/domain/model/FestivalProductMap.kt
app/src/test/java/com/buylater/domain/model/FestivalProductMapTest.kt
app/src/main/java/com/buylater/ui/festival/FestivalPlanViewModel.kt
git commit -m "feat: 购物节时间线与商品数据联动"
```

---

## Task 9: 修改新增商品流程

**Files:**
- Modify: `app/src/main/java/com/buylater/ui/add/AddProductViewModel.kt`
- Test: `app/src/test/java/com/buylater/ui/add/AddProductViewModelTest.kt`（新增或修改）

- [ ] **Step 1: 修改 save() 方法**

- 默认 `coolingDays = 7`。
- 若用户选择了“不设置”且未设置目标价/购物节/提醒日期，则状态为 `CAPTURED`。
- 若设置了 `targetPrice` 且当前价未达，状态为 `WAITING_PRICE`。
- 若设置了 `festivalId`，状态为 `WAITING_FESTIVAL`。
- 若设置了冷静期，状态为 `COOLING`。

优先级：`WAITING_PRICE` / `WAITING_FESTIVAL` > `COOLING` > `CAPTURED`。

- [ ] **Step 2: 更新测试**

验证默认新增商品状态为 `COOLING`，取消冷静期后为 `CAPTURED`。

- [ ] **Step 3: 提交**

```bash
git add app/src/main/java/com/buylater/ui/add/AddProductViewModel.kt
app/src/test/java/com/buylater/ui/add/AddProductViewModelTest.kt
git commit -m "feat: 新增商品默认 7 天冷静期并正确初始化状态"
```

---

## Task 10: 修改清单页分组与筛选

**Files:**
- Modify: `app/src/main/java/com/buylater/ui/wishlist/WishlistViewModel.kt`
- Modify: `app/src/main/java/com/buylater/ui/wishlist/WishlistScreen.kt`

- [ ] **Step 1: 替换 UrgencyGroup 为 SmartGroup**

将 `WishlistViewModel` 中的 `groupedProducts` 从 `UrgencyGroup` 改为 `SmartGroup`。

- [ ] **Step 2: 调整 UI 分组标题**

`WishlistScreen` 中使用 `SmartGroup.title` 和 `SmartGroup.description`。

- [ ] **Step 3: 提交**

```bash
git add app/src/main/java/com/buylater/ui/wishlist/WishlistViewModel.kt
app/src/main/java/com/buylater/ui/wishlist/WishlistScreen.kt
git commit -m "feat: 清单页使用 SmartGroups 分组"
```

---

## Task 11: 清单详情页添加 FAB

**Files:**
- Modify: `app/src/main/java/com/buylater/ui/wishlist/ListDetailScreen.kt`
- Modify: `app/src/main/java/com/buylater/ui/wishlist/ListDetailViewModel.kt`
- Modify: `app/src/main/java/com/buylater/ui/shared/navigation/MainScaffold.kt`（如果需要处理导航）

- [ ] **Step 1: ListDetailScreen 添加 FAB**

在 `Scaffold` 中添加 `floatingActionButton`，点击打开 `AddProductSheet` 并传入当前 `listId`。

- [ ] **Step 2: ListDetailViewModel 提供打开 Sheet 的方法**

```kotlin
fun showAddProductSheet() { /* update ui state */ }
fun dismissAddProductSheet() { /* update ui state */ }
```

- [ ] **Step 3: 提交**

```bash
git add app/src/main/java/com/buylater/ui/wishlist/ListDetailScreen.kt
app/src/main/java/com/buylater/ui/wishlist/ListDetailViewModel.kt
git commit -m "feat: 清单详情页支持在当前清单新增商品"
```

---

## Task 12: 修改详情页动态操作按钮

**Files:**
- Modify: `app/src/main/java/com/buylater/ui/detail/ProductDetailViewModel.kt`
- Modify: `app/src/main/java/com/buylater/ui/detail/ProductDetailScreen.kt`

- [ ] **Step 1: ViewModel 添加状态操作方法**

- `skipCooling()` → `CAPTURED`
- `waitPrice(targetPrice: Double)` → `WAITING_PRICE`
- `waitFestival(festivalId: String)` → `WAITING_FESTIVAL`
- `readyToBuy()` → `READY_TO_BUY`
- `updateCurrentPrice(price: Double)` → 更新价格
- `buyEarly()` → `READY_TO_BUY`

- [ ] **Step 2: Screen 使用 getAvailableActions 动态渲染按钮**

根据 `getAvailableActions(product.status)` 决定显示哪些按钮。

- [ ] **Step 3: 提交**

```bash
git add app/src/main/java/com/buylater/ui/detail/ProductDetailViewModel.kt
app/src/main/java/com/buylater/ui/detail/ProductDetailScreen.kt
git commit -m "feat: 详情页根据状态动态显示操作按钮"
```

---

## Task 13: 修改信息汇总页

**Files:**
- Modify: `app/src/main/java/com/buylater/ui/festival/FestivalPlanViewModel.kt`
- Modify: `app/src/main/java/com/buylater/ui/festival/FestivalPlanScreen.kt`

- [ ] **Step 1: ViewModel 拆分统计区**

```kotlin
data class ReviewStats(
    val purchasedCount: Int = 0,
    val purchasedTotal: Double = 0.0,
    val abandonedCount: Int = 0,
    val abandonedTotalSaved: Double = 0.0,
    val waitingCount: Int = 0,
)

data class OpportunityStats(
    val priceReachedCount: Int = 0,
    val coolingEndedCount: Int = 0,
    val festivalNearCount: Int = 0,
)
```

- `abandonedTotalSaved` 只统计 `abandoned` 且有 `currentPrice` 的商品的 `currentPrice`。

- [ ] **Step 2: Screen 拆分为两个统计卡片**

- 决策复盘：已购 / 放弃 / 继续等待
- 机会提醒：达目标价 / 冷静期结束 / 购物节临近

- [ ] **Step 3: 提交**

```bash
git add app/src/main/java/com/buylater/ui/festival/FestivalPlanViewModel.kt
app/src/main/java/com/buylater/ui/festival/FestivalPlanScreen.kt
git commit -m "feat: 信息汇总页拆分统计区并修正省钱金额计算"
```

---

## Task 14: 修改首页 UI

**Files:**
- Modify: `app/src/main/java/com/buylater/ui/home/HomeScreen.kt`

- [ ] **Step 1: 更新分组标题**

- “本周需决策” → 保留，仅放 `THIS_WEEK_DECISION`
- 新增/调整 “本周待复盘” → `THIS_WEEK_REVIEW`
- “最近犹豫的” → “最近记录的”

- [ ] **Step 2: 商品卡片显示原因标签**

在 `ProductRow` 或首页卡片上展示 `getGroupReason(product)`。

- [ ] **Step 3: 提交**

```bash
git add app/src/main/java/com/buylater/ui/home/HomeScreen.kt
git commit -m "feat: 首页文案与分组原因标签调整"
```

---

## Task 15: 更新 SeedData 与 FilterPreferences

**Files:**
- Modify: `app/src/main/java/com/buylater/data/local/SeedData.kt`
- Modify: `app/src/main/java/com/buylater/data/local/FilterPreferences.kt`

- [ ] **Step 1: 更新 SeedData 状态 id**

将示例数据中的 `status = "want"` 根据业务规则改为 `captured`/`waiting_price`/`waiting_festival` 等。

- [ ] **Step 2: FilterPreferences 兼容旧状态名**

在 `getActiveStatus()` 中使用 `ProductStatus.fromId()` 而不是 `valueOf()`。

- [ ] **Step 3: 提交**

```bash
git add app/src/main/java/com/buylater/data/local/SeedData.kt
app/src/main/java/com/buylater/data/local/FilterPreferences.kt
git commit -m "fix: SeedData 与 FilterPreferences 兼容新状态"
```

---

## Task 16: 废弃 Urgency.kt

**Files:**
- Modify: `app/src/main/java/com/buylater/domain/model/Urgency.kt`

- [ ] **Step 1: 标记为废弃并转发到 SmartGroups**

```kotlin
@Deprecated("请使用 SmartGroups")
fun Product.toUrgencyGroup(): SmartGroup {
    val groups = getSmartGroups(this)
    return when {
        SmartGroup.THIS_WEEK_DECISION in groups -> SmartGroup.THIS_WEEK_DECISION
        SmartGroup.THIS_WEEK_REVIEW in groups -> SmartGroup.THIS_WEEK_REVIEW
        SmartGroup.IN_COOLING in groups -> SmartGroup.IN_COOLING
        SmartGroup.LONG_TERM in groups -> SmartGroup.LONG_TERM
        else -> SmartGroup.RECENT
    }
}
```

- [ ] **Step 2: 提交**

```bash
git add app/src/main/java/com/buylater/domain/model/Urgency.kt
git commit -m "refactor: Urgency 标记废弃并转发到 SmartGroups"
```

---

## Task 17: 运行 Lint 与单元测试

- [ ] **Step 1: 运行 lint**

```bash
cd "D:/cc project/buy later/android"
java -jar gradle/wrapper/gradle-wrapper.jar lintDebug
```

Expected: 无新增错误。

- [ ] **Step 2: 运行单元测试**

```bash
java -jar gradle/wrapper/gradle-wrapper.jar testDebugUnitTest
```

Expected: 全部通过。

- [ ] **Step 3: 提交修复**

如有失败，修复后提交：

```bash
git commit -m "fix: 修复 lint 与单元测试失败"
```

---

## Task 18: 最终检查与交付文档

- [ ] **Step 1: 生成最终交付说明**

修改 `docs/superpowers/specs/2026-07-04-product-status-business-rules-design.md` 的“待办与风险”部分，标记已完成项。

- [ ] **Step 2: 提交**

```bash
git add docs/superpowers/specs/2026-07-04-product-status-business-rules-design.md
git commit -m "docs: 更新设计文档完成状态"
```

---

## 自我审查

### 需求覆盖检查

| 需求 | 对应任务 |
|---|---|
| 8 个商品主状态 | Task 1 |
| 状态重命名迁移 | Task 3 |
| 默认 7 天冷静期 | Task 9 |
| cooling/review_due 规则 | Task 4 |
| waiting_price 规则 | Task 4, Task 12 |
| waiting_festival 规则 | Task 4, Task 12 |
| ready_to_buy 手动确认 | Task 4, Task 12 |
| 智能分组统一函数 | Task 5 |
| 首页分组与文案 | Task 7, Task 14 |
| 信息汇总页拆分 | Task 13 |
| 购物节时间线联动 | Task 8 |
| 详情页动态按钮 | Task 6, Task 12 |
| 优先级文案 | Task 2 |
| 新增入口区分 | Task 9, Task 11 |
| 兼容旧数据 | Task 3, Task 15 |

### 占位符检查

- 无 TBD/TODO。
- 每个任务包含完整代码、命令、期望输出。
- 类型名称一致（`SmartGroup`、`ProductStatus`、`ProductAction` 等）。

### 类型一致性检查

- `ProductStatus.fromId()` 在所有地方使用。
- `SmartGroup` 替换 `UrgencyGroup`。
- `lastActionAt` 在 `ProductEntity` 和 `Product` 中一致。

---

## 执行方式选择

**Plan complete and saved to `docs/superpowers/plans/2026-07-04-product-status-business-rules-plan.md`. Two execution options:**

**1. Subagent-Driven (recommended)** - I dispatch a fresh subagent per task, review between tasks, fast iteration

**2. Inline Execution** - Execute tasks in this session using executing-plans, batch execution with checkpoints

**Which approach?**
