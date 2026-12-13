package com.buylater.data.repository

import com.buylater.data.local.entity.ProductEntity
import com.buylater.domain.model.Priority
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.PurchaseIntent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class ProductMapperTest {

    private val baseEntity = ProductEntity(
        id = "test-001",
        title = "测试商品",
        intent = "need",
        reason = "测试原因",
        categoryId = "game_cart",
        status = "captured",
        priority = "must",
        tags = "[\"标签1\",\"标签2\"]",
        currentPrice = 199.0,
        targetPrice = 99.0,
        platform = "Steam",
        url = "https://example.com",
        festivalId = "summer_sale",
        festivalDate = "2026-06-25",
        reminderDate = 1700000000000,
        coolingStartAt = 1700000000000,
        coolingEndAt = 1700100000000,
        seriesName = "系列A",
        note = "备注",
        createdAt = 1699900000000,
        updatedAt = 1699950000000,
        purchasedAt = 1700200000000,
        purchasedPrice = 89.0,
        abandonedReason = null,
    )

    @Test
    fun `toDomain 映射所有字段正确`() {
        val domain = baseEntity.toDomain()

        assertEquals("test-001", domain.id)
        assertEquals("测试商品", domain.title)
        assertEquals(PurchaseIntent.NEED, domain.intent)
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
        assertEquals("2026-06-25", domain.festivalDate)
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
    fun `toEntity 映射所有字段正确`() {
        val domain = baseEntity.toDomain()
        val entity = domain.toEntity()

        assertEquals(baseEntity, entity)
    }

    @Test
    fun `未知 intent 回落为 WANT`() {
        val domain = baseEntity.copy(intent = "unknown").toDomain()
        assertEquals(PurchaseIntent.WANT, domain.intent)
    }
}
