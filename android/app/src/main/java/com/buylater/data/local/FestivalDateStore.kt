package com.buylater.data.local

import android.content.Context
import android.util.Log
import com.buylater.domain.model.CustomFestivalEntry
import com.buylater.domain.model.ShoppingFestival
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class FestivalDateSnapshot(
    val customDates: Map<String, String> = emptyMap(),
    val customFestivals: List<CustomFestivalEntry> = emptyList(),
    val deletedPresetIds: Set<String> = emptySet(),
)

/**
 * 购物节存储：自定义日期 + 自定义购物节 + 内置购物节软删除标记。
 * - 内置购物节的日期修改存在 key=festival_id → value=date 的 String 映射中
 * - 自定义购物节存在 key="__custom" → value=json-encoded list of [CustomFestivalEntry]
 * - 被软删除的内置购物节 id 存在 key="__deleted_presets" → value=StringSet
 */
class FestivalDateStore(context: Context) {
    private val prefs = context.getSharedPreferences("festival_dates", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    // ---- 日期 ----
    fun getCustomDate(festivalId: String): String? =
        prefs.getString(festivalId, null)

    fun setCustomDate(festivalId: String, date: String) {
        prefs.edit().putString(festivalId, date).apply()
    }

    /** 移除某购物节的自定义日期（内置购物节用于恢复默认日期） */
    fun removeCustomDate(festivalId: String) {
        prefs.edit().remove(festivalId).apply()
    }

    // ---- 自定义购物节 ----
    fun getCustomFestivals(): List<ShoppingFestival> {
        val raw = prefs.getString(KEY_CUSTOM, null) ?: return emptyList()
        return try {
            json.decodeFromString<List<CustomFestivalEntry>>(raw).map { it.toFestival() }
        } catch (e: SerializationException) {
            Log.w("FestivalDateStore", "自定义购物节 JSON 解析失败: $raw", e)
            emptyList()
        }
    }

    fun addCustomFestival(entry: CustomFestivalEntry) {
        val list = json.decodeFromString<List<CustomFestivalEntry>>(
            prefs.getString(KEY_CUSTOM, "[]") ?: "[]"
        ).toMutableList()
        list.add(entry)
        prefs.edit().putString(KEY_CUSTOM, json.encodeToString(list)).apply()
    }

    /** 更新自定义购物节自身的日期；不存在时无操作 */
    fun updateCustomFestivalDate(festivalId: String, date: String) {
        val list = json.decodeFromString<List<CustomFestivalEntry>>(
            prefs.getString(KEY_CUSTOM, "[]") ?: "[]"
        ).toMutableList()
        val index = list.indexOfFirst { it.id == festivalId }
        if (index < 0) return
        list[index] = list[index].copy(date = date)
        prefs.edit().putString(KEY_CUSTOM, json.encodeToString(list)).apply()
    }

    /** 从自定义购物节列表移除，并清掉它的自定义日期记录 */
    fun removeCustomFestival(festivalId: String) {
        val list = json.decodeFromString<List<CustomFestivalEntry>>(
            prefs.getString(KEY_CUSTOM, "[]") ?: "[]"
        ).filterNot { it.id == festivalId }
        prefs.edit()
            .putString(KEY_CUSTOM, json.encodeToString(list))
            .remove(festivalId)
            .apply()
    }

    // ---- 内置购物节软删除 ----
    fun getDeletedPresetIds(): Set<String> =
        prefs.getStringSet(KEY_DELETED_PRESETS, emptySet()) ?: emptySet()

    /** 软删除内置购物节，并清掉它的自定义日期记录 */
    fun markPresetDeleted(festivalId: String) {
        prefs.edit()
            .putStringSet(KEY_DELETED_PRESETS, getDeletedPresetIds() + festivalId)
            .remove(festivalId)
            .apply()
    }

    /** 取消软删除（恢复内置购物节） */
    fun unmarkPresetDeleted(festivalId: String) {
        prefs.edit()
            .putStringSet(KEY_DELETED_PRESETS, getDeletedPresetIds() - festivalId)
            .apply()
    }

    /** 导出与购物节有关的全部用户配置。 */
    fun snapshot(): FestivalDateSnapshot {
        val all = prefs.all
        val customDates = all
            .filter { (key, value) -> !key.startsWith("__") && value is String }
            .mapValues { it.value as String }
        val customEntries = try {
            json.decodeFromString<List<CustomFestivalEntry>>(prefs.getString(KEY_CUSTOM, "[]") ?: "[]")
        } catch (_: SerializationException) {
            emptyList()
        }
        return FestivalDateSnapshot(customDates, customEntries, getDeletedPresetIds())
    }

    fun restore(snapshot: FestivalDateSnapshot) {
        prefs.edit().clear().apply {
            snapshot.customDates.forEach { (id, date) -> putString(id, date) }
            putString(KEY_CUSTOM, json.encodeToString(snapshot.customFestivals))
            putStringSet(KEY_DELETED_PRESETS, snapshot.deletedPresetIds)
        }.apply()
    }

    companion object {
        private const val KEY_CUSTOM = "__custom"
        private const val KEY_DELETED_PRESETS = "__deleted_presets"
    }
}
