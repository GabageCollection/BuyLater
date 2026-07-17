package com.buylater.data.repository

import com.buylater.data.local.FestivalDateStore
import com.buylater.domain.model.ShoppingFestival
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FestivalRepositoryTest {

    private val store = mockk<FestivalDateStore>(relaxed = true)
    private val repository = FestivalRepositoryImpl(store)

    @Test
    fun `loadPresetFestivals 返回内置加自定义购物节`() {
        every { store.getCustomDate(any()) } returns null
        every { store.getCustomFestivals() } returns listOf(
            ShoppingFestival("custom", "自定义", "2026-12-01", 0xFF000000)
        )

        val festivals = repository.loadPresetFestivals()
        assert(festivals.any { it.id == "double11" })
        assert(festivals.any { it.id == "custom" })
    }

    @Test
    fun `软删除的内置购物节不出现在列表中`() {
        every { store.getDeletedPresetIds() } returns setOf("double11")
        every { store.getCustomDate(any()) } returns null
        every { store.getCustomFestivals() } returns emptyList()

        val festivals = repository.loadPresetFestivals()
        assert(festivals.none { it.id == "double11" })
        assert(festivals.any { it.id == "618" })
    }

    @Test
    fun `删除自定义购物节时从列表移除`() {
        repository.deleteFestival("custom_123")

        verify { store.removeCustomFestival("custom_123") }
        verify(exactly = 0) { store.markPresetDeleted(any()) }
    }

    @Test
    fun `删除内置购物节时做软删除标记`() {
        repository.deleteFestival("double11")

        verify { store.markPresetDeleted("double11") }
        verify(exactly = 0) { store.removeCustomFestival(any()) }
    }

    @Test
    fun `自定义日期优先于预设日期`() {
        every { store.getDeletedPresetIds() } returns emptySet()
        every { store.getCustomFestivals() } returns emptyList()
        every { store.getCustomDate(any()) } returns null
        every { store.getCustomDate("618") } returns "2027-01-01"

        val festivals = repository.loadPresetFestivals()
        assertEquals("2027-01-01", festivals.first { it.id == "618" }.date)
    }

    @Test
    fun `修改内置购物节日期写自定义日期覆盖`() {
        repository.updateFestivalDate("618", "2027-06-18")

        verify { store.setCustomDate("618", "2027-06-18") }
        verify(exactly = 0) { store.updateCustomFestivalDate(any(), any()) }
    }

    @Test
    fun `修改自定义购物节日期改自身日期`() {
        repository.updateFestivalDate("custom_123", "2027-01-01")

        verify { store.updateCustomFestivalDate("custom_123", "2027-01-01") }
        verify(exactly = 0) { store.setCustomDate(any(), any()) }
    }
}
