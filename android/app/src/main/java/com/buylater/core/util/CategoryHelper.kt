package com.buylater.core.util

/**
 * 根据 categoryId 获取对应的 emoji
 */
fun getCategoryEmoji(categoryId: String): String {
    return when (categoryId) {
        "game-cart" -> "🎮"
        "digital-game" -> "💾"
        "dlc" -> "📦"
        "game-console" -> "🕹️"
        "game-accessory" -> "🎧"
        "digital" -> "📱"
        "peripheral" -> "⌨️"
        "collectible" -> "💎"
        "daily" -> "🏠"
        "food" -> "🛒"
        else -> "📌"
    }
}
