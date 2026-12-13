package com.buylater.domain.model

/**
 * 消费意图双轨：
 * - [NEED] 需要买：日常补货、生活缺口、坏了要换的刚需（无强制冷静期，可一键勾选买下）
 * - [WANT] 再想想：愿望、兴趣、升级类消费（支持冷静期、目标价、购物节等待与到期决策）
 */
enum class PurchaseIntent(
    val id: String,
    val label: String,
    val shortLabel: String,
) {
    NEED("need", "需要买", "需要"),
    WANT("want", "再想想", "想要");

    companion object {
        fun fromId(id: String?): PurchaseIntent =
            entries.find { it.id == id } ?: WANT
    }
}
