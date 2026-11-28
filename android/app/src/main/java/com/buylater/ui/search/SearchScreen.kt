@file:OptIn(ExperimentalFoundationApi::class)

package com.buylater.ui.search

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import com.buylater.R
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.core.design.AppSearchBar
import com.buylater.core.design.Dimens
import com.buylater.core.design.ProductRow
import com.buylater.core.design.SelectablePill
import com.buylater.core.design.SkeletonRows
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.design.animation.pressableClickable
import com.buylater.core.design.cardChrome
import com.buylater.core.design.parseColorHex
import com.buylater.core.theme.*
import com.buylater.core.util.firstDisplayChar
import com.buylater.domain.model.ShoppingList

@Composable
fun SearchScreen(
    onProductClick: (String) -> Unit,
    onListClick: (String) -> Unit,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val focusRequester = remember { FocusRequester() }

    Column(modifier = Modifier.fillMaxSize().background(AppWarmBg)) {
        AppSearchBar(
            query = uiState.query,
            onQueryChange = viewModel::onQueryChange,
            placeholder = "搜索商品或清单...",
            onClear = {
                viewModel.onQueryChange("")
                focusRequester.requestFocus()
            },
            focusRequester = focusRequester,
            modifier = Modifier.padding(start = 20.dp, top = 10.dp, end = 20.dp, bottom = 2.dp),
        )

        when {
            uiState.isLoading -> SkeletonRows(
                count = 5,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            )
            uiState.query.isBlank() -> {
                if (uiState.history.isNotEmpty()) {
                    SearchHistorySection(
                        history = uiState.history,
                        onTagClick = viewModel::onQueryChange,
                        onClear = viewModel::clearHistory,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                } else {
                    SearchEmptyState(
                        title = "输入关键词",
                        subtitle = "搜索商品和清单",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                }
            }
            uiState.matchedProducts.isEmpty() && uiState.matchedLists.isEmpty() -> SearchEmptyState(
                title = "未找到相关结果",
                subtitle = "换个关键词试试",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
            else -> SearchResults(
                uiState = uiState,
                onProductClick = { id ->
                    viewModel.saveCurrentQuery()
                    onProductClick(id)
                },
                onListClick = { id ->
                    viewModel.saveCurrentQuery()
                    onListClick(id)
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SearchResults(
    uiState: SearchUiState,
    onProductClick: (String) -> Unit,
    onListClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (uiState.matchedLists.isNotEmpty()) {
            item(key = "header_lists") {
                SearchSectionHeader(title = "清单", count = uiState.matchedLists.size)
            }
            items(
                items = uiState.matchedLists,
                key = { "list_${it.id}" },
            ) { list ->
                ListResultRow(
                    list = list,
                    productCount = uiState.listProductCounts[list.id] ?: 0,
                    onClick = { onListClick(list.id) },
                    modifier = Modifier.animateItem(
                        fadeInSpec = AnimationTokens.fadeIn(),
                        fadeOutSpec = AnimationTokens.tweenStandard(),
                        placementSpec = AnimationTokens.springSettle(),
                    ),
                )
            }
        }

        if (uiState.matchedProducts.isNotEmpty()) {
            item(key = "header_products") {
                SearchSectionHeader(title = "商品", count = uiState.matchedProducts.size)
            }
            items(
                items = uiState.matchedProducts,
                key = { "product_${it.id}" },
            ) { product ->
                ProductRow(
                    product = product,
                    onClick = { onProductClick(product.id) },
                    showDivider = false,
                    prototypeStyle = true,
                    rowPadding = PaddingValues(
                        horizontal = Dimens.ProductRowHorizontalPadding,
                        vertical = Dimens.ProductRowVerticalPadding,
                    ),
                    modifier = Modifier.animateItem(
                        fadeInSpec = AnimationTokens.fadeIn(),
                        fadeOutSpec = AnimationTokens.tweenStandard(),
                        placementSpec = AnimationTokens.springSettle(),
                    ),
                )
            }
        }

        item(key = "bottom_spacer") {
            // 悬浮 dock 遮挡区留白（见 Dimens.BottomDockClearance）
            Spacer(modifier = Modifier.height(Dimens.BottomDockClearance))
        }
    }
}

@Composable
private fun SearchHistorySection(
    history: List<String>,
    onTagClick: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.verticalScroll(rememberScrollState()).padding(20.dp).padding(bottom = Dimens.BottomDockClearance)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "最近搜索",
                style = MaterialTheme.typography.titleSmall,
                color = AppFgMuted,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "清空",
                style = MaterialTheme.typography.labelMedium,
                color = AppFgMuted,
                modifier = Modifier.sizeIn(minWidth = Dimens.TouchTarget, minHeight = Dimens.TouchTarget).pressableClickable(onClick = onClear, haptic = false).wrapContentHeight(),
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            history.forEach { term ->
                SelectablePill(
                    label = term,
                    selected = false,
                    onClick = { onTagClick(term) },
                    variant = com.buylater.core.design.SelectablePillVariant.OUTLINED,
                )
            }
        }
    }
}

@Composable
private fun SearchSectionHeader(title: String, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 2.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = AppSectionHeader,
            color = AppFg,
        )
        Text(
            text = count.toString(),
            style = AppNumLabel,
            color = AppFgSecondary,
        )
    }
}

@Composable
private fun SearchEmptyState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .cardChrome()
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = AppFg,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = AppFgSecondary,
            )
        }
    }
}

/** 清单搜索结果行：色块首字 + 名称 + 商品数，外壳与色块圆角同清单卡片（cardChrome + IconTileCorner）。 */
@Composable
private fun ListResultRow(
    list: ShoppingList,
    productCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listColor = parseColorHex(list.colorHex)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .cardChrome()
            .pressableClickable(onClick = onClick, haptic = false)
            .padding(
                horizontal = Dimens.ProductRowHorizontalPadding,
                vertical = Dimens.ProductRowVerticalPadding,
            ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(IconTileCorner))
                .background(listColor.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = firstDisplayChar(list.name),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = listColor,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = list.name,
                style = MaterialTheme.typography.titleMedium,
                color = AppFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "$productCount 件商品",
                style = MaterialTheme.typography.bodySmall,
                color = AppFgMuted,
            )
        }
        Image(
            painter = painterResource(id = R.drawable.ic_chevron_right),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            colorFilter = ColorFilter.tint(AppFgMuted),
        )
    }
}
