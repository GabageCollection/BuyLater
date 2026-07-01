package com.buylater.data.repository

import com.buylater.data.local.CustomFestivalEntry
import com.buylater.data.local.FestivalDateStore
import com.buylater.domain.model.PRESET_FESTIVALS
import com.buylater.domain.model.ShoppingFestival
import javax.inject.Inject
import javax.inject.Singleton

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
     * 添加自定义购物节。
     */
    fun addCustomFestival(entry: CustomFestivalEntry)
}

@Singleton
class FestivalRepositoryImpl @Inject constructor(
    private val festivalDateStore: FestivalDateStore,
) : FestivalRepository {

    override fun loadPresetFestivals(): List<ShoppingFestival> {
        val builtIn = PRESET_FESTIVALS.map { f ->
            festivalDateStore.getCustomDate(f.id)?.let { f.copy(date = it) } ?: f
        }
        val custom = festivalDateStore.getCustomFestivals().map { c ->
            festivalDateStore.getCustomDate(c.id)?.let { c.copy(date = it) } ?: c
        }
        return builtIn + custom
    }

    override fun addCustomFestival(entry: CustomFestivalEntry) {
        festivalDateStore.addCustomFestival(entry)
    }
}
