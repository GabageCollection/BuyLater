package com.buylater.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchHistoryTest {

    @Test
    fun `新搜索词插入到最前`() {
        val result = updateSearchHistory(listOf("键盘", "Switch"), "显示器")
        assertEquals(listOf("显示器", "键盘", "Switch"), result)
    }

    @Test
    fun `重复搜索词去重并移到最前`() {
        val result = updateSearchHistory(listOf("键盘", "Switch", "显示器"), "Switch")
        assertEquals(listOf("Switch", "键盘", "显示器"), result)
    }

    @Test
    fun `去重忽略大小写`() {
        val result = updateSearchHistory(listOf("Switch", "键盘"), "switch")
        assertEquals(listOf("switch", "键盘"), result)
    }

    @Test
    fun `超过 cap 时截断到 cap 条`() {
        val current = (1..10).map { "词$it" }
        val result = updateSearchHistory(current, "新词", cap = 8)
        assertEquals(8, result.size)
        assertEquals("新词", result.first())
        assertEquals("词7", result.last())
    }

    @Test
    fun `默认 cap 为 8 条`() {
        val current = (1..20).map { "词$it" }
        val result = updateSearchHistory(current, "新词")
        assertEquals(8, result.size)
    }

    @Test
    fun `空白搜索词不改变历史`() {
        val current = listOf("键盘")
        assertEquals(current, updateSearchHistory(current, ""))
        assertEquals(current, updateSearchHistory(current, "   "))
    }

    @Test
    fun `搜索词去除首尾空白后存入`() {
        val result = updateSearchHistory(emptyList(), "  键盘  ")
        assertEquals(listOf("键盘"), result)
    }

    @Test
    fun `空历史上加第一个词`() {
        val result = updateSearchHistory(emptyList(), "Switch")
        assertEquals(listOf("Switch"), result)
    }

    @Test
    fun `当前列表元素保持原样不被截断误伤`() {
        val current = listOf("A", "B", "C")
        val result = updateSearchHistory(current, "D", cap = 10)
        assertEquals(listOf("D", "A", "B", "C"), result)
        assertTrue(result.containsAll(current))
    }
}
