@file:OptIn(ExperimentalMaterial3Api::class)

package com.buylater.ui.lists

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import com.buylater.ui.add.AddProductSheet
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.core.design.BudgetBar
import com.buylater.core.design.Dimens
import com.buylater.core.design.EmptyState
import com.buylater.core.design.GroupHeader
import com.buylater.core.design.ProductRow
import com.buylater.core.design.SkeletonRows
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.design.animation.fabEnter
import com.buylater.core.design.animation.fabExit
import com.buylater.core.design.animation.pressableClickable
import com.buylater.core.design.cardChrome
import com.buylater.core.design.parseColorHex
import com.buylater.core.theme.*
import com.buylater.domain.model.DEFAULT_LIST_ID
import com.buylater.domain.model.ListSortRule
import com.buylater.domain.model.ShoppingList
import com.buylater.domain.model.partitionDecisionDue

@Composable
fun ListDetailScreen(
    onBack: () -> Unit,
    onProductClick: (String) -> Unit,
    viewModel: ListDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val list = uiState.list
    val products = uiState.sortedProducts
    val partition = remember(products, uiState.festivals) {
        partitionDecisionDue(products, festivals = uiState.festivals)
    }
    var decisionExpanded by rememberSaveable { mutableStateOf(true) }
    var showAddProductSheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        list?.name ?: "清单详情",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = AppFg,
                    )
                },
                navigationIcon = {
                    Box(
                        modifier = Modifier
                            .size(Dimens.TopActionSize)
                            .clip(CircleShape)
                            .pressableClickable(onClick = onBack, haptic = false),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回",
                            tint = AppFg,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                },
                actions = {
                    if (list != null) {
                        Box(
                            modifier = Modifier
                                .size(Dimens.TopActionSize)
                                .clip(CircleShape)
                                .pressableClickable(onClick = viewModel::showEditSheet, haptic = false),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "编辑清单",
                                tint = AppFg,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AppWarmBg,
                ),
            )
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = list != null,
                enter = fabEnter(),
                exit = fabExit(),
            ) {
                FloatingActionButton(
                    onClick = { showAddProductSheet = true },
                    containerColor = AppFg,
                    contentColor = AppCardBg,
                    shape = CircleShape,
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = 0.dp,
                        pressedElevation = 0.dp,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "添加商品",
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        },
    ) { padding ->
        if (uiState.isLoading) {
            // 冷启动加载：骨架屏避免白屏（与商品概览页加载态一致）
            SkeletonRows(
                count = 5,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            )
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
                    productCount = uiState.productCount,
                    totalCurrentPrice = uiState.totalCurrentPrice,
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
                        val decisionProducts = partition.decision
                        // 其余商品保持清单自身排序规则（uiState.sortedProducts 原顺序），不按分区重排
                        val decisionIds = decisionProducts.map { it.id }.toSet()
                        val restProducts = products.filter { it.id !in decisionIds }

                        if (decisionProducts.isNotEmpty()) {
                            item(key = "header_decision") {
                                GroupHeader(
                                    title = "本周需决策",
                                    count = decisionProducts.size,
                                    expanded = decisionExpanded,
                                    onToggle = { decisionExpanded = !decisionExpanded },
                                )
                            }

                            if (decisionExpanded) {
                                decisionProducts.forEach { product ->
                                    item(key = product.id) {
                                        ProductRow(
                                            product = product,
                                            onClick = { onProductClick(product.id) },
                                            showDivider = false,
                                            // 展开/收起时列表项淡入淡出 + 位移，替代硬切
                                            modifier = Modifier.animateItem(
                                                fadeInSpec = AnimationTokens.fadeIn(),
                                                fadeOutSpec = AnimationTokens.tweenStandard(),
                                                placementSpec = AnimationTokens.springSettle(),
                                            ),
                                        )
                                    }
                                }
                            }

                            // 有决策分区时，为平铺的其余商品加一行小字标签
                            item(key = "label_all") {
                                Text(
                                    text = "其余",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AppFgMuted,
                                    modifier = Modifier.padding(top = 6.dp),
                                )
                            }
                        }

                        restProducts.forEach { product ->
                            item(key = product.id) {
                                ProductRow(
                                    product = product,
                                    onClick = { onProductClick(product.id) },
                                    showDivider = false,
                                    modifier = Modifier.animateItem(
                                        fadeInSpec = AnimationTokens.fadeIn(),
                                        fadeOutSpec = AnimationTokens.tweenStandard(),
                                        placementSpec = AnimationTokens.springSettle(),
                                    ),
                                )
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

    if (showAddProductSheet && list != null) {
        AddProductSheet(
            defaultListId = list.id,
            onDismiss = { showAddProductSheet = false },
        )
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
                        sortRule = ListSortRule.fromId(sortRuleId),
                        description = desc,
                    )
                )
            },
            // 默认清单不可删除（数据层另有保护，这里隐藏 UI 入口）
            onDelete = if (list.id == DEFAULT_LIST_ID) {
                null
            } else {
                {
                    viewModel.deleteList(list)
                    onBack()
                }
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

    Row(
        modifier = modifier
            .fillMaxWidth()
            .cardChrome()
            .padding(Dimens.CardPadding),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(IconTileCorner))
                .background(listColor.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = list.name.take(1),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = listColor,
            )
        }
        Text(
            text = "$productCount 件商品",
            style = MaterialTheme.typography.bodyMedium,
            color = AppFgSecondary,
        )
        if (list.budgetCap != null) {
            BudgetBar(
                percentage = budgetPercentage,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
