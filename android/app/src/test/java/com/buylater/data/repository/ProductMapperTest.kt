package com.buylater.data.repository

import com.buylater.data.local.entity.ProductEntity
import com.buylater.domain.model.Priority
import com.buylater.domain.model.ProductStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class ProductMapperTest {

    private val baseEntity = ProductEntity(
        id = "test-001",
        title = "测试商品",
        reason = "测试原因",
        categoryId = "game_cart",
        status = "captured",
        priority = "must",
        purchaseStrategy = "[\"wait_price\"]",
        tags = "[\"标签1\",\"标签2\"]",
        currentPrice = 199.0,
        targetPrice = 99.0,
        platform = "Steam",
        url = "https://example.com",
        festivalId = "summer_sale",
        reminderDate = 1700000000000,
        coolingStartAt = 1700000000000,
        coolingEndAt = 1700100000000,
        seriesName = "系列A",
        budgetGroupId = "group1",
        note = "备注",
        createdAt = 1699900000000,
        updatedAt = 1699950000000,
        purchasedAt = 1700200000000,
        purchasedPrice = 89.0,
        abandonedReason = null,
        lastActionAt = 1700300000000,
    )

    @Test
    fun `toDomain 映射所有字段正确`() {
        val domain = baseEntity.toDomain()

        assertEquals("test-001", domain.id)
        assertEquals("测试商品", domain.title)
        assertEquals("测试原因", domain.reason)
        assertEquals("game_cart", domain.categoryId)
        assertEquals(ProductStatus.CAPTURED, domain.status)
        assertEquals(Priority.MUST_BUY, domain.priority)
        assertEquals(listOf("标签1", "标签2"), domain.tags)
        assertEquals(199.0, domain.currentPrice ?: 0.0, 0.001)
        assertEquals(99.0, domain.targetPrice ?: 0.0, 0.001)
        assertEquals("Steam", domain.platform)
        assertEquals("https://example.com", domain.url)
        assertEquals("summer_sale", domain.festivalId)
        assertEquals(Instant.ofEpochMilli(1700000000000), domain.reminderDate)
        assertEquals(Instant.ofEpochMilli(1700000000000), domain.coolingStartAt)
        assertEquals(Instant.ofEpochMilli(1700100000000), domain.coolingEndAt)
        assertEquals("系列A", domain.seriesName)
        assertEquals("备注", domain.note)
        assertEquals(Instant.ofEpochMilli(1699900000000), domain.createdAt)
        assertEquals(Instant.ofEpochMilli(1699950000000), domain.updatedAt)
        assertEquals(Instant.ofEpochMilli(1700200000000), domain.purchasedAt)
        assertEquals(89.0, domain.purchasedPrice ?: 0.0, 0.001)
        assertNull(domain.abandonedReason)
    }

    @Test
    fun `toDomain 不受实体 lastActionAt 列影响`() {
        val entity = baseEntity.copy(lastActionAt = null)
        val domain = entity.toDomain()

        assertEquals("test-001", domain.id)
    }

    @Test
    fun `toEntity 映射所有字段正确`() {
        val domain = baseEntity.toDomain()
        val entity = domain.toEntity()

        assertEquals(baseEntity.id, entity.id)
        assertEquals(baseEntity.title, entity.title)
        assertEquals(baseEntity.reason, entity.reason)
        assertEquals(baseEntity.categoryId, entity.categoryId)
        assertEquals(baseEntity.status, entity.status)
        assertEquals(baseEntity.priority, entity.priority)
        // purchaseStrategy 列保留（schema 兼容），但领域层已移除该派生字段，写出恒为 null
        assertNull(entity.purchaseStrategy)
        assertEquals(baseEntity.tags, entity.tags)
        assertEquals(baseEntity.currentPrice ?: 0.0, entity.currentPrice ?: 0.0, 0.001)
        assertEquals(baseEntity.targetPrice ?: 0.0, entity.targetPrice ?: 0.0, 0.001)
        assertEquals(baseEntity.platform, entity.platform)
        assertEquals(baseEntity.url, entity.url)
        assertEquals(baseEntity.festivalId, entity.festivalId)
        assertEquals(baseEntity.reminderDate, entity.reminderDate)
        assertEquals(baseEntity.coolingStartAt, entity.coolingStartAt)
        assertEquals(baseEntity.coolingEndAt, entity.coolingEndAt)
        assertEquals(baseEntity.seriesName, entity.seriesName)
        // budgetGroupId 列保留（schema 兼容），领域层已移除，写出恒为 null
        assertNull(entity.budgetGroupId)
        assertEquals(baseEntity.note, entity.note)
        assertEquals(baseEntity.createdAt, entity.createdAt)
        assertEquals(baseEntity.updatedAt, entity.updatedAt)
        assertEquals(baseEntity.purchasedAt, entity.purchasedAt)
        assertEquals(baseEntity.purchasedPrice ?: 0.0, entity.purchasedPrice ?: 0.0, 0.001)
        assertEquals(baseEntity.abandonedReason, entity.abandonedReason)
        // lastActionAt 列保留（schema/备份兼容），领域层不再读，toEntity 写出恒定值 createdAt
        assertEquals(baseEntity.createdAt, entity.lastActionAt)
    }

    @Test
    fun `toEntity 写恒定值 createdAt 与实体 lastActionAt 无关`() {
        val domain = baseEntity.copy(lastActionAt = null).toDomain()
        val entity = domain.toEntity()

        assertEquals(baseEntity.createdAt, entity.lastActionAt)
    }

    @Test
    fun `双向映射 lastActionAt 回落为 createdAt`() {
        val original = baseEntity.copy(lastActionAt = 1700300000000)
        val domain = original.toDomain()
        val backToEntity = domain.toEntity()

        assertEquals(original.createdAt, backToEntity.lastActionAt)
    }

    @Test
    fun `构造 Product 不崩溃`() {
        val product = baseEntity.toDomain()
        assertEquals("test-001", product.id)
    }
}
