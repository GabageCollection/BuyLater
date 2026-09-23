package com.buylater.core.notification

import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.ShoppingFestival
import com.buylater.testing.product
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * 提醒窗口判定（纯函数）。
 * 之前这些逻辑内联在 ReminderWorker 里、直接调用 Instant.now()，无法测试；
 * 抽出来之后可以覆盖三类窗口的边界值。
 */
class ReminderRulesTest {

    // 固定"现在"为本地时间 2026-07-04 12:00，避免日界/时区导致的偶发失败
    private val now: Instant = LocalDate.of(2026, 7, 4)
        .atTime(12, 0)
        .atZone(ZoneId.systemDefault())
        .toInstant()

    private fun daysFromNow(days: Long): Instant = now.plus(days, ChronoUnit.DAYS)

    private val double11 = ShoppingFestival("double11", "双11", "2026-11-11", 0xFFF59E0B)

    // ---- 购物节临近：未来 1~3 天 ----

    @Test
    fun `购物节在 1 到 3 天内提醒`() {
        val inTwoDays = ShoppingFestival("f", "节", LocalDate.of(2026, 7, 6).toString(), 0)
        assertTrue(ReminderRules.isFestivalApproaching(product(festivalId = "f"), listOf(inTwoDays), now))
    }

    @Test
    fun `购物节就是今天不提醒`() {
        val todayFestival = ShoppingFestival("f", "节", "2026-07-04", 0)
        assertFalse(ReminderRules.isFestivalApproaching(product(festivalId = "f"), listOf(todayFestival), now))
    }

    @Test
    fun `购物节在 4 天后不提醒`() {
        val inFourDays = ShoppingFestival("f", "节", "2026-07-08", 0)
        assertFalse(ReminderRules.isFestivalApproaching(product(festivalId = "f"), listOf(inFourDays), now))
    }

    @Test
    fun `未绑定购物节或节日不存在时不提醒`() {
        assertFalse(ReminderRules.isFestivalApproaching(product(festivalId = null), listOf(double11), now))
        assertFalse(ReminderRules.isFestivalApproaching(product(festivalId = "missing"), listOf(double11), now))
    }

    // ---- 冷静期结束：已到期且不超过 3 天 ----

    @Test
    fun `冷静期刚结束会提醒`() {
        val p = product(status = ProductStatus.COOLING, coolingEndAt = daysFromNow(-1))
        assertTrue(ReminderRules.isCoolingEndDue(p, now))
    }

    @Test
    fun `待复盘状态且冷静期刚结束也会提醒`() {
        val p = product(status = ProductStatus.REVIEW_DUE, coolingEndAt = daysFromNow(-2))
        assertTrue(ReminderRules.isCoolingEndDue(p, now))
    }

    @Test
    fun `冷静期结束超过 3 天不再补提醒`() {
        val p = product(status = ProductStatus.COOLING, coolingEndAt = daysFromNow(-4))
        assertFalse(ReminderRules.isCoolingEndDue(p, now))
    }

    @Test
    fun `冷静期未结束或没有冷静期不提醒`() {
        assertFalse(ReminderRules.isCoolingEndDue(product(status = ProductStatus.COOLING, coolingEndAt = daysFromNow(1)), now))
        assertFalse(ReminderRules.isCoolingEndDue(product(status = ProductStatus.COOLING, coolingEndAt = null), now))
    }

    @Test
    fun `非冷静相关状态不因冷静期到期而提醒`() {
        val p = product(status = ProductStatus.CAPTURED, coolingEndAt = daysFromNow(-1))
        assertFalse(ReminderRules.isCoolingEndDue(p, now))
    }

    // ---- 提醒日期：今天起 0~3 天内 ----

    @Test
    fun `提醒日期在 0 到 3 天内提醒`() {
        assertTrue(ReminderRules.isReminderDateDue(product(reminderDate = daysFromNow(0)), now))
        assertTrue(ReminderRules.isReminderDateDue(product(reminderDate = daysFromNow(-3)), now))
    }

    @Test
    fun `提醒日期在 4 天前或未来都不提醒`() {
        assertFalse(ReminderRules.isReminderDateDue(product(reminderDate = daysFromNow(-4)), now))
        assertFalse(ReminderRules.isReminderDateDue(product(reminderDate = daysFromNow(1)), now))
        assertFalse(ReminderRules.isReminderDateDue(product(reminderDate = null), now))
    }
}
