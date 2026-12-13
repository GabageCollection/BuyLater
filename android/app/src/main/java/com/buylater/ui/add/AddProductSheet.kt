@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.buylater.ui.add

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.core.design.AppBottomSheet
import com.buylater.core.design.FormSheetDragScale
import com.buylater.core.design.rememberGuardedFormSheetState
import com.buylater.core.theme.*
import com.buylater.core.util.ParsedShareProduct
import com.buylater.core.util.parseSharedProduct
import com.buylater.domain.model.PurchaseIntent

@Composable
fun AddProductSheet(
    viewModel: AddProductViewModel = hiltViewModel(),
    initialIntent: PurchaseIntent = PurchaseIntent.NEED,
    defaultListId: String? = null,
    sharedProduct: ParsedShareProduct? = null,
    shareRequestId: Long? = null,
    onDismiss: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val clipboard = LocalClipboard.current
    var showDiscardConfirm by remember { mutableStateOf(false) }
    var showCreateList by remember { mutableStateOf(false) }
    var newListName by remember { mutableStateOf("") }
    var clipboardSuggestion by remember { mutableStateOf<ParsedShareProduct?>(null) }

    LaunchedEffect(sharedProduct) {
        if (sharedProduct == null && !uiState.hasInput()) {
            val clipData = runCatching { clipboard.getClipEntry()?.clipData }.getOrNull()
            val clipText = if (clipData != null && clipData.itemCount > 0) {
                clipData.getItemAt(0)?.text?.toString()
            } else null
            val parsed = clipText?.let(::parseSharedProduct)
            if (parsed != null && (parsed.url != null || parsed.platform != null)) {
                clipboardSuggestion = parsed
            }
        }
    }

    val handleDismiss = {
        viewModel.reset()
        onDismiss()
    }

    val guardedSheet = rememberGuardedFormSheetState(
        guardDismiss = { uiState.isSaving || uiState.isCreatingList || (uiState.hasInput() && !uiState.saved) },
        onDismissBlocked = { if (!uiState.isSaving && !uiState.isCreatingList) showDiscardConfirm = true },
        onDismiss = handleDismiss,
    )

    LaunchedEffect(initialIntent) {
        viewModel.setInitialIntent(initialIntent)
    }

    LaunchedEffect(defaultListId) {
        if (defaultListId != null) {
            viewModel.setDefaultListId(defaultListId)
        }
    }

    LaunchedEffect(shareRequestId) {
        if (shareRequestId != null && sharedProduct != null) {
            viewModel.prefillFromShare(sharedProduct)
        }
    }

    LaunchedEffect(uiState.saved) {
        if (uiState.saved) handleDismiss()
    }
    LaunchedEffect(uiState.newListCreated) {
        if (uiState.newListCreated) {
            showCreateList = false
            newListName = ""
        }
    }

    AppBottomSheet(
        onDismiss = handleDismiss,
        sheetState = guardedSheet.sheetState,
        dragScale = FormSheetDragScale,
    ) {
        // 渐进式贴键盘轻半屏容器：默认包裹核心输入，不强占 90% 屏幕高度
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
        ) {
            AddProductForm(
                state = uiState,
                onIntentChange = viewModel::onIntentChange,
                onNameChange = viewModel::onNameChange,
                onReasonChange = viewModel::onReasonChange,
                onTargetPriceChange = viewModel::onTargetPriceChange,
                onReminderDateChange = viewModel::onReminderDateChange,
                onCoolingDaysChange = viewModel::onCoolingDaysChange,
                onFestivalChange = viewModel::onFestivalChange,
                onPlatformChange = viewModel::onPlatformChange,
                onUrlChange = viewModel::onUrlChange,
                onCategoryChange = viewModel::onCategoryChange,
                onCustomCategoryChange = viewModel::onCustomCategory,
                onPriorityChange = viewModel::onPriorityChange,
                onSelectList = viewModel::selectList,
                onCreateList = { viewModel.clearCreateListResult(); showCreateList = true },
                isCreatingList = uiState.isCreatingList,
                createListError = null,
                onSave = viewModel::save,
                isSaving = uiState.isSaving || uiState.isCreatingList,
                onClose = {
                    if (uiState.hasInput()) showDiscardConfirm = true else guardedSheet.dismissBypassingGuard()
                },
                autoFocusName = sharedProduct == null,
                clipboardSuggestion = clipboardSuggestion.takeIf { uiState.name.isBlank() && uiState.url.isBlank() },
                onApplyClipboardSuggestion = { parsed ->
                    viewModel.prefillFromShare(parsed)
                    clipboardSuggestion = null
                },
                onDismissClipboardSuggestion = { clipboardSuggestion = null },
            )
        }
    }

    if (showCreateList) {
        AlertDialog(
            onDismissRequest = { if (!uiState.isCreatingList) showCreateList = false },
            title = { Text("新建清单", color = AppFg) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppTextField(
                        value = newListName,
                        onValueChange = { if (!uiState.isCreatingList) newListName = it },
                        placeholder = "如：日用补货、书桌升级",
                    )
                    uiState.createListError?.let { Text(it, color = AppDestructive) }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.createList(newListName) },
                    enabled = newListName.isNotBlank() && !uiState.isCreatingList,
                ) { Text(if (uiState.isCreatingList) "创建中..." else "创建", color = AppNeedAccent) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateList = false }, enabled = !uiState.isCreatingList) {
                    Text("取消", color = AppFgSecondary)
                }
            },
            containerColor = AppCardBg,
        )
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            title = { Text("放弃记录？", color = AppFg) },
            text = { Text("当前内容尚未保存，确定要放弃吗？", color = AppFgSecondary) },
            confirmButton = {
                TextButton(
                    enabled = !uiState.isSaving && !uiState.isCreatingList,
                    onClick = {
                        showDiscardConfirm = false
                        viewModel.reset()
                        guardedSheet.dismissBypassingGuard()
                    },
                ) { Text("放弃", color = AppDestructive) }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirm = false }) {
                    Text("继续填写", color = AppFgSecondary)
                }
            },
            containerColor = AppCardBg,
        )
    }
}
