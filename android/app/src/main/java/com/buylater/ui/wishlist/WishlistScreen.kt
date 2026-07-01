package com.buylater.ui.wishlist

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.core.design.AppSearchBar
import com.buylater.core.design.EmptyState
import com.buylater.core.design.ProductRow
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.theme.BuyLaterAccent
import com.buylater.core.theme.BuyLaterInputBorder
import com.buylater.core.theme.BuyLaterMuted
import com.buylater.ui.wishlist.components.FilterSection

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WishlistScreen(
    onProductClick: (String) -> Unit = {},
    viewModel: WishlistViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showSortMenu by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        // 头部：标题 + 排序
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
                    border = BorderStroke(1.dp, BuyLaterInputBorder),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = BuyLaterAccent,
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
                            text = {
                                Text(
                                    option.displayName,
                                    fontWeight = if (uiState.sortOption == option) FontWeight.SemiBold
                                        else FontWeight.Normal,
                                )
                            },
                            onClick = {
                                viewModel.onSortChange(option)
                                showSortMenu = false
                            },
                        )
                    }
                }
            }
        }

        // 搜索栏
        AppSearchBar(
            query = uiState.searchQuery,
            onQueryChange = viewModel::onSearch,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        )

        // 筛选栏
        FilterSection(
            activeStatus = uiState.activeStatusFilter,
            activeCategory = uiState.activeCategoryFilter,
            activeFestival = uiState.activeFestivalFilter,
            activeSeries = uiState.activeSeriesFilter,
            priceReachedOnly = uiState.priceReachedOnly,
            onStatusSelected = viewModel::onStatusFilter,
            onCategorySelected = viewModel::onCategoryFilter,
            onFestivalSelected = viewModel::onFestivalFilter,
            onSeriesSelected = viewModel::onSeriesFilter,
            onPriceReachedChanged = viewModel::onPriceReachedFilter,
            modifier = Modifier.padding(top = 8.dp),
        )

        // 列表头部计数
        val products = uiState.filteredProducts
        if (products.isNotEmpty()) {
            Text(
                "共 ${products.size} 件商品",
                fontSize = 12.sp,
                color = BuyLaterMuted,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }

        // 商品列表 / 空状态（使用 weight 避免测量异常）
        if (products.isEmpty()) {
            EmptyState(
                icon = "📭",
                message = if (uiState.allProducts.isEmpty()) "还没有添加商品\n点右下角 + 开始吧" else "没有匹配的商品",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
            ) {
                items(
                    items = products,
                    key = { it.id },
                ) { product ->
                    ProductRow(
                        product = product,
                        onClick = { onProductClick(product.id) },
                        modifier = Modifier.animateItemPlacement(
                            animationSpec = AnimationTokens.tweenEmphasized(),
                        ),
                    )
                }
            }
        }
    }
}
