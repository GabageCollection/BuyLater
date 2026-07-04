package com.buylater.domain.model

/**
 * 优先级
 */
enum class Priority(val id: String, val displayName: String, val stars: Int) {
    MUST_BUY("must", "高优先级", 5),
    OPTIONAL("optional", "想要", 3),
    CASUAL("casual", "只是看看", 1);

    companion object {
        fun fromId(id: String) = entries.find { it.id == id } ?: OPTIONAL

        /**
         * 兼容旧的 1-5 星优先级
         */
        fun fromStars(stars: Int): Priority = when {
            stars >= 4 -> MUST_BUY
            stars >= 2 -> OPTIONAL
            else -> CASUAL
        }
    }
}
