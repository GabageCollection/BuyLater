package com.buylater.domain.model

/**
 * 清单内商品排序规则
 */
enum class ListSortRule(val id: String) {
    CREATED_DESC("created_desc"),
    CREATED_ASC("created_asc"),
    UPDATED_DESC("updated_desc"),
    PRICE_ASC("price_asc"),
    PRICE_DESC("price_desc"),
    PRIORITY_DESC("priority_desc"),
    TITLE_ASC("title_asc"),
    ;

    companion object {
        fun fromId(id: String): ListSortRule = entries.find { it.id == id } ?: CREATED_DESC
    }
}
