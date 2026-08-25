package com.buylater.domain.model

/**
 * 商品状态。
 * @property color 已废弃：表现层颜色不应留在 domain。UI 一律通过主题（core/theme/StatusColors）取状态色。
 */
enum class ProductStatus(
    val id: String,
    val displayName: String,
    @Deprecated("状态色请从主题获取（core/theme/StatusColors）", level = DeprecationLevel.WARNING)
    val color: Long,
) {
    CAPTURED("captured", "已记录", 0xFF0071E3),
    COOLING("cooling", "冷静中", 0xFF8B5CF6),
    REVIEW_DUE("review_due", "待复盘", 0xFFF59E0B),
    WAITING_PRICE("waiting_price", "等降价", 0xFF06B6D4),
    WAITING_FESTIVAL("waiting_festival", "等购物节", 0xFFEC4899),
    READY_TO_BUY("ready_to_buy", "可购买", 0xFF10B981),
    BOUGHT("bought", "已购买", 0xFF16A34A),
    ABANDONED("abandoned", "已放弃", 0xFF9CA3AF);

    companion object {
        @Deprecated("使用 CAPTURED", ReplaceWith("CAPTURED"))
        val WANT = CAPTURED
        @Deprecated("使用 REVIEW_DUE", ReplaceWith("REVIEW_DUE"))
        val PENDING_DECISION = REVIEW_DUE
        @Deprecated("使用 BOUGHT", ReplaceWith("BOUGHT"))
        val PURCHASED = BOUGHT

        fun fromId(id: String) = when (id) {
            "want" -> CAPTURED
            "pending" -> REVIEW_DUE
            "purchased" -> BOUGHT
            else -> entries.find { it.id == id } ?: CAPTURED
        }
    }
}
