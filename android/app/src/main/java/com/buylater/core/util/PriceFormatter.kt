package com.buylater.core.util

import java.text.NumberFormat
import java.util.Locale

fun formatPrice(price: Double?): String {
    if (price == null) return "未设置"
    val formatter = NumberFormat.getNumberInstance(Locale.CHINA).apply {
        minimumFractionDigits = 0
        maximumFractionDigits = 0
    }
    return "¥${formatter.format(price)}"
}
