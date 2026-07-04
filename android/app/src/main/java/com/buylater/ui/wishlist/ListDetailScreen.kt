@file:OptIn(ExperimentalMaterial3Api::class)

package com.buylater.ui.wishlist

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.core.design.BudgetBar
import com.buylater.core.design.EmptyState
import com.buylater.core.design.ProductRow
import com.buylater.core.theme.*
import com.buylater.domain.model.Product
import com.buylater.domain.model.ShoppingList
import com.buylater.domain.model.UrgencyGroup
import com.buylater.domain.model.toUrgencyGroup
import com.buylater.domain.model.urgencyScore

@Composable
fun ListDetailScreen(
    listId: String,
    onBack: () -> Unit,
    onProductClick: (String) -> Unit,
    viewModel: ListDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(listId) { /* listId 用于触发 ViewModel 重建 */ }
    val list = uiState.list
    val products = remember(uiState.products, list?.sortRule) { viewModel.sortedProducts() }
    val grouped = remember(products) { groupProductsForList(products) }
    var expandedGroups by remember { mutableStateOf(setOf(UrgencyGroup.THIS_WEEK)) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(list?.name ?: "清单详情", fontSize = 17.sp, fontWeight = FontWeight.Medium) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回",
                            tint = AppFg,
                        )
                    }
                },
                actions = {
                    if (list != null) {
                        IconButton(onClick = viewModel::showEditSheet) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "编辑清单",
                                tint = AppFg,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AppWarmBg,
                ),
            )
        },
    ) { padding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = AppFg)
            }
        } else if (list == null) {
            EmptyState(
                icon = "🔍",
                message = "找不到该清单",
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AppWarmBg)
                    .padding(padding),
            ) {
                ListInfoHeader(
                    list = list,
                    productCount = products.size,
                    totalCurrentPrice = products.sumOf { it.currentPrice ?: 0.0 },
                    modifier = Modifier.padding(20.dp),
                )

                if (products.isEmpty()) {
                    EmptyState(
                        icon = "📭",
                        message = "这个清单还没有商品\n点击右下角 + 添加",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        UrgencyGroup.entries.forEach { group ->
                            val groupProducts = grouped[group] ?: emptyList()
                            if (groupProducts.isEmpty()) return@forEach

                            val expanded = group in expandedGroups

                            item(key = "header_${group.name}") {
                                GroupHeader(
                                    group = group,
                                    count = groupProducts.size,
                                    expanded = expanded,
                                    onToggle = {
                                        expandedGroups = if (expanded) expandedGroups - group else expandedGroups + group
                                    },
                                )
                            }

                            if (expanded) {
                                groupProducts.forEach { product ->
                                    item(key = product.id) {
                                        ProductRow(
                                            product = product,
                                            onClick = { onProductClick(product.id) },
                                            showDivider = false,
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                    }
                                }
                            }
                        }

                        item(key = "bottom_spacer") {
                            Spacer(modifier = Modifier.height(80.dp))
                        }
                    }
                }
            }
        }
    }

    if (uiState.showEditSheet && list != null) {
        AddEditListSheet(
            list = list,
            onDismiss = viewModel::dismissSheet,
            onSave = { name, color, budget, sortRuleId, desc ->
                viewModel.updateList(
                    list.copy(
                        name = name,
                        colorHex = color,
                        budgetCap = budget,
                        sortRule = com.buylater.domain.model.ListSortRule.fromId(sortRuleId),
                        description = desc,
                    )
                )
            },
            onDelete = {
                viewModel.deleteList(list)
                onBack()
            },
        )
    }
}

@Composable
private fun ListInfoHeader(
    list: ShoppingList,
    productCount: Int,
    totalCurrentPrice: Double,
    modifier: Modifier = Modifier,
) {
    val listColor = parseColorHex(list.colorHex)
    val budgetPercentage = list.budgetCap?.let { (totalCurrentPrice / it * 100).toInt().coerceIn(0, 100) } ?: 0

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(CardCorner))
            .background(AppCardBg)
            .border(1.dp, AppBorder, RoundedCornerShape(CardCorner))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(listColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Text("📝", fontSize = 24.sp)
            }
            Column {
                Text(
                    text = list.name,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = AppFg,
                )
                Text(
                    text = "$productCount 件商品",
                    fontSize = 13.sp,
                    color = AppFgMuted,
                )
            }
        }

        if (!list.description.isNullOrBlank()) {
            Text(
                text = list.description,
                fontSize = 14.sp,
                color = AppFgSecondary,
                lineHeight = 22.sp,
            )
        }

        if (list.budgetCap != null) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "当前总价 ¥${String.format("%.2f", totalCurrentPrice)}",
                        fontSize = 14.sp,
                        color = AppFgSecondary,
                    )
                    Text(
                        text = "预算 ¥${String.format("%.0f", list.budgetCap)}",
                        fontSize = 14.sp,
                        color = AppFgMuted,
                    )
                }
                BudgetBar(percentage = budgetPercentage)
            }
        }
    }
}

@Composable
private fun GroupHeader(
    group: UrgencyGroup,
    count: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(CardCorner))
            .background(AppCardBg)
            .border(1.dp, AppBorder, RoundedCornerShape(CardCorner))
            .clickable(onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(
                text = group.title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = AppFg,
            )
            Text(
                text = "${count} 件 · ${group.description}",
                fontSize = 12.sp,
                color = AppFgMuted,
            )
        }
        Icon(
            imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
            contentDescription = if (expanded) "折叠" else "展开",
            tint = AppFgMuted,
            modifier = Modifier.size(20.dp),
        )
    }
}

/**
 * 对清单详情页的商品按决策紧迫度分组。
 */
private fun groupProductsForList(products: List<Product>): Map<UrgencyGroup, List<Product>> {
    val groups = products.groupBy { it.toUrgencyGroup() }
    return UrgencyGroup.entries.associateWith { group ->
        groups[group]?.sortedByDescending { it.urgencyScore() } ?: emptyList()
    }
}
