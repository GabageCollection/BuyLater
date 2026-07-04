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
    fun `未知 id 返回默认 CAPTURED`() {
        assertEquals(ProductStatus.CAPTURED, ProductStatus.fromId("unknown"))
        assertEquals(ProductStatus.CAPTURED, ProductStatus.fromId(""))
        assertEquals(ProductStatus.CAPTURED, ProductStatus.fromId("invalid"))
    }
}
