package com.buylater.ui.wishlist.components

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.buylater.core.design.FilterChipRow
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.PRESET_FESTIVALS

@Composable
fun FilterSection(
    activeStatus: ProductStatus?,
    activeCategory: ProductCategory?,
    activeFestival: String?,
    onStatusSelected: (ProductStatus?) -> Unit,
    onCategorySelected: (ProductCategory?) -> Unit,
    onFestivalSelected: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FilterChipRow(
            label = "按状态",
            options = ProductStatus.entries.take(6).map { it.id to it.displayName },
            selectedId = activeStatus?.id,
            onSelected = { id -> onStatusSelected(id?.let { ProductStatus.fromId(it) }) },
        )
        FilterChipRow(
            label = "按类型",
            options = ProductCategory.entries.take(8).map { it.id to "${it.emoji} ${it.displayName}" },
            selectedId = activeCategory?.id,
            onSelected = { id -> onCategorySelected(id?.let { ProductCategory.fromId(it) }) },
        )
        FilterChipRow(
            label = "按购物节",
            options = PRESET_FESTIVALS.map { it.id to it.name },
            selectedId = activeFestival,
            onSelected = onFestivalSelected,
        )
    }
}
