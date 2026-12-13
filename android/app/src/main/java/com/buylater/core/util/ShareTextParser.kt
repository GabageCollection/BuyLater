package com.buylater.core.util

import java.net.URI

/** 从系统分享文本/标题解析出的待录入商品草稿。 */
data class ParsedShareProduct(
    val title: String,
    val url: String? = null,
    val platform: String? = null,
)

private val UrlRegex = Regex("""https?://[A-Za-z0-9\-._~:/?#\[\]@!$&'()*+,;=%]+""", RegexOption.IGNORE_CASE)
private val TrailingNoiseChars = setOf(
    '.', ',', ';', ':', '!', '?', ')', ']', '}', '>', '"', '\'',
    '，', '。', '；', '：', '！', '？', '）', '】', '」', '》', '”', '’',
)
private val ShareTokenRegex = Regex(
    """(?:\d{1,2}\s*)?[￥₴€₤¢£$][0-9A-Za-z]{6,}[￥₴€₤¢£$](?:/[A-Z]{2}\d{3,4})?"""
)
private val LeadingPlatformTagRegex = Regex("""^(?:【[^】]{1,12}】|\[[^\]]{1,12}])\s*""")
private val BoilerplateRegex = Regex(
    """(?:点击链接直接打开|或者淘宝搜索直接打开|打开淘宝\s*App|打开手机淘宝|复制这条信息|复制这段描述|长按复制|来京东看看|快来看看我发现的宝贝|推荐给你一个好东西|分享给你)""",
    RegexOption.IGNORE_CASE,
)
private val GenericSubjects = setOf("分享链接", "分享商品", "商品详情", "分享", "链接")

/**
 * 解析其他应用通过 `ACTION_SEND` 分享进来的文本与标题。
 *
 * 提取首条合法 http/https 链接、识别常见电商/游戏平台并清洗商品标题；
 * 若既无有效文本也无合法链接则返回 null。
 */
fun parseSharedProduct(text: String?, subject: String? = null): ParsedShareProduct? {
    val rawText = text?.trim().orEmpty()
    val rawSubject = subject?.trim().orEmpty()
    if (rawText.isEmpty() && rawSubject.isEmpty()) return null

    val url = extractValidUrl(rawText) ?: extractValidUrl(rawSubject)
    val platform = url?.let(::detectPlatformFromUrl) ?: detectPlatformFromText(rawText, rawSubject)

    val subjectTitle = cleanTitle(rawSubject).takeIf { it.isNotEmpty() && it !in GenericSubjects }
    val bodyTitle = cleanTitle(rawText)
    val title = (subjectTitle ?: bodyTitle).take(MAX_TITLE_LENGTH)

    if (title.isEmpty() && url == null) return null
    return ParsedShareProduct(
        title = title,
        url = url,
        platform = platform,
    )
}

private fun extractValidUrl(source: String): String? {
    for (match in UrlRegex.findAll(source)) {
        val cleaned = match.value.trimEnd { it in TrailingNoiseChars }
        if (isValidProductLink(cleaned)) return cleaned
    }
    return null
}

private fun detectPlatformFromUrl(url: String): String? {
    val host = runCatching { URI(url).host?.lowercase() }.getOrNull() ?: return null
    val normalized = host.removePrefix("www.").removePrefix("m.")
    return when {
        normalized.endsWith("tmall.com") || normalized.endsWith("tmall.hk") -> "天猫"
        normalized.endsWith("taobao.com") || normalized.endsWith("tb.cn") -> "淘宝"
        normalized.endsWith("jd.com") || normalized.endsWith("jd.hk") || normalized.endsWith("3.cn") -> "京东"
        normalized.endsWith("pinduoduo.com") || normalized.endsWith("yangkeduo.com") -> "拼多多"
        normalized.endsWith("steampowered.com") || normalized.endsWith("steamcommunity.com") -> "Steam"
        normalized.endsWith("nintendo.com") || normalized.endsWith("nintendo.co.jp") ||
            normalized.endsWith("nintendo.com.hk") -> "Nintendo eShop"
        normalized.endsWith("playstation.com") -> "PlayStation"
        normalized.endsWith("xbox.com") -> "Xbox"
        normalized.contains("amazon.") -> "亚马逊"
        normalized.endsWith("xiaohongshu.com") || normalized.endsWith("xhslink.com") -> "小红书"
        normalized.endsWith("bilibili.com") || normalized.endsWith("b23.tv") -> "B站"
        normalized.endsWith("smzdm.com") -> "什么值得买"
        normalized.endsWith("xiaomiyoupin.com") || normalized.endsWith("mi.com") -> "小米有品"
        normalized.endsWith("douyin.com") || normalized.endsWith("iesdouyin.com") -> "抖音"
        normalized.endsWith("apple.com") -> "Apple"
        else -> null
    }
}

private fun detectPlatformFromText(text: String, subject: String): String? {
    val combined = "$subject $text"
    return when {
        "天猫" in combined -> "天猫"
        "淘宝" in combined -> "淘宝"
        "京东" in combined -> "京东"
        "拼多多" in combined -> "拼多多"
        "Steam" in combined || "steam" in combined -> "Steam"
        "小红书" in combined -> "小红书"
        else -> null
    }
}

private fun cleanTitle(raw: String): String {
    if (raw.isBlank()) return ""
    var cleaned = raw
        .replace(UrlRegex, " ")
        .replace(ShareTokenRegex, " ")
        .replace(BoilerplateRegex, " ")
        .replace(Regex("""\b(?:HU|CA|MF|CZ|ZH)\d{3,4}\b"""), " ")
        .replace(Regex("""\s+"""), " ")
        .trim()
    while (LeadingPlatformTagRegex.containsMatchIn(cleaned)) {
        val candidate = cleaned.replaceFirst(LeadingPlatformTagRegex, "").trim()
        if (candidate.isEmpty()) break
        cleaned = candidate
    }
    return cleaned.trim { it in setOf('-', '|', '/', ':', '：', '，', '。', '·', '「', '」', '【', '】', ' ') }
}

private const val MAX_TITLE_LENGTH = 80
