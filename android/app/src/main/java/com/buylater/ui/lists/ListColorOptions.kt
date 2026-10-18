package com.buylater.ui.lists

/**
 * 清单可选主题色。
 *
 * 注意：这些是**持久化的数据值**（写入/读取 `shopping_lists.colorHex`），不是主题令牌，
 * 所以放在功能层而不是 `core/theme`：颜色一旦删除，已有清单的选中态就会消失。
 *
 * 约定：
 * - 只能**追加**，不要删除或改写既有 hex；
 * - 历史色即使不在本列表中也要能正常显示，兜底见 `AddEditListSheet` 的"当前颜色"色块；
 * - `0xFF0A84FF` 是内置"默认清单"（`DEFAULT_LIST_ID`）用的颜色，必须保留在列表内，
 *   否则编辑默认清单时调色板会呈现"一个都没选中"的空状态。
 *
 * @param name 无障碍朗读用的颜色名（色块本身没有文字标签）
 */
data class ListColorOption(val hex: String, val name: String)

/** 调色板顺序即界面展示顺序（用户最可能选的在最前） */
val ListColorOptions: List<ListColorOption> = listOf(
    ListColorOption("0xFFC65F3A", "陶土"),
    ListColorOption("0xFFD97757", "暖橙"),
    ListColorOption("0xFFB85C3B", "深陶土"),
    ListColorOption("0xFF8B6914", "暖褐"),
    ListColorOption("0xFF7C736A", "灰褐"),
    ListColorOption("0xFF5A7A6A", "墨绿"),
    ListColorOption("0xFF5B6E8C", "灰蓝"),
    ListColorOption("0xFF0A84FF", "经典蓝"),
    ListColorOption("0xFF8B5CF6", "紫"),
)
