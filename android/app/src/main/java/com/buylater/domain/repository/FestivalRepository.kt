package com.buylater.domain.repository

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
     *
     * 注意：列表不会自动感知底层存储的变化——存储被改写（如备份恢复）后需调用 [refresh] 才会重新发射。
     */
    fun loadPresetFestivalsFlow(): Flow<List<ShoppingFestival>>

    /**
     * 重新读取存储并向 [loadPresetFestivalsFlow] 的订阅者发射新列表。
     * 写入路径（备份恢复等）在改完存储后必须调用，否则界面仍显示进程启动时的旧快照。
     */
    fun refresh()

    /** 修改指定购物节（内置或自定义）的日期（ISO yyyy-MM-dd）并刷新订阅流。 */
    fun updateFestivalDate(festivalId: String, date: String)

    /** 新增一个自定义购物节（一次性日期，不滚年）并刷新订阅流。 */
    fun addCustomFestival(name: String, date: String, color: Long = 0xFFC65F3A): ShoppingFestival

    /** 删除自定义购物节或软删除内置购物节，并刷新订阅流。 */
    fun deleteFestival(festivalId: String)

    /** 恢复全部内置购物节的默认日期与展示状态（保留用户自定义节），并刷新订阅流。 */
    fun resetPresetFestivals()
}
