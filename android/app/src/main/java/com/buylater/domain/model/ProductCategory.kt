package com.buylater.domain.model

enum class ProductCategory(val id: String, val displayName: String, val emoji: String) {
    GAME_CART("game-cart", "游戏卡带", "🎮"),
    DIGITAL_GAME("digital-game", "数字游戏", "💾"),
    DLC("dlc", "DLC/季票", "📦"),
    GAME_CONSOLE("game-console", "游戏主机", "🕹️"),
    GAME_ACCESSORY("game-accessory", "游戏配件", "🎧"),
    DIGITAL("digital", "数码产品", "📱"),
    PERIPHERAL("peripheral", "电脑外设", "⌨️"),
    COLLECTIBLE("collectible", "收藏品", "💎"),
    DAILY("daily", "日用品", "🏠"),
    FOOD("food", "食品饮料", "🛒"),
    OTHER("other", "其他", "📌");

    companion object {
        fun fromId(id: String) = entries.find { it.id == id } ?: OTHER
    }
}
