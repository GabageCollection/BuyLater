package com.buylater.domain.model

/**
 * 商品状态。表现层颜色不进 domain；UI 的状态展示见 core/design/StatusChip。
 */
enum class ProductStatus(
    val id: String,
    val displayName: String,
    /** 对外简化展示的三档文案（记录中 / 等待中 / 该做决定了，外加终态）；StatusChip 用它，筛选面板等仍用 displayName */
    val simpleDisplayName: String,
) {
    CAPTURED("captured", "已记录", "记录中"),
    COOLING("cooling", "冷静中", "等待中"),
    REVIEW_DUE("review_due", "待复盘", "该做决定了"),
    WAITING_PRICE("waiting_price", "等降价", "等待中"),
    WAITING_FESTIVAL("waiting_festival", "等购物节", "等待中"),
    WAITING_DATE("waiting_date", "等回顾日期", "等待中"),
    READY_TO_BUY("ready_to_buy", "可购买", "该做决定了"),
    BOUGHT("bought", "已购买", "已购买"),
    ABANDONED("abandoned", "已放弃", "已放弃");

    companion object {
        /** 兼容旧版持久化 id：want/pending/purchased 映射到新状态；不认识的 id 回退 CAPTURED */
        fun fromId(id: String): ProductStatus = fromIdOrNull(id) ?: CAPTURED

        /** 与 [fromId] 同规则，但不认识的 id 返回 null（用于"无筛选"等可空语义） */
        fun fromIdOrNull(id: String): ProductStatus? = when (id) {
            "want" -> CAPTURED
            "pending", "pending_decision" -> REVIEW_DUE
            "purchased" -> BOUGHT
            else -> entries.find { it.id == id }
        }
    }
}
