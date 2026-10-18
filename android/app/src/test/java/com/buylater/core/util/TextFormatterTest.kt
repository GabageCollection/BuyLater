package com.buylater.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextFormatterTest {

    // 用码点转义写测试数据，避免源码里的 ZWJ/变体选择符被编辑器吞掉或看起来一样
    private val gamepad = "\uD83C\uDFAE"                  // 🎮 U+1F3AE
    private val thumbsUp = "\uD83D\uDC4D"                 // 👍 U+1F44D
    private val mediumSkinTone = "\uD83C\uDFFD"           // 🏽 U+1F3FD
    private val man = "\uD83D\uDC68"                      // 👨 U+1F468
    private val woman = "\uD83D\uDC69"                    // 👩 U+1F469
    private val girl = "\uD83D\uDC67"                     // 👧 U+1F467
    private val zwj = "\u200D"                            // ZWJ
    private val chinaFlag = "\uD83C\uDDE8\uD83C\uDDF3"    // 🇨🇳 两个区域指示符
    private val heart = "\u2764"                          // ❤ U+2764
    private val variationSelector16 = "\uFE0F"            // 变体选择符
    private val combiningAcute = "\u0301"                 // 组合尖音符

    @Test
    fun `普通文字取第一个字`() {
        assertEquals("游", firstDisplayChar("游戏清单"))
        assertEquals("S", firstDisplayChar("Steam 愿望单"))
    }

    @Test
    fun `emoji 开头取到完整代理对 而不是孤立的高位代理项`() {
        val result = firstDisplayChar("$gamepad 游戏")

        assertEquals(gamepad, result)
        // 孤立代理项正是渲染成方块的根因：结果必须是成对的高位+低位代理项
        assertEquals(2, result.length)
        assertTrue(result[0].isHighSurrogate())
        assertTrue(result[1].isLowSurrogate())
    }

    @Test
    fun `emoji 加肤色修饰符整体保留`() {
        assertEquals("$thumbsUp$mediumSkinTone", firstDisplayChar("$thumbsUp$mediumSkinTone 好物"))
    }

    @Test
    fun `ZWJ 连接的 emoji 序列整体保留`() {
        val family = "$man$zwj$woman$zwj$girl"
        assertEquals(family, firstDisplayChar("$family 全家福"))
    }

    @Test
    fun `成对的区域指示符视为一面国旗`() {
        assertEquals(chinaFlag, firstDisplayChar("$chinaFlag 海淘"))
    }

    @Test
    fun `单独的区域指示符不会被吞掉`() {
        assertEquals("\uD83C\uDDE8", firstDisplayChar("\uD83C\uDDE8"))
    }

    @Test
    fun `组合记号并入前一个码点`() {
        assertEquals("e$combiningAcute", firstDisplayChar("e${combiningAcute}cole"))
    }

    @Test
    fun `变体选择符并入前一个码点`() {
        assertEquals("$heart$variationSelector16", firstDisplayChar("$heart$variationSelector16 收藏"))
    }

    @Test
    fun `裁掉前后空白 名字以空格开头不再渲染空白图标`() {
        assertEquals("愿", firstDisplayChar("  愿望单  "))
        assertEquals(gamepad, firstDisplayChar(" $gamepad "))
    }

    @Test
    fun `空串与纯空白返回空串`() {
        assertEquals("", firstDisplayChar(""))
        assertEquals("", firstDisplayChar("   "))
        assertEquals("", firstDisplayChar("\n\t"))
    }

    @Test
    fun `单个字符与代理对边界不越界`() {
        assertEquals("a", firstDisplayChar("a"))
        assertEquals(gamepad, firstDisplayChar(gamepad))
        // 结尾悬挂的 ZWJ 后面没有字形可接，只取到前面的码点，不越界
        assertEquals(man, firstDisplayChar("$man$zwj"))
    }
}
