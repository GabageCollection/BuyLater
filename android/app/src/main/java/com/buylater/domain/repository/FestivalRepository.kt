package com.buylater.domain.repository

import com.buylater.domain.model.CustomFestivalEntry
import com.buylater.domain.model.ShoppingFestival

import kotlinx.coroutines.flow.Flow

/**
 * 购物节数据仓库：负责从 SharedPreferences 加载内置 + 自定义购物节列表。
 */
interface FestivalRepository {
    /**
     * 加载购物节列表：内置未被删除的 + 自定义的。
     * 内置购物节的日期解析到"下一次发生"（今年的日期已过则滚到明年）；
     * 如果用户为某购物节设置了自定义日期，使用自定义日期（用户日期优先）；
     * 自定义购物节（custom_ 开头）是一次性日期，不滚年。
     */
    fun loadPresetFestivals(): List<ShoppingFestival>

    /**
     * 以 Flow 形式加载购物节列表，便于在 ViewModel 中组合。
     * 添加自定义购物节或修改日期后 Flow 会自动发射新值。
     */
    fun loadPresetFestivalsFlow(): Flow<List<ShoppingFestival>>

    /**
     * 添加自定义购物节。
     */
    fun addCustomFestival(entry: CustomFestivalEntry)

    /**
     * 修改购物节日期：内置购物节写自定义日期覆盖；自定义购物节改自身日期。
     */
    fun updateFestivalDate(festivalId: String, date: String)

    /**
     * 删除购物节：自定义购物节（custom_ 开头）直接移除；内置购物节做软删除标记。
     */
    fun deleteFestival(festivalId: String)
}
