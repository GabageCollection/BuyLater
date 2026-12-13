package com.buylater.ui.detail

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.core.design.AppBackButton
import com.buylater.core.design.Dimens
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.theme.*
import com.buylater.core.util.formatEventPrice
import com.buylater.core.util.validatePriceInput
import com.buylater.domain.model.PurchaseIntent
import com.buylater.domain.model.getAvailableActions
import com.buylater.domain.model.getProductStatus
import com.buylater.domain.model.isTerminal
import com.buylater.ui.add.AppTextField
import com.buylater.ui.detail.components.DetailActionBar
import com.buylater.ui.detail.components.ProductDetailSkeleton
import java.time.Instant
import com.buylater.ui.add.PurchaseDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
    productId: String,
    onBack: () -> Unit,
    onListClick: (String) -> Unit,
    viewModel: ProductDetailViewModel = hiltViewModel(),
) {
    LaunchedEffect(productId) { viewModel.loadProduct(productId) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    androidx.activity.compose.BackHandler(enabled = uiState.isActionRunning || uiState.isSavingEdit) {}
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { viewModel.events.collect { snackbarHostState.showSnackbar(it) } }

    val now = uiState.now
    LaunchedEffect(uiState.deleted) { if (uiState.deleted) onBack() }
    val product = remember(uiState.product, uiState.availableFestivals, now) {
        uiState.product?.let { it.copy(status = getProductStatus(it, now, uiState.availableFestivals)) }
    }
    val actions = remember(uiState.product, uiState.availableFestivals, now) {
        uiState.product?.let { getAvailableActions(it, now, uiState.availableFestivals) } ?: emptyList()
    }
    val showContent = !uiState.isLoading && uiState.errorMessage == null && product != null

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopAppBar(
                title = {},
                navigationIcon = {
                    AppBackButton(onClick = { if (!uiState.isActionRunning && !uiState.isSavingEdit) onBack() })
                },
                actions = {
                    if (showContent) {
                        TextButton(onClick = viewModel::toggleEditMode, modifier = Modifier.height(Dimens.TopActionSize)) {
                            Text("编辑", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = AppAccentStrong)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AppWarmBg, scrolledContainerColor = AppWarmBg),
                windowInsets = WindowInsets(0, 0, 0, 0),
            )

            AnimatedContent(
                targetState = when {
                    uiState.isLoading -> 0
                    showContent -> 2
                    else -> 1
                },
                modifier = Modifier.fillMaxWidth().weight(1f),
                transitionSpec = { fadeIn(AnimationTokens.fadeIn()) togetherWith fadeOut(AnimationTokens.tweenStandard()) },
                label = "detailContent",
            ) { key ->
                when (key) {
                    0 -> ProductDetailSkeleton(Modifier.fillMaxSize())
                    1 -> MissingProductContent(onBack)
                    else -> if (product != null) {
                        Column(Modifier.fillMaxSize()) {
                            ProductDetailContent(
                                product = product,
                                festivals = uiState.availableFestivals,
                                lists = uiState.availableLists,
                                onListClick = onListClick,
                                modifier = Modifier.weight(1f),
                                onQuickUpdatePrice = viewModel::togglePriceUpdateDialog,
                            )
                            uiState.actionError?.let { Text(it, color = AppDestructive, modifier = Modifier.padding(horizontal = 20.dp)) }
                            DetailActionBar(
                                actions = actions,
                                onAction = viewModel::executeAction,
                                enabled = !uiState.isActionRunning,
                                primaryContainerColor = if (product.intent == PurchaseIntent.NEED && !product.isTerminal()) {
                                    AppNeedAccent
                                } else {
                                    AppFg
                                },
                            )
                        }
                    }
                }
            }
        }
        SnackbarHost(snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp))
    }

    if (uiState.editMode && uiState.product != null) {
        EditConditionsSheet(
            product = uiState.product!!,
            festivals = uiState.availableFestivals,
            onSave = viewModel::updateProduct,
            onDismiss = viewModel::toggleEditMode,
            isSaving = uiState.isSavingEdit,
            saveError = uiState.editSaveError,
            lists = uiState.availableLists,
        )
    }

    if (uiState.showAbandonDialog) {
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { if (!uiState.isActionRunning) viewModel.toggleAbandonDialog() },
            title = { Text("放弃原因（可选）") },
            text = { AppTextField(reason, { reason = it }, "如：价格太贵、不急需等") },
            confirmButton = {
                TextButton(enabled = !uiState.isActionRunning, onClick = {
                    viewModel.markAbandoned(reason.trim().takeIf { it.isNotBlank() })
                }) { Text("确认放弃", color = AppAccentStrong) }
            },
            dismissButton = { CancelTextButton(viewModel::toggleAbandonDialog) },
            containerColor = AppCardBg,
        )
    }

    if (uiState.showBuyDialog && uiState.product != null) {
        PurchaseDialog(uiState.product!!, uiState.isActionRunning, uiState.actionError,
            viewModel::toggleBuyDialog, viewModel::markAsBought)
    }

    if (uiState.showPriceUpdateDialog && uiState.product != null) {
        val currentProduct = uiState.product!!
        var priceText by remember(currentProduct.id, currentProduct.currentPrice) {
            mutableStateOf(currentProduct.currentPrice?.let(::formatEventPrice) ?: "")
        }
        val trimmed = priceText.trim()
        val parsed = trimmed.takeIf { it.isNotEmpty() }?.let(::validatePriceInput)?.toDoubleOrNull()
        val priceError = if (trimmed.isNotEmpty() && parsed == null) "请输入有效的非负数字" else null
        AlertDialog(
            onDismissRequest = { if (!uiState.isActionRunning) viewModel.togglePriceUpdateDialog() },
            title = { Text(if (currentProduct.currentPrice == null) "记录当前价" else "更新当前价") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    currentProduct.targetPrice?.let { target ->
                        Text(
                            "目标价 ¥${formatEventPrice(target)}，留空保存可清除当前价",
                            style = AppNumLabel,
                            color = AppFgSecondary,
                        )
                    }
                    AppTextField(
                        value = priceText,
                        onValueChange = { if (!uiState.isActionRunning) priceText = it },
                        placeholder = "输入当前售价（元）",
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                    (priceError ?: uiState.actionError)?.let { err ->
                        Text(err, style = MaterialTheme.typography.bodySmall, color = AppDestructive)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !uiState.isActionRunning && priceError == null,
                    onClick = { viewModel.updateCurrentPrice(parsed) },
                ) { Text("保存", color = AppAccentStrong) }
            },
            dismissButton = {
                TextButton(
                    enabled = !uiState.isActionRunning,
                    onClick = viewModel::togglePriceUpdateDialog,
                ) { Text("取消", color = AppFgSecondary) }
            },
            containerColor = AppCardBg,
        )
    }
    if (uiState.showRecaptureConfirm) {
        AlertDialog(
            onDismissRequest = viewModel::dismissRecapture,
            title = { Text("重新记录这个想法？", color = AppFg) },
            text = {
                Text(
                    "将清除这条记录的购买时间、成交价、放弃原因，以及目标价、购物节、提醒日期和冷静期。名称、动机、归属及补充记录保留。",
                    color = AppFgSecondary,
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmRecapture, enabled = !uiState.isActionRunning) {
                    Text("确认重新记录", color = AppFg)
                }
            },
            dismissButton = { CancelTextButton(viewModel::dismissRecapture) },
            containerColor = AppCardBg,
        )
    }

    if (uiState.showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { if (!uiState.isActionRunning) viewModel.toggleDeleteConfirm() },
            title = { Text("确认删除", color = AppFg) },
            text = { Text("删除后无法恢复，确定要删除这件商品吗？", color = AppFgSecondary) },
            confirmButton = {
                TextButton(enabled = !uiState.isActionRunning, onClick = {
                    viewModel.deleteProduct()
                }) { Text("删除", color = AppDestructive) }
            },
            dismissButton = { CancelTextButton(viewModel::toggleDeleteConfirm) },
            containerColor = AppCardBg,
        )
    }
}

@Composable
private fun CancelTextButton(onClick: () -> Unit) {
    TextButton(onClick = onClick) { Text("取消", color = AppFgSecondary) }
}
