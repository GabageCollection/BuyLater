package com.buylater.domain.model

/**
 * 清单内商品排序规则
 */
enum class ListSortRule(val id: String, val displayName: String) {
    CREATED_DESC("created_desc", "最新添加"),
    CREATED_ASC("created_asc", "最早添加"),
    UPDATED_DESC("updated_desc", "最近编辑"),
    PRICE_ASC("price_asc", "计划价从低到高"),
    PRICE_DESC("price_desc", "计划价从高到低"),
    PRIORITY_DESC("priority_desc", "优先级"),
    TITLE_ASC("title_asc", "名称"),
    ;

    /** 按该规则排序商品。无价商品在价格排序中始终排最后。 */
    fun sort(products: List<Product>): List<Product> = when (this) {
        CREATED_DESC -> products.sortedByDescending { it.createdAt }
        CREATED_ASC -> products.sortedBy { it.createdAt }
        UPDATED_DESC -> products.sortedByDescending { it.updatedAt }
        PRICE_ASC -> products.sortedBy { it.plannedPrice ?: Double.POSITIVE_INFINITY }
        PRICE_DESC -> products.sortedByDescending { it.plannedPrice ?: Double.NEGATIVE_INFINITY }
        PRIORITY_DESC -> products.sortedByDescending { it.priority.stars }
        TITLE_ASC -> products.sortedBy { it.title }
    }

    companion object {
        fun fromId(id: String): ListSortRule = entries.find { it.id == id } ?: CREATED_DESC
    }
}

