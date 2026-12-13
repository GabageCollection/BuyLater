@file:OptIn(ExperimentalMaterial3Api::class)

package com.buylater.ui.lists

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.R
import com.buylater.core.design.*
import com.buylater.core.design.animation.fabEnter
import com.buylater.core.design.animation.fabExit
import com.buylater.core.theme.*
import com.buylater.core.util.formatPrice
import com.buylater.domain.model.DEFAULT_LIST_ID
import com.buylater.domain.model.ListSortRule
import com.buylater.domain.model.ShoppingList
import com.buylater.ui.add.AddProductSheet

@Composable
fun ListDetailScreen(
    onBack: () -> Unit,
    onProductClick: (String) -> Unit,
    viewModel: ListDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listSaveState by viewModel.listSaveState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.deleted) { if (uiState.deleted) onBack() }
    androidx.activity.compose.BackHandler(enabled = listSaveState.isSaving) {}

    LaunchedEffect(Unit) {
        viewModel.quickBoughtEvents.collect { event ->
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = "撤销",
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.undoQuickBought(event.originalProduct)
            }
        }
    }

    val list = uiState.list
    val products = uiState.sortedProducts
    var showAddProductSheet by remember { mutableStateOf(false) }

    // 清单真的存下去之后才关闭编辑弹窗；写入失败时弹窗保留并展示原因
    LaunchedEffect(listSaveState.saved) {
        if (listSaveState.saved) viewModel.dismissSheet()
    }

    Scaffold(
        containerColor = AppWarmBg,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        },
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (list != null) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .background(parseColorHex(list.colorHex), CircleShape),
                            )
                        }
                        Text(
                            list?.name ?: "清单详情",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = AppFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                navigationIcon = {
                    AppBackButton(onClick = { if (!listSaveState.isSaving) onBack() })
                },
                actions = {
                    if (list != null) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(end = 12.dp),
                        ) {
                            Box {
                                TopIconButton(
                                    icon = R.drawable.ic_filter,
                                    contentDescription = "筛选商品",
                                    active = uiState.hasFilter,
                                    onClick = viewModel::showFilterSheet,
                                )
                                FilterCountBadge(
                                    count = uiState.activeFilterCount,
                                    modifier = Modifier.align(Alignment.TopEnd),
                                )
                            }
                            TopIconButton(
                                icon = R.drawable.ic_edit,
                                contentDescription = "编辑清单",
                                active = false,
                                onClick = viewModel::showEditSheet,
                            )
                        }
                    }
                },
                // 根 NavHost 已按状态栏高度让出顶部间距，这里再消耗一次会多出一整条状态栏的空白
                windowInsets = WindowInsets(0, 0, 0, 0),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AppWarmBg,
                    scrolledContainerColor = AppWarmBg,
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
                    modifier = Modifier.size(Dimens.FabSize),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_add),
                        contentDescription = "添加商品",
                        modifier = Modifier.size(20.dp),
                        colorFilter = ColorFilter.tint(AppCardBg),
                    )
                }
            }
        },
    ) { padding ->
        if (uiState.isLoading) {
            SkeletonRows(
                count = 5,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            )
        } else if (list == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 20.dp, vertical = 20.dp),
            ) {
                SwissEmptyCard(
                    title = "找不到该清单",
                    subtitle = "它可能已经被删除，请返回重新选择。",
                    accentColor = AppFgMuted,
                )
            }
        } else {
            val needCount = uiState.products.count { it.intent == com.buylater.domain.model.PurchaseIntent.NEED }
            val wantCount = uiState.products.size - needCount

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AppWarmBg)
                    .padding(padding),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.Top,
            ) {
                item(key = "list_info") {
                    ListInfoHeader(
                        list = list,
                        productCount = uiState.productCount,
                        needCount = needCount,
                        wantCount = wantCount,
                        totalCurrentPrice = uiState.totalCurrentPrice,
                        unknownPriceCount = uiState.unknownPriceCount,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }

                item(key = "list_controls") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SelectablePill(
                                label = "活跃 ${uiState.productCount}",
                                selected = !uiState.showHistory,
                                onClick = { if (uiState.showHistory) viewModel.toggleHistory() },
                            )
                            SelectablePill(
                                label = "历史 ${uiState.historyProducts.size}",
                                selected = uiState.showHistory,
                                onClick = { if (!uiState.showHistory) viewModel.toggleHistory() },
                            )
                        }
                        var sortExpanded by remember { mutableStateOf(false) }
                        Box {
                            SelectablePill(
                                label = uiState.activeSortRule.displayName,
                                selected = uiState.sortOverride != null,
                                onClick = { sortExpanded = true },
                            )
                            DropdownMenu(
                                expanded = sortExpanded,
                                onDismissRequest = { sortExpanded = false },
                                containerColor = AppCardBg,
                            ) {
                                ListSortRule.entries.forEach { rule ->
                                    val isCurrent = rule == uiState.activeSortRule
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = rule.displayName,
                                                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                                                color = if (isCurrent) AppFg else AppFgSecondary,
                                            )
                                        },
                                        onClick = {
                                            viewModel.setSort(rule)
                                            sortExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                uiState.actionError?.let { err ->
                    item(key = "list_action_error") {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = AppDestructive,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                }

                if (products.isEmpty()) {
                    item(key = "empty") {
                        val (emptyTitle, emptyMessage, accent) = when {
                            uiState.showHistory && uiState.historyProducts.isEmpty() ->
                                Triple("还没有历史记录", "在这份清单里买下或放弃的商品会收在这里。", AppFgMuted)
                            uiState.showHistory ->
                                Triple("没有匹配的历史记录", "试试调整右上角筛选条件。", AppFgMuted)
                            uiState.products.isEmpty() ->
                                Triple("这个清单还没有活跃商品", "点右下角 + 快速记一件，刚需和愿望都会归拢在这里。", parseColorHex(list.colorHex))
                            else ->
                                Triple("没有符合筛选条件的商品", "试试调整右上角筛选条件。", parseColorHex(list.colorHex))
                        }
                        SwissEmptyCard(
                            title = emptyTitle,
                            subtitle = emptyMessage,
                            accentColor = accent,
                        )
                    }
                } else if (uiState.showHistory) {
                    groupedListItems(
                        items = products,
                        key = { "history-${it.id}" },
                    ) { product ->
                        HistoryRecordRow(
                            product = product,
                            onClick = { onProductClick(product.id) },
                        )
                    }
                } else {
                    // 活跃模式：按双轨分区展示（需要买 → 该做决定了 → 缓一缓）
                    if (uiState.needProducts.isNotEmpty()) {
                        item(key = "header_need") {
                            ListSectionLabel(
                                text = "需要买 · ${uiState.needProducts.size} 件",
                                color = AppNeedAccent,
                                topPadding = 2.dp,
                            )
                        }
                        groupedListItems(
                            items = uiState.needProducts,
                            key = { "need-${it.id}" },
                        ) { product ->
                            NeedCheckRow(
                                product = product,
                                listLabel = null,
                                onToggleBought = { viewModel.quickMarkBought(product) },
                                onClick = { onProductClick(product.id) },
                                enabled = product.id !in uiState.busyProductIds,
                            )
                        }
                    }

                    if (uiState.wantDecisionProducts.isNotEmpty()) {
                        item(key = "header_want_decision") {
                            ListSectionLabel(
                                text = "该做决定了 · ${uiState.wantDecisionProducts.size} 件",
                                color = AppWantAccent,
                                topPadding = if (uiState.needProducts.isNotEmpty()) 14.dp else 2.dp,
                            )
                        }
                        groupedListItems(
                            items = uiState.wantDecisionProducts,
                            key = { "want-decision-${it.id}" },
                        ) { product ->
                            WantItemRow(
                                product = product,
                                festivals = uiState.festivals,
                                listLabel = null,
                                onClick = { onProductClick(product.id) },
                            )
                        }
                    }

                    if (uiState.wantWaitingProducts.isNotEmpty()) {
                        item(key = "header_want_waiting") {
                            ListSectionLabel(
                                text = "再想想 · ${uiState.wantWaitingProducts.size} 件",
                                color = AppFgSecondary,
                                topPadding = if (uiState.needProducts.isNotEmpty() || uiState.wantDecisionProducts.isNotEmpty()) 14.dp else 2.dp,
                            )
                        }
                        groupedListItems(
                            items = uiState.wantWaitingProducts,
                            key = { "want-waiting-${it.id}" },
                        ) { product ->
                            WantItemRow(
                                product = product,
                                festivals = uiState.festivals,
                                listLabel = null,
                                onClick = { onProductClick(product.id) },
                            )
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

    if (uiState.showFilterSheet && list != null) {
        ListFilterSheet(
            categories = uiState.categories,
            activePriority = uiState.activePriorityFilter,
            activeCategoryId = uiState.activeCategoryFilter,
            onDismiss = viewModel::dismissFilterSheet,
            onPrioritySelected = viewModel::onPriorityFilter,
            onCategorySelected = viewModel::onCategoryFilter,
            onClear = viewModel::clearFilters,
        )
    }

    if (uiState.showEditSheet && list != null) {
        AddEditListSheet(
            list = list,
            onDismiss = viewModel::dismissSheet,
            isSaving = listSaveState.isSaving,
            saveError = listSaveState.error,
            onSave = { input ->
                viewModel.updateList(
                    list.copy(
                        name = input.name,
                        colorHex = input.colorHex,
                        budgetCap = input.budgetCap,
                        sortRule = ListSortRule.fromId(input.sortRuleId),
                        description = input.description,
                    )
                )
            },
            // 默认清单不可删除（数据层另有保护，这里隐藏 UI 入口）
            onDelete = if (list.id == DEFAULT_LIST_ID) {
                null
            } else {
                {
                    viewModel.deleteList(list)
                }
            },
        )
    }
}

@Composable
private fun ListSectionLabel(
    text: String,
    color: androidx.compose.ui.graphics.Color,
    topPadding: androidx.compose.ui.unit.Dp,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = color,
        modifier = Modifier.padding(top = topPadding, bottom = 8.dp),
    )
}

@Composable
private fun ListInfoHeader(
    list: ShoppingList,
    productCount: Int,
    needCount: Int,
    wantCount: Int,
    totalCurrentPrice: Double,
    modifier: Modifier = Modifier,
    unknownPriceCount: Int = 0,
) {
    val cap = list.budgetCap
    val percentage = when {
        cap == null || cap <= 0 -> if (totalCurrentPrice > 0 && cap != null) 100 else 0
        else -> (totalCurrentPrice / cap * 100).coerceIn(0.0, 100.0).toInt()
    }
    val isOverBudget = cap != null && totalCurrentPrice > cap
    Column(
        modifier = modifier
            .fillMaxWidth()
            .cardChrome()
            .padding(Dimens.CardPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (productCount == 0) "暂无活跃商品" else "活跃 $productCount 件",
                style = AppNumLabel,
                color = AppFgSecondary,
            )
            if (productCount > 0) {
                Text(
                    text = "需要买 $needCount · 再想想 $wantCount",
                    style = AppNumLabel,
                    color = AppFgMuted,
                )
            }
        }
        list.description?.takeIf { it.isNotBlank() }?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = AppFgSecondary)
        }
        Text(
            text = if (unknownPriceCount == productCount && productCount > 0) {
                "计划金额待补充"
            } else {
                "已计划 ${formatPrice(totalCurrentPrice)}"
            },
            style = AppNumValue,
            fontWeight = FontWeight.SemiBold,
            color = AppFg,
        )
        if (unknownPriceCount > 0) {
            Text(
                "$unknownPriceCount 件尚未填写价格，不计入已知金额",
                style = AppNumLabel,
                color = AppFgMuted,
            )
        }
        if (cap != null) {
            Text(
                text = "预算 ${formatPrice(cap)}" + if (isOverBudget) {
                    " · 超出 ${formatPrice(totalCurrentPrice - cap)}"
                } else {
                    " · 剩余 ${formatPrice(cap - totalCurrentPrice)}"
                },
                style = AppNumLabel,
                fontWeight = if (isOverBudget) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isOverBudget) AppDestructive else AppFgSecondary,
            )
            BudgetBar(percentage)
        }
    }
}
