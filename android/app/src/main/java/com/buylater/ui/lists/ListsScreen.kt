package com.buylater.ui.lists

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.R
import com.buylater.core.design.AppSearchBar
import com.buylater.core.design.Dimens
import com.buylater.core.design.TopIconButton
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.theme.*
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductAction
import com.buylater.domain.model.PurchaseIntent
import com.buylater.ui.add.AppTextField
import com.buylater.ui.add.PurchaseDialog
import com.buylater.ui.lists.components.DualTrackHomeView

@Composable
fun ListsScreen(
    onListClick: (String) -> Unit,
    onProductClick: (String) -> Unit,
    onCreateListClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onSelectedIntentChanged: (PurchaseIntent) -> Unit = {},
    viewModel: ListsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var pendingPurchase by remember { mutableStateOf<Product?>(null) }
    var pendingAbandon by remember { mutableStateOf<Product?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.selectedIntent) {
        onSelectedIntentChanged(uiState.selectedIntent)
    }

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

    LaunchedEffect(Unit) {
        viewModel.decisionFeedbackEvents.collect { message ->
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short,
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(AppWarmBg)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 极简顶栏：标题 + 原地搜索开关 + 设置
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "清单", style = AppPageTitle, color = AppFg)
                }
                TopIconButton(
                    icon = R.drawable.ic_search,
                    contentDescription = if (uiState.isSearchOpen) "关闭搜索" else "搜索清单",
                    active = uiState.isSearchOpen || uiState.searchQuery.isNotBlank(),
                    onClick = viewModel::toggleSearch,
                )
                TopIconButton(
                    icon = R.drawable.ic_settings,
                    contentDescription = "设置",
                    active = false,
                    onClick = onSettingsClick,
                )
            }

            AnimatedVisibility(
                visible = uiState.isSearchOpen,
                enter = expandVertically(AnimationTokens.enter()) + fadeIn(AnimationTokens.fadeIn()),
                exit = shrinkVertically(AnimationTokens.exit()) + fadeOut(AnimationTokens.tweenStandard()),
            ) {
                Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                    AppSearchBar(
                        query = uiState.searchQuery,
                        onQueryChange = viewModel::onSearchQueryChange,
                        placeholder = "搜商品名、备注、平台…",
                    )
                }
            }

            DualTrackHomeView(
                uiState = uiState,
                onSelectIntent = viewModel::selectIntent,
                onSelectListFilter = viewModel::selectListFilter,
                onOpenListDetail = onListClick,
                onCreateListClick = onCreateListClick,
                onProductClick = onProductClick,
                onQuickBought = viewModel::quickMarkBought,
                onCoolAgain = { viewModel.decide(it, ProductAction.CoolAgain) },
                onBuy = { pendingPurchase = it },
                onAbandon = { pendingAbandon = it },
                onToggleFestivalFilter = viewModel::toggleFestivalFilter,
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = Dimens.BottomDockClearance - 20.dp),
        )
    }

    pendingPurchase?.let { product ->
        PurchaseDialog(
            product = product,
            isSaving = product.id in uiState.busyProductIds,
            error = uiState.actionError,
            onDismiss = { pendingPurchase = null },
            onConfirm = { price -> viewModel.decide(product, ProductAction.MarkAsBought, price) },
        )
        LaunchedEffect(uiState.wantDecisionProducts, uiState.busyProductIds) {
            if (product.id !in uiState.busyProductIds &&
                uiState.actionError == null &&
                uiState.wantDecisionProducts.none { it.id == product.id }
            ) pendingPurchase = null
        }
    }

    pendingAbandon?.let { product ->
        val isSaving = product.id in uiState.busyProductIds
        var reason by remember(product.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { if (!isSaving) pendingAbandon = null },
            title = { Text("确认放弃「${product.title}」？", color = AppFg) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "放弃后将移入「记录」页并计入理性复盘，随时可重新加入。",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppFgSecondary,
                    )
                    AppTextField(
                        value = reason,
                        onValueChange = { if (!isSaving) reason = it },
                        placeholder = "放弃原因（可选，如：不急需、已有替代）",
                    )
                    uiState.actionError?.let { err ->
                        Text(err, style = MaterialTheme.typography.bodySmall, color = AppDestructive)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isSaving,
                    onClick = {
                        viewModel.decide(
                            product = product,
                            action = ProductAction.Abandon,
                            abandonReason = reason.trim().takeIf { it.isNotBlank() },
                        )
                    },
                ) { Text("确认放弃", color = AppWantAccent) }
            },
            dismissButton = {
                TextButton(
                    enabled = !isSaving,
                    onClick = { pendingAbandon = null },
                ) { Text("取消", color = AppFgSecondary) }
            },
            containerColor = AppCardBg,
        )
        LaunchedEffect(uiState.wantDecisionProducts, uiState.busyProductIds) {
            if (product.id !in uiState.busyProductIds &&
                uiState.actionError == null &&
                uiState.wantDecisionProducts.none { it.id == product.id }
            ) pendingAbandon = null
        }
    }
}
