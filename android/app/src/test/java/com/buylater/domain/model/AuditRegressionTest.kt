package com.buylater.domain.model

import com.buylater.core.util.*
import com.buylater.data.backup.*
import com.buylater.domain.usecase.ExecuteProductActionUseCase
import com.buylater.testing.product
import com.buylater.testing.festival
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class AuditRegressionTest {
    private val now = Instant.parse("2026-10-16T12:00:00Z")

    @Test fun `显式再冷静优先于价格提醒日和节日条件`() {
        val original = product(currentPrice = 90.0, targetPrice = 100.0,
            reminderDate = now.minusSeconds(86400), festivalId = "custom_f", status = ProductStatus.READY_TO_BUY)
        val festivals = listOf(festival(id = "custom_f", date = "2026-10-15"))
        val cooled = ExecuteProductActionUseCase()(original, ProductAction.CoolAgain, now)
        assertEquals(ProductStatus.COOLING, getProductStatus(cooled, now, festivals))
        assertEquals(ProductStatus.COOLING, computePersistentStatus(cooled, now, festivals))
        assertEquals(ProductStatus.REVIEW_DUE, getProductStatus(cooled, now.plusSeconds(7 * 86400), festivals))
        assertEquals(100.0, cooled.targetPrice!!, 0.001)
    }
    @Test fun `修改预设日期不会被原始月日覆盖`() {
        val p = product(createdAt = Instant.parse("2026-05-01T00:00:00Z"), festivalId = "618")
        assertEquals(ProductStatus.WAITING_FESTIVAL, getProductStatus(p, now,
            listOf(festival(id = "618", date = "2026-11-20")) ))
    }
    @Test fun `删除的节日不能触发决策`() {
        val p = product(festivalId = "618", festivalDate = "2026-06-18")
        assertEquals(ProductStatus.CAPTURED, getProductStatus(p, now, emptyList()))
    }
    @Test fun `老商品新绑定未来发生日期不会立即到期`() {
        val p = product(festivalId = "618", festivalDate = "2027-06-18")
        assertEquals(ProductStatus.WAITING_FESTIVAL, getProductStatus(p, now,
            listOf(festival(id = "618", date = "2027-06-18"))))
    }
    @Test fun `已绑定发生日期在滚年后仍然有效`() {
        val p = product(festivalId = "618", festivalDate = "2026-06-18")
        assertEquals(ProductStatus.READY_TO_BUY, getProductStatus(p, now,
            listOf(festival(id = "618", date = "2027-06-18"))))
    }
    @Test fun `显示与持久状态在全部状态下保持一致`() {
        ProductStatus.entries.forEach { status ->
            val p = product(status = status, currentPrice = 90.0, targetPrice = 100.0,
                coolingEndAt = now.plusSeconds(86400))
            assertEquals(computePersistentStatus(p, now, emptyList()), getProductStatus(p, now, emptyList()))
        }
    }
    @Test fun `小额价格不再四舍五入到元`() {
        assertEquals("¥0.49", formatPrice(0.49))
        assertEquals("¥99.99", formatPrice(99.99))
        assertEquals("¥100", formatPrice(100.0))
    }
    @Test fun `极端金额无法通过输入校验`() {
        assertNull(validatePriceInput("9".repeat(400)))
        assertNull(validatePriceInput("1000000000"))
        assertNotNull(validatePriceInput("999999999.99"))
    }
    @Test fun `预算使用目标价且将未知价独立统计`() {
        val summary = summarizeBudget(listOf(product(targetPrice = 300.0, currentPrice = 500.0),
            product(id = "unknown"), product(id = "bought", status = ProductStatus.BOUGHT, currentPrice = 900.0)), 200.0)
        assertEquals(300.0, summary.planned, 0.001)
        assertEquals(1, summary.unknownCount)
        assertEquals(100.0, summary.overBy, 0.001)
    }
    @Test fun `零预算不产生不可用百分比`() {
        assertEquals(0, summarizeBudget(emptyList(), 0.0).percentage)
        assertEquals(100, summarizeBudget(listOf(product(targetPrice = 0.49)), 0.0).percentage)
    }
    @Test fun `商品链接仅允许没有凭据的完整网页地址`() {
        assertTrue(isValidProductLink("https://example.com/item?q=1"))
        for (value in listOf("javascript:alert(1)", "file:///tmp/a", "https://", "https://user:pass@example.com")) {
            assertFalse(value, isValidProductLink(value))
        }
    }
    @Test fun `无关JSON与不完整对象不能作为空备份`() {
        for (text in listOf("{}", "{\"unrelated\":true}", "{\"version\":1}", "{\"products\":[]}")) {
            assertThrows(BackupFormatException::class.java) { BackupSerializer.fromJson(text) }
        }
    }
    @Test fun `带标识的真实空备份仍能往返`() {
        val empty = BackupData(emptyList(), emptyList(), emptyList())
        assertEquals(empty, BackupSerializer.fromJson(BackupSerializer.toJson(empty)))
    }
    @Test fun `新状态与具体节日日期可以备份往返`() {
        val data = BackupData(listOf(com.buylater.testing.productEntity(status = "waiting_date", festivalDate = "2027-06-18")), emptyList(), emptyList())
        assertEquals(data, BackupSerializer.fromJson(BackupSerializer.toJson(data)))
    }
    @Test fun `路由参数编码转义斜杠问号井号与空格`() {
        assertEquals("detail/a%2Fb%3Fc%23d%20e", com.buylater.ui.shared.navigation.Screen.ProductDetail.createRoute("a/b?c#d e"))
        assertEquals("listDetail/l%2F1", com.buylater.ui.shared.navigation.Screen.ListDetail.createRoute("l/1"))
    }
    @Test fun `relativeTime 支持注入固定时间`() {
        val base = Instant.parse("2026-10-16T12:00:00Z")
        assertEquals("刚刚", relativeTime(base.minusSeconds(30), base))
        assertEquals("15分钟前", relativeTime(base.minusSeconds(900), base))
    }
}
