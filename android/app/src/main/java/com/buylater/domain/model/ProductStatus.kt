package com.buylater.domain.model

/**
 * 商品状态
 */
enum class ProductStatus(val id: String, val displayName: String, val color: Long) {
    WANT("want", "想买", 0xFF0071E3),
    COOLING("cooling", "冷静中", 0xFF8B5CF6),
    PENDING_DECISION("pending", "待决策", 0xFFF59E0B),
    PURCHASED("purchased", "已购买", 0xFF16A34A),
    ABANDONED("abandoned", "已放弃", 0xFF9CA3AF);

    companion object {
        fun fromId(id: String) = entries.find { it.id == id } ?: WANT
    }
}
