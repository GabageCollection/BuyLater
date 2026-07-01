package com.buylater.data.local

import android.content.Context
import android.util.Log
import com.buylater.domain.model.ShoppingFestival
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * 购物节存储：自定义日期 + 自定义购物节。
 * - 内置购物节的日期修改存在 key=festival_id → value=date 的 String 映射中
 * - 自定义购物节存在 key="__custom" → value=json-encoded list of [CustomFestivalEntry]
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

    companion object {
        private const val KEY_CUSTOM = "__custom"
    }
}

@Serializable
data class CustomFestivalEntry(
    val id: String,
    val name: String,
    val date: String,
    val emoji: String,
    val color: Long,
) {
    fun toFestival() = ShoppingFestival(id, name, date, emoji, color)
}
