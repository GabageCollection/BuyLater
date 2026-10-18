package com.buylater.core.util

private const val ZERO_WIDTH_JOINER = 0x200D
private const val VARIATION_SELECTOR_15 = 0xFE0E
private const val VARIATION_SELECTOR_16 = 0xFE0F

/** 肤色修饰符（👍🏽 的 🏽） */
private val SKIN_TONE_MODIFIERS = 0x1F3FB..0x1F3FF

/** 旗帜的 tag 序列字符（🏴󠁧󠁢󠁳󠁣󠁴󠁿） */
private val EMOJI_TAG_CHARS = 0xE0020..0xE007F

/** 区域指示符（两个成对构成国旗 🇨🇳） */
private val REGIONAL_INDICATORS = 0x1F1E6..0x1F1FF

/**
 * 取用于"首字图标/头像"的第一个字形。
 *
 * `String.take(1)` 是按 UTF-16 码元切的：清单或商品名以 emoji 开头时（"🎮 游戏"、"👍🏽 好物"）
 * 只会取到代理对的高位，渲染成方块。这里按常见形态取一个**完整字形**：
 * 首个码点 + 组合记号/变体选择符/肤色修饰符，以及 ZWJ 连接的连续字形（👨‍👩‍👧）与成对的区域指示符（🇨🇳）。
 *
 * 前后空白会被裁掉（名字以空格开头时不再渲染出一个空白图标）；
 * 空串或纯空白返回空串，调用方直接交给 `Text` 也不会异常。
 */
fun firstDisplayChar(text: String): String {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return ""

    var end = trimmed.offsetByCodePoints(0, 1)
    while (end < trimmed.length) {
        val codePoint = trimmed.codePointAt(end)
        when {
            // 组合记号 / 变体选择符 / 肤色修饰符：并入当前字形
            isGraphemeExtend(codePoint) -> end += Character.charCount(codePoint)

            // ZWJ：连同后面的码点一起并入（家庭、职业等 emoji 序列）
            codePoint == ZERO_WIDTH_JOINER -> {
                val afterJoiner = end + Character.charCount(codePoint)
                if (afterJoiner >= trimmed.length) break
                end = afterJoiner + Character.charCount(trimmed.codePointAt(afterJoiner))
            }

            // 区域指示符成对出现才是国旗：把第二个也并入后结束
            codePoint in REGIONAL_INDICATORS &&
                trimmed.codePointBefore(end) in REGIONAL_INDICATORS -> {
                end += Character.charCount(codePoint)
                break
            }

            else -> break
        }
    }
    return trimmed.substring(0, end)
}

/** 是否属于会把前一个码点"接上去"的修饰类码点 */
private fun isGraphemeExtend(codePoint: Int): Boolean = when {
    codePoint == VARIATION_SELECTOR_15 || codePoint == VARIATION_SELECTOR_16 -> true
    codePoint in SKIN_TONE_MODIFIERS -> true
    codePoint in EMOJI_TAG_CHARS -> true
    else -> {
        val type = Character.getType(codePoint)
        type == Character.NON_SPACING_MARK.toInt() ||
            type == Character.COMBINING_SPACING_MARK.toInt() ||
            type == Character.ENCLOSING_MARK.toInt()
    }
}
