package com.buylater.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ShoppingFestivalTest {

    private fun festivalById(festivals: List<ShoppingFestival>, id: String): ShoppingFestival =
        festivals.first { it.id == id }

    // region getUpcomingPresetFestivals 滚年测试

    @Test
    fun `festival not yet passed this year uses this year`() {
        val today = LocalDate.of(2026, 7, 4)
        val festivals = getUpcomingPresetFestivals(today)
        assertEquals("2026-11-11", festivalById(festivals, "double11").date)
        assertEquals("2026-12-12", festivalById(festivals, "double12").date)
        assertEquals("2026-09-01", festivalById(festivals, "back-school").date)
        assertEquals("2026-12-22", festivalById(festivals, "steam-winter").date)
    }

    @Test
    fun `festival already passed this year rolls to next year`() {
        val today = LocalDate.of(2026, 7, 4)
        val festivals = getUpcomingPresetFestivals(today)
        assertEquals("2027-06-18", festivalById(festivals, "618").date)
        assertEquals("2027-06-25", festivalById(festivals, "steam-summer").date)
    }

    @Test
    fun `festival today stays today`() {
        val today = LocalDate.of(2026, 6, 18)
        val festivals = getUpcomingPresetFestivals(today)
        assertEquals("2026-06-18", festivalById(festivals, "618").date)
    }

    @Test
    fun `new-year festival in early January is days away this year`() {
        val today = LocalDate.of(2026, 1, 5)
        val festivals = getUpcomingPresetFestivals(today)
        assertEquals("2026-01-10", festivalById(festivals, "new-year").date)
    }

    @Test
    fun `new-year festival in December rolls to next January`() {
        val today = LocalDate.of(2026, 12, 25)
        val festivals = getUpcomingPresetFestivals(today)
        assertEquals("2027-01-10", festivalById(festivals, "new-year").date)
    }

    @Test
    fun `all upcoming festivals are never in the past`() {
        val today = LocalDate.of(2026, 7, 4)
        val festivals = getUpcomingPresetFestivals(today)
        assertTrue(festivals.all { !LocalDate.parse(it.date).isBefore(today) })
    }

    // endregion

    // region getDaysUntil

    @Test
    fun `getDaysUntil future date returns positive days`() {
        val now = LocalDate.of(2026, 7, 4)
        assertEquals(5, getDaysUntil("2026-07-09", now))
    }

    @Test
    fun `getDaysUntil today returns zero`() {
        val now = LocalDate.of(2026, 7, 4)
        assertEquals(0, getDaysUntil("2026-07-04", now))
    }

    @Test
    fun `getDaysUntil past date returns negative days`() {
        val now = LocalDate.of(2026, 7, 4)
        assertEquals(-3, getDaysUntil("2026-07-01", now))
    }

    // endregion
}
