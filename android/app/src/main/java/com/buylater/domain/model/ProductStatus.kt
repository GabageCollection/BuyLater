package com.buylater.domain.model

enum class ProductStatus(val id: String, val displayName: String, val color: Long) {
    WANT_TO_BUY("want", "想买", 0xFF0071E3),
    COOLING("cooling", "冷静中", 0xFF8B5CF6),
    WAIT_FOR_DEAL("wait-price", "等降价", 0xFFF59E0B),
    WAIT_FESTIVAL("wait-festival", "等购物节", 0xFFEC4899),
    MUST_BUY("must-buy", "必买", 0xFF10B981),
    OPTIONAL("maybe", "可买可不买", 0xFF6E6E73),
    PURCHASED("purchased", "已购买", 0xFF16A34A),
    ABANDONED("abandoned", "已放弃", 0xFF9CA3AF);

    companion object {
        fun fromId(id: String) = entries.find { it.id == id } ?: WANT_TO_BUY
    }
}
