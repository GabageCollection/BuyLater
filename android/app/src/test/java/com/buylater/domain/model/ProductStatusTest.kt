package com.buylater.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ProductStatusTest {

    @Test
    fun `新状态 id 解析正确`() {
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
    fun `旧状态 id 映射正确`() {
        assertEquals(ProductStatus.CAPTURED, ProductStatus.fromId("want"))
        assertEquals(ProductStatus.REVIEW_DUE, ProductStatus.fromId("pending"))
        assertEquals(ProductStatus.BOUGHT, ProductStatus.fromId("purchased"))
    }

    @Test
    fun `fromIdOrNull 不认识的 id 返回 null`() {
        assertEquals(null, ProductStatus.fromIdOrNull("unknown"))
        assertEquals(ProductStatus.CAPTURED, ProductStatus.fromIdOrNull("want"))
    }

    @Test
    fun `fromId 不认识的 id 回退 CAPTURED`() {
        assertEquals(ProductStatus.CAPTURED, ProductStatus.fromId("unknown"))
    }

    @Test
    fun `simpleDisplayName 三档映射正确`() {
        assertEquals("记录中", ProductStatus.CAPTURED.simpleDisplayName)
        assertEquals("等待中", ProductStatus.COOLING.simpleDisplayName)
        assertEquals("等待中", ProductStatus.WAITING_PRICE.simpleDisplayName)
        assertEquals("等待中", ProductStatus.WAITING_FESTIVAL.simpleDisplayName)
        assertEquals("该做决定了", ProductStatus.REVIEW_DUE.simpleDisplayName)
        assertEquals("该做决定了", ProductStatus.READY_TO_BUY.simpleDisplayName)
        assertEquals("已购买", ProductStatus.BOUGHT.simpleDisplayName)
        assertEquals("已放弃", ProductStatus.ABANDONED.simpleDisplayName)
    }
}
