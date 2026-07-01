package com.buylater.data.local.converter

import android.util.Log
import androidx.room.TypeConverter
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class Converters {
    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromStringList(value: List<String>?): String? = value?.let { json.encodeToString(it) }

    @TypeConverter
    fun toStringList(value: String?): List<String>? = value?.let {
        try {
            json.decodeFromString<List<String>>(it)
        } catch (e: SerializationException) {
            Log.w("Converters", "Room 字符串列表解析失败: $value", e)
            null
        }
    }
}
