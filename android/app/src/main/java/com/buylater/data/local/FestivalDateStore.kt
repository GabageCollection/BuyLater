package com.buylater.data.local

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import com.buylater.domain.model.CustomFestivalEntry
import com.buylater.domain.model.ShoppingFestival
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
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
@Singleton
class FestivalDateStore @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("festival_dates", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    // ---- 日期 ----
    fun getCustomDate(festivalId: String): String? =
        prefs.getString(festivalId, null)

    fun setCustomDate(festivalId: String, date: String) {
        if (festivalId.startsWith("custom_")) {
            val updated = loadCustomEntries().map { entry ->
                if (entry.id == festivalId) entry.copy(date = date) else entry
            }
            prefs.edit {
                putString(KEY_CUSTOM, json.encodeToString(updated))
                remove(festivalId)
            }
        } else {
            prefs.edit { putString(festivalId, date) }
        }
    }

    // ---- 自定义购物节 ----
    fun getCustomFestivals(): List<ShoppingFestival> =
        loadCustomEntries().map { it.toFestival() }

    fun addCustomFestival(entry: CustomFestivalEntry) {
        val updated = loadCustomEntries() + entry
        prefs.edit { putString(KEY_CUSTOM, json.encodeToString(updated)) }
    }

    fun deleteCustomFestival(id: String) {
        val updated = loadCustomEntries().filterNot { it.id == id }
        prefs.edit {
            putString(KEY_CUSTOM, json.encodeToString(updated))
            remove(id)
        }
    }

    // ---- 内置购物节软删除 ----
    fun getDeletedPresetIds(): Set<String> =
        prefs.getStringSet(KEY_DELETED_PRESETS, emptySet()) ?: emptySet()

    fun softDeletePreset(id: String) {
        val updated = getDeletedPresetIds() + id
        prefs.edit {
            putStringSet(KEY_DELETED_PRESETS, updated)
            remove(id)
        }
    }

    /** 恢复所有内置购物节的默认日期与删除状态，保留用户创建的自定义购物节。 */
    fun resetPresetOverrides() {
        val overrideKeys = prefs.all.keys.filter { !it.startsWith("__") }
        prefs.edit {
            overrideKeys.forEach { remove(it) }
            remove(KEY_DELETED_PRESETS)
        }
    }

    /** 导出与购物节有关的全部用户配置。 */
    fun snapshot(): FestivalDateSnapshot {
        val customDates = prefs.all
            .filter { (key, value) -> !key.startsWith("__") && value is String }
            .mapValues { it.value as String }
        return FestivalDateSnapshot(customDates, loadCustomEntries(), getDeletedPresetIds())
    }

    fun restore(snapshot: FestivalDateSnapshot) {
        prefs.edit {
            clear()
            snapshot.customDates.forEach { (id, date) -> putString(id, date) }
            putString(KEY_CUSTOM, json.encodeToString(snapshot.customFestivals))
            putStringSet(KEY_DELETED_PRESETS, snapshot.deletedPresetIds)
        }
    }

    private fun loadCustomEntries(): List<CustomFestivalEntry> =
        try {
            json.decodeFromString<List<CustomFestivalEntry>>(prefs.getString(KEY_CUSTOM, "[]") ?: "[]")
        } catch (e: SerializationException) {
            Log.w(TAG, "自定义购物节 JSON 解析失败", e)
            emptyList()
        }

    private companion object {
        const val TAG = "FestivalDateStore"
        const val KEY_CUSTOM = "__custom"
        const val KEY_DELETED_PRESETS = "__deleted_presets"
    }
}
