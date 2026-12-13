package com.buylater.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ShareTextParserTest {

    @Test
    fun `解析淘宝分享文本提取链接平台并保留短商品名`() {
        val raw = "【淘宝】https://m.tb.cn/h.5abc123?tk=XYZ99 98￥AbCdEf1234￥/CZ001 「降噪耳机」 点击链接直接打开"
        val parsed = parseSharedProduct(raw)

        assertNotNull(parsed)
        assertEquals("https://m.tb.cn/h.5abc123?tk=XYZ99", parsed!!.url)
        assertEquals("淘宝", parsed.platform)
        assertEquals("降噪耳机", parsed.title)
    }

    @Test
    fun `解析京东分享文本并识别平台`() {
        val raw = "罗技 MX Master 3S 无线鼠标 https://item.jd.com/100038004353.html，快来看看我发现的宝贝"
        val parsed = parseSharedProduct(raw)

        assertNotNull(parsed)
        assertEquals("https://item.jd.com/100038004353.html", parsed!!.url)
        assertEquals("京东", parsed.platform)
        assertEquals("罗技 MX Master 3S 无线鼠标", parsed.title)
    }

    @Test
    fun `解析 Steam 链接且优先使用有效 subject 作为标题`() {
        val parsed = parseSharedProduct(
            text = "https://store.steampowered.com/app/2358720/Black_Myth_Wukong/",
            subject = "Steam 上的 黑神话：悟空",
        )

        assertNotNull(parsed)
        assertEquals("https://store.steampowered.com/app/2358720/Black_Myth_Wukong/", parsed!!.url)
        assertEquals("Steam", parsed.platform)
        assertEquals("Steam 上的 黑神话：悟空", parsed.title)
    }

    @Test
    fun `忽略泛化 subject 并回退到正文标题`() {
        val parsed = parseSharedProduct(
            text = "机械键盘 https://item.jd.com/123.html",
            subject = "分享链接",
        )

        assertNotNull(parsed)
        assertEquals("机械键盘", parsed!!.title)
        assertEquals("京东", parsed.platform)
    }

    @Test
    fun `仅包含非法协议链接时不写入 url`() {
        val parsed = parseSharedProduct("看看这个 javascript:alert(1) 机械键盘")

        assertNotNull(parsed)
        assertNull(parsed!!.url)
        assertNull(parsed.platform)
        assertEquals("看看这个 javascript:alert(1) 机械键盘", parsed.title)
    }

    @Test
    fun `超长标题自动截断在 80 字符内`() {
        val longTitle = "超长商品标题".repeat(25)
        val parsed = parseSharedProduct(longTitle)

        assertNotNull(parsed)
        assertEquals(80, parsed!!.title.length)
        assertNull(parsed.url)
    }

    @Test
    fun `空白分享内容返回 null`() {
        assertNull(parseSharedProduct("   ", ""))
        assertNull(parseSharedProduct(null, null))
    }
}
