package com.buylater.data.local

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 搜索页最近搜索历史存储（SharedPreferences，JSON 数组字符串）。
 * 解析失败时回退为空列表。
 */
@Singleton
class SearchHistoryStore @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("search_history", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    fun load(): List<String> = try {
        json.decodeFromString<List<String>>(prefs.getString(KEY_HISTORY, "[]") ?: "[]")
    } catch (e: SerializationException) {
        Log.w(TAG, "搜索历史 JSON 解析失败", e)
        emptyList()
    }

    fun save(history: List<String>) {
        prefs.edit { putString(KEY_HISTORY, json.encodeToString(history)) }
    }

    private companion object {
        const val TAG = "SearchHistoryStore"
        const val KEY_HISTORY = "history"
    }
}

/**
 * 新搜索词插入历史：去重（忽略大小写）、最新在前、截断到 cap 条。
 * 空白搜索词不改变历史。
 */
fun updateSearchHistory(current: List<String>, new: String, cap: Int = 8): List<String> {
    val trimmed = new.trim()
    if (trimmed.isEmpty()) return current
    return (listOf(trimmed) + current.filterNot { it.equals(trimmed, ignoreCase = true) })
        .take(cap)
}
