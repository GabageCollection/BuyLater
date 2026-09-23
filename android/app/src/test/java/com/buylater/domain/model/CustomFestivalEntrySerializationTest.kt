package com.buylater.domain.model

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 防回归：自定义购物节的持久化依赖 kotlinx.serialization 编译器插件。
 * 如果忘记在 build.gradle.kts 里应用 `org.jetbrains.kotlin.plugin.serialization`，
 * @Serializable 不会生成 serializer，运行时才抛 SerializationException
 * （曾经导致自定义购物节添加失败/静默丢失）。
 */
class CustomFestivalEntrySerializationTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `自定义购物节列表可 JSON 往返`() {
        val entries = listOf(
            CustomFestivalEntry("custom_1", "会员日", "2026-08-08", 0xFF00FF00),
            CustomFestivalEntry("custom_2", "生日", "2026-09-09", 0xFF0000FF),
        )

        val encoded = json.encodeToString(entries)
        val decoded = json.decodeFromString<List<CustomFestivalEntry>>(encoded)

        assertEquals(entries, decoded)
    }

    @Test
    fun `未知字段被忽略`() {
        val decoded = json.decodeFromString<CustomFestivalEntry>(
            """{"id":"custom_1","name":"会员日","date":"2026-08-08","color":255,"futureField":true}"""
        )
        assertEquals("custom_1", decoded.id)
    }
}
