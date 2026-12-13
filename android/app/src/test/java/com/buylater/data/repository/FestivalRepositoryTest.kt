package com.buylater.data.repository

import com.buylater.data.local.FestivalDateStore
import com.buylater.domain.model.ShoppingFestival
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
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
    fun `自定义日期优先于预设日期`() {
        every { store.getDeletedPresetIds() } returns emptySet()
        every { store.getCustomFestivals() } returns emptyList()
        every { store.getCustomDate(any()) } returns null
        every { store.getCustomDate("618") } returns "2027-01-01"

        val festivals = repository.loadPresetFestivals()
        assertEquals("2027-01-01", festivals.first { it.id == "618" }.date)
    }

    // region Flow 响应式

    @Test
    fun `Flow 在首次订阅时发射当前节日列表`() = runTest {
        every { store.getDeletedPresetIds() } returns emptySet()
        every { store.getCustomFestivals() } returns emptyList()
        every { store.getCustomDate(any()) } returns null

        val emission = repository.loadPresetFestivalsFlow().take(1).toList().first()
        assert(emission.any { it.id == "double11" })
    }

    @Test
    fun `refresh 后 Flow 向订阅者发射新的节日列表`() = runTest {
        // 修复前 festivalsFlow 只在构造时算一次，存储被改写（如备份恢复）后
        // 界面拿到的仍是进程启动时的旧快照。
        every { store.getDeletedPresetIds() } returns emptySet()
        every { store.getCustomFestivals() } returns emptyList()
        every { store.getCustomDate(any()) } returns null

        val emissions = mutableListOf<List<ShoppingFestival>>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            repository.loadPresetFestivalsFlow().take(2).toList(emissions)
        }
        advanceUntilIdle()

        // 模拟存储层被改写（备份恢复自定义购物节日期）
        every { store.getCustomDate("618") } returns "2027-01-01"
        repository.refresh()
        advanceUntilIdle()
        job.join()

        assertEquals(2, emissions.size)
        assertEquals("2027-01-01", emissions.last().first { it.id == "618" }.date)
    }

    @Test
    fun `refresh 后新订阅者也拿到最新列表`() = runTest {
        every { store.getDeletedPresetIds() } returns emptySet()
        every { store.getCustomFestivals() } returns emptyList()
        every { store.getCustomDate(any()) } returns null

        every { store.getCustomDate("618") } returns "2027-01-01"
        repository.refresh()

        val latest = repository.loadPresetFestivalsFlow().take(1).toList().first()
        assertEquals("2027-01-01", latest.first { it.id == "618" }.date)
    }

    @Test
    fun `写入方法更新存储并触发刷新`() = runTest {
        every { store.getDeletedPresetIds() } returns emptySet()
        every { store.getCustomFestivals() } returns emptyList()
        every { store.getCustomDate(any()) } returns null

        repository.updateFestivalDate("618", "2027-06-20")
        verify { store.setCustomDate("618", "2027-06-20") }

        val created = repository.addCustomFestival("  黑五  ", "2027-11-26")
        assert(created.id.startsWith("custom_"))
        assertEquals("黑五", created.name)
        verify { store.addCustomFestival(match { it.id == created.id && it.name == "黑五" && it.date == "2027-11-26" }) }

        repository.deleteFestival(created.id)
        verify { store.deleteCustomFestival(created.id) }

        repository.deleteFestival("double11")
        verify { store.softDeletePreset("double11") }

        repository.resetPresetFestivals()
        verify { store.resetPresetOverrides() }
    }

    // endregion
}
