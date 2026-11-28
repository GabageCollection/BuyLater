@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.buylater.ui.add

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.core.design.AppBottomSheet
import com.buylater.core.design.FormSheetDragScale
import com.buylater.core.design.rememberGuardedFormSheetState
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.theme.*
import com.buylater.ui.shared.form.formSheetContentChrome

@Composable
fun AddProductSheet(
    viewModel: AddProductViewModel = hiltViewModel(),
    defaultListId: String? = null,
    onDismiss: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showDiscardConfirm by remember { mutableStateOf(false) }
    var showCreateList by remember { mutableStateOf(false) }
    var newListName by remember { mutableStateOf("") }
    // 关闭时统一重置表单与残留错误（AddProductViewModel 绑定在宿主作用域，不随 Sheet 销毁）
    val handleDismiss = {
        viewModel.reset()
        onDismiss()
    }

    // 防误关：有未保存内容时下拉/甩动/点遮罩/系统返回都会被回弹，改弹"放弃编辑？"确认框；
    // 已保存（成功反馈页）的内容不算输入，不拦
    val guardedSheet = rememberGuardedFormSheetState(
        guardDismiss = { uiState.isSaving || uiState.isCreatingList || (uiState.hasInput() && !uiState.saved) },
        onDismissBlocked = { if (!uiState.isSaving && !uiState.isCreatingList) showDiscardConfirm = true },
        onDismiss = handleDismiss,
    )

    LaunchedEffect(defaultListId) {
        if (defaultListId != null) {
            viewModel.setDefaultListId(defaultListId)
        }
    }

    LaunchedEffect(uiState.saved) {
        if (uiState.saved) handleDismiss()
    }
    LaunchedEffect(uiState.newListCreated) {
        if (uiState.newListCreated) { showCreateList = false; newListName = "" }
    }
    AppBottomSheet(onDismiss = handleDismiss, sheetState = guardedSheet.sheetState, dragScale = FormSheetDragScale) {
        Column(Modifier.formSheetContentChrome()) {
            AddProductForm(
                state = uiState,
                onNameChange = viewModel::onNameChange,
                onReasonChange = viewModel::onReasonChange,
                onTargetPriceChange = viewModel::onTargetPriceChange,
                onReminderDateChange = viewModel::onReminderDateChange,
                onCategoryChange = viewModel::onCategoryChange,
                onCustomCategoryChange = viewModel::onCustomCategory,
                onPriorityChange = viewModel::onPriorityChange,
                onSelectList = viewModel::selectList,
                onCreateList = { viewModel.clearCreateListResult(); showCreateList = true },
                isCreatingList = uiState.isCreatingList, createListError = null,
                onSave = viewModel::save, isSaving = uiState.isSaving || uiState.isCreatingList,
                onClose = {
                    if (uiState.hasInput()) showDiscardConfirm = true else guardedSheet.dismissBypassingGuard()
                },
            )
        }
    }

    if (showCreateList) {
        AlertDialog(
            onDismissRequest = { if (!uiState.isCreatingList) showCreateList = false },
            title = { Text("新建清单") },
            text = {
                Column {
                    AppTextField(value = newListName, onValueChange = { if (!uiState.isCreatingList) newListName = it }, placeholder = "清单名称")
                    uiState.createListError?.let { Text(it, color = AppAccentStrong) }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.createList(newListName)

                    },
                    enabled = newListName.isNotBlank() && !uiState.isCreatingList,
                ) { Text(if (uiState.isCreatingList) "创建中..." else "创建") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateList = false }, enabled = !uiState.isCreatingList) { Text("取消") }
            },
        )
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            title = { Text("放弃编辑？") },
            text = { Text("当前内容尚未保存，确定要放弃吗？") },
            confirmButton = {
                TextButton(enabled = !uiState.isSaving && !uiState.isCreatingList, onClick = {
                    showDiscardConfirm = false
                    viewModel.reset()
                    guardedSheet.dismissBypassingGuard()
                }) {
                    Text("放弃", color = AppAccentStrong)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirm = false }) {
                    Text("继续编辑")
                }
            },
        )
    }
}

