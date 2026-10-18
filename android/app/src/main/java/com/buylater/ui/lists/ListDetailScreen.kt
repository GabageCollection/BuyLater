@file:OptIn(ExperimentalMaterial3Api::class)

package com.buylater.ui.lists

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.buylater.ui.add.AddProductSheet
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.R
import com.buylater.core.design.AppBackButton
import com.buylater.core.design.BudgetBar
import com.buylater.core.design.Dimens
import com.buylater.core.design.EmptyState
import com.buylater.core.design.FilterCountBadge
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
import com.buylater.core.util.formatPrice
import com.buylater.core.util.firstDisplayChar
import com.buylater.domain.model.DEFAULT_LIST_ID
import com.buylater.domain.model.ListSortRule
import com.buylater.domain.model.ShoppingList
import com.buylater.domain.model.partitionDecisionDueWith

@Composable
fun ListDetailScreen(
    onBack: () -> Unit,
    onProductClick: (String) -> Unit,
    viewModel: ListDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listSaveState by viewModel.listSaveState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState.deleted) { if (uiState.deleted) onBack() }
    androidx.activity.compose.BackHandler(enabled = listSaveState.isSaving) {}
    val list = uiState.list
    val products = uiState.sortedProducts
    // 分组仍按"本周需决策 / 其余"，但组内顺序沿用清单自己的排序规则，
    // 否则用户选了"按价格从高到低"后，决策组内会退回默认的创建时间顺序。
    val partition = remember(products, uiState.festivals, list?.sortRule, uiState.sortOverride) {
        partitionDecisionDueWith(
            products = products,
            order = { (uiState.sortOverride ?: list?.sortRule ?: ListSortRule.CREATED_DESC).sort(it) },
            festivals = uiState.festivals,
        )
    }
    var decisionExpanded by rememberSaveable { mutableStateOf(true) }
    var showAddProductSheet by remember { mutableStateOf(false) }

    // 清单真的存下去之后才关闭编辑弹窗；写入失败时弹窗保留并展示原因
    LaunchedEffect(listSaveState.saved) {
        if (listSaveState.saved) viewModel.dismissSheet()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        list?.name ?: "清单详情",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = AppFg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    AppBackButton(onClick = { if (!listSaveState.isSaving) onBack() })
                },
                actions = {
                    if (list != null) {
                        Box {
                            Box(
                                modifier = Modifier
                                    .size(Dimens.TopActionSize)
                                    .clip(CircleShape)
                                    .pressableClickable(onClick = viewModel::showFilterSheet, haptic = false),
                                contentAlignment = Alignment.Center,
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_filter),
                                    contentDescription = "筛选商品",
                                    modifier = Modifier.size(22.dp),
                                    colorFilter = ColorFilter.tint(
                                        if (uiState.hasFilter) AppFg else AppFgMuted,
                                    ),
                                )
                            }
                            FilterCountBadge(
                                count = uiState.activeFilterCount,
                                modifier = Modifier.align(Alignment.TopEnd),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(Dimens.TopActionSize)
                                .clip(CircleShape)
                                .pressableClickable(onClick = viewModel::showEditSheet, haptic = false),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_edit),
                                contentDescription = "编辑清单",
                                modifier = Modifier.size(22.dp),
                                colorFilter = ColorFilter.tint(AppFg),
                            )
                        }
                    }
                },
                // 根 NavHost 已按状态栏高度让出顶部间距，这里再消耗一次会多出一整条状态栏的空白
                windowInsets = WindowInsets(0, 0, 0, 0),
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
            EmptyState(
                icon = "🔍",
                title = "找不到该清单",
                message = "它可能已经被删除",
                carded = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(padding)
                    .padding(horizontal = 20.dp, vertical = 20.dp),
            )
        } else {
            // 两组都已按清单排序规则排好（见 partitionDecisionDueWith），无需再重排
            val decisionProducts = partition.decision
            val restProducts = partition.rest

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AppWarmBg)
                    .padding(padding),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 130.dp),
                verticalArrangement = Arrangement.spacedBy(Dimens.ProductListItemSpacing),
            ) {
                item(key = "list_info") {
                    ListInfoHeader(
                        list = list,
                        productCount = uiState.productCount,
                        totalCurrentPrice = uiState.totalCurrentPrice,
                        unknownPriceCount = uiState.unknownPriceCount,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }

                item(key = "list_controls") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = viewModel::toggleHistory) {
                            Text(if (uiState.showHistory) "返回活跃计划" else "查看历史 · ${uiState.historyProducts.size} 件")
                        }
                        var expanded by remember { mutableStateOf(false) }
                        Box {
                            TextButton(onClick = { expanded = true }) { Text("排序") }
                            DropdownMenu(expanded, { expanded = false }) {
                                ListSortRule.entries.forEach { rule -> DropdownMenuItem(text = { Text(rule.displayName) },
                                    onClick = { viewModel.setSort(rule); expanded = false }) }
                            }
                        }
                    }
                }
                if (products.isEmpty()) {
                    item(key = "empty") {
                        EmptyState(
                            icon = "",
                            title = if (uiState.showHistory) "没有匹配的历史记录" else if (uiState.products.isEmpty()) "这个清单还没有活跃计划" else "没有符合筛选条件的商品",
                            message = if (uiState.products.isEmpty()) "点击右下角 + 添加" else "试试调整筛选条件",
                            carded = true,
                            modifier = Modifier.fillMaxWidth().height(120.dp),
                        )
                    }
                } else {
                    if (decisionProducts.isNotEmpty()) {
                        item(key = "header_decision") {
                            GroupHeader(
                                title = "待决策",
                                count = decisionProducts.size,
                                expanded = decisionExpanded,
                                onToggle = { decisionExpanded = !decisionExpanded },
                                carded = false,
                            )
                        }

                        if (decisionExpanded) {
                            decisionProducts.forEach { product ->
                                item(key = product.id) {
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
                        }
                    }

                    if (decisionProducts.isNotEmpty() && restProducts.isNotEmpty()) {
                        item(key = "label_all") {
                            Text(
                                text = "其余",
                                style = MaterialTheme.typography.bodySmall,
                                color = AppFgSecondary,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                    }

                    restProducts.forEach { product ->
                        item(key = product.id) {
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
private fun ListInfoHeader(
    list: ShoppingList, productCount: Int, totalCurrentPrice: Double,
    unknownPriceCount: Int = 0, modifier: Modifier = Modifier,
) {
    val cap = list.budgetCap
    val percentage = when { cap == null || cap <= 0 -> if (totalCurrentPrice > 0 && cap != null) 100 else 0
        else -> (totalCurrentPrice / cap * 100).coerceIn(0.0, 100.0).toInt() }
    Column(modifier.fillMaxWidth().cardChrome().padding(Dimens.CardPadding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("活跃 $productCount 件", style = AppNumLabel, color = AppFgSecondary)
        list.description?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = AppFgSecondary) }
        Text(if (unknownPriceCount == productCount && productCount > 0) "计划金额待补充" else "已计划 ${formatPrice(totalCurrentPrice)}",
            style = AppNumValue, color = AppFg)
        if (unknownPriceCount > 0) Text("$unknownPriceCount 件尚未填写价格，不计入已知金额", style = AppNumLabel, color = AppFgSecondary)
        if (cap != null) {
            Text("预算 ${formatPrice(cap)}" + if (totalCurrentPrice > cap) " · 超出 ${formatPrice(totalCurrentPrice - cap)}" else " · 剩余 ${formatPrice(cap - totalCurrentPrice)}",
                style = AppNumValue, color = if (totalCurrentPrice > cap) AppAccentStrong else AppFgSecondary)
            BudgetBar(percentage)
        }
        Text("计划价优先使用目标价，未填则使用当前价", style = MaterialTheme.typography.bodySmall, color = AppFgSecondary)
    }
}
