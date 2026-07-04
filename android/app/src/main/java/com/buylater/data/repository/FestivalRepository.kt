package com.buylater.data.repository

import com.buylater.data.local.CustomFestivalEntry
import com.buylater.data.local.FestivalDateStore
import com.buylater.domain.model.PRESET_FESTIVALS
import com.buylater.domain.model.ShoppingFestival
import javax.inject.Inject
import javax.inject.Singleton

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * 购物节数据仓库：负责从 SharedPreferences 加载内置 + 自定义购物节列表。
 */
interface FestivalRepository {
    /**
     * 加载购物节列表：内置未被删除的 + 自定义的。
     * 如果用户为某购物节设置了自定义日期，使用自定义日期。
     */
    fun loadPresetFestivals(): List<ShoppingFestival>

    /**
     * 以 Flow 形式加载购物节列表，便于在 ViewModel 中组合。
     */
    fun loadPresetFestivalsFlow(): Flow<List<ShoppingFestival>>

    /**
     * 添加自定义购物节。
     */
    fun addCustomFestival(entry: CustomFestivalEntry)
}

@Singleton
class FestivalRepositoryImpl @Inject constructor(
    private val festivalDateStore: FestivalDateStore,
) : FestivalRepository {

    override fun loadPresetFestivals(): List<ShoppingFestival> {
        val builtIn = PRESET_FESTIVALS.map { it.withCustomDate() }
        val custom = festivalDateStore.getCustomFestivals().map { it.withCustomDate() }
        return builtIn + custom
    }

    override fun loadPresetFestivalsFlow(): Flow<List<ShoppingFestival>> = flow {
        emit(loadPresetFestivals())
    }

    override fun addCustomFestival(entry: CustomFestivalEntry) {
        festivalDateStore.addCustomFestival(entry)
    }

    private fun ShoppingFestival.withCustomDate(): ShoppingFestival =
        festivalDateStore.getCustomDate(id)?.let { copy(date = it) } ?: this
}
