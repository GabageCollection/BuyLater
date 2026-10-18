package com.buylater.core.util

import java.text.NumberFormat
import java.util.Locale

// NumberFormat 非线程安全，用 ThreadLocal 复用实例，避免每次调用都新建
private val priceFormatter = ThreadLocal.withInitial {
    NumberFormat.getNumberInstance(Locale.CHINA).apply {
        minimumFractionDigits = 0
        maximumFractionDigits = 2
    }
}

fun formatPrice(price: Double?): String {
    if (price == null) return "未设置"
    return "¥${priceFormatter.get().format(price)}"
}

/** 事件/通知文案用的紧凑价格：整数去掉小数位（"99" 而非 "99.0"） */
fun formatEventPrice(price: Double): String =
    java.math.BigDecimal.valueOf(price).stripTrailingZeros().toPlainString()

/**
 * 校验价格输入字符串，返回合法的价格字符串；非法时返回 null。
 * 只允许数字和最多一个小数点，最多两位小数；单独的 "." 视为非法。
 */
fun validatePriceInput(input: String): String? {
    if (input.isBlank()) return ""
    if (!input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) return null
    if (input == ".") return null
    val amount = input.toDoubleOrNull() ?: return null
    if (!amount.isFinite() || amount < 0 || amount > MAX_AMOUNT) return null
    return input
}

const val MAX_AMOUNT = 999_999_999.99
