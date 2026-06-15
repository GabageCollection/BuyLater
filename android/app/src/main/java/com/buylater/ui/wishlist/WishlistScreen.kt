package com.buylater.ui.wishlist

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.core.design.AppSearchBar
import com.buylater.core.design.EmptyState
import com.buylater.core.design.ProductRow
import com.buylater.ui.wishlist.components.FilterSection

@Composable
fun WishlistScreen(
    onProductClick: (String) -> Unit = {},
    viewModel: WishlistViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showSortMenu by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("想买清单", style = MaterialTheme.typography.displayLarge)
            Box {
                OutlinedButton(
                    onClick = { showSortMenu = true },
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, Color(0xFFE5E5EA)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color(0xFF1C1C1E),
                    ),
                ) {
                    Text("排序 ▾", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
                DropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { showSortMenu = false },
                ) {
                    SortOption.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.displayName) },
                            onClick = {
                                viewModel.onSortChange(option)
                                showSortMenu = false
                            },
                        )
                    }
                }
            }
        }

        AppSearchBar(
            query = uiState.searchQuery,
            onQueryChange = viewModel::onSearch,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )

        FilterSection(
            activeStatus = uiState.activeStatusFilter,
            activeCategory = uiState.activeCategoryFilter,
            activeFestival = uiState.activeFestivalFilter,
            onStatusSelected = viewModel::onStatusFilter,
            onCategorySelected = viewModel::onCategoryFilter,
            onFestivalSelected = viewModel::onFestivalFilter,
        )

        val products = uiState.filteredProducts
        if (products.isEmpty()) {
            EmptyState(
                icon = "📭",
                message = if (uiState.allProducts.isEmpty()) "还没有添加商品\n点右下角 + 开始吧" else "没有匹配的商品",
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                "共 ${products.size} 件商品",
                fontSize = 12.sp,
                color = Color(0xFF8E8E93),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp),
            ) {
                items(products, key = { it.id }) { product ->
                    ProductRow(product = product, onClick = { onProductClick(product.id) })
                    HorizontalDivider(color = Color(0xFFE5E5EA))
                }
            }
        }
    }
}
