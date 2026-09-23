package com.buylater.core.design

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.buylater.core.theme.AppFg

/** 解析清单颜色；hex 非法时回退到当前主题的主文字色。 */
@Composable
fun parseColorHex(hex: String, fallback: Color = AppFg): Color = try {
    val value = hex.removePrefix("0x").toLong(16)
    Color(value)
} catch (e: NumberFormatException) {
    fallback
}
