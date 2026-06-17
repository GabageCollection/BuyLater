package com.buylater.domain.model

/**
 * 购买策略（可多选）
 */
enum class PurchaseStrategy(val id: String, val displayName: String) {
    WAIT_PRICE_DROP("wait_price", "等降价"),
    WAIT_FESTIVAL("wait_festival", "等购物节"),
    REMINDER_DATE("reminder", "到期提醒"),
    SERIES_COMPLETE("series", "系列补齐"),
    SUBSCRIPTION_EXPIRE("subscription", "订阅到期");

    companion object {
        fun fromId(id: String) = entries.find { it.id == id }
    }
}
