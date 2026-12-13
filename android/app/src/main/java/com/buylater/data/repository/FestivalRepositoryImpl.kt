package com.buylater.data.repository

import com.buylater.data.local.FestivalDateStore
import com.buylater.domain.model.CustomFestivalEntry
import com.buylater.domain.model.ShoppingFestival
import com.buylater.domain.model.getUpcomingPresetFestivals
import com.buylater.domain.repository.FestivalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FestivalRepositoryImpl @Inject constructor(
    private val festivalDateStore: FestivalDateStore,
) : FestivalRepository {

    private val festivalsFlow = MutableStateFlow(loadPresetFestivals())

    override fun loadPresetFestivals(): List<ShoppingFestival> {
        val deletedIds = festivalDateStore.getDeletedPresetIds()
        val builtIn = getUpcomingPresetFestivals()
            .filter { it.id !in deletedIds }
            .map { it.withCustomDate() }
        val custom = festivalDateStore.getCustomFestivals().map { it.withCustomDate() }
        return builtIn + custom
    }

    override fun loadPresetFestivalsFlow(): Flow<List<ShoppingFestival>> = festivalsFlow.asStateFlow()

    /**
     * 重新读取存储并通知订阅方。
     *
     * 节日列表依赖 SharedPreferences（自定义日期 / 自定义节 / 软删除）与"今天"的滚年计算，
     * 二者都不会自动反映到 [festivalsFlow] 上：存储变化时无人通知，跨过午夜后滚年结果也会变。
     * 因此备份恢复等写入路径必须显式调用本方法，否则订阅界面会一直显示进程启动时的旧快照。
     */
    override fun refresh() {
        festivalsFlow.value = loadPresetFestivals()
    }

    override fun updateFestivalDate(festivalId: String, date: String) {
        val normalized = LocalDate.parse(date).toString()
        festivalDateStore.setCustomDate(festivalId, normalized)
        refresh()
    }

    override fun addCustomFestival(name: String, date: String, color: Long): ShoppingFestival {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "购物节名称不能为空" }
        val normalized = LocalDate.parse(date).toString()
        val entry = CustomFestivalEntry(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            name = trimmed,
            date = normalized,
            color = color,
        )
        festivalDateStore.addCustomFestival(entry)
        refresh()
        return entry.toFestival()
    }

    override fun deleteFestival(festivalId: String) {
        if (festivalId.startsWith("custom_")) {
            festivalDateStore.deleteCustomFestival(festivalId)
        } else {
            festivalDateStore.softDeletePreset(festivalId)
        }
        refresh()
    }

    override fun resetPresetFestivals() {
        festivalDateStore.resetPresetOverrides()
        refresh()
    }

    private fun ShoppingFestival.withCustomDate(): ShoppingFestival =
        festivalDateStore.getCustomDate(id)?.let { copy(date = it) } ?: this
}
