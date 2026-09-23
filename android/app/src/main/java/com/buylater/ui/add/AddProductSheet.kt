@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.buylater.ui.add

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.core.design.AppBottomSheet
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.theme.*

/** 保存成功页停留时长（毫秒），实际时长会乘以 AnimationTokens.motionScale */
private const val SaveSuccessDurationMillis = 650

@Composable
fun AddProductSheet(
    viewModel: AddProductViewModel = hiltViewModel(),
    defaultListId: String? = null,
    onDismiss: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDiscardConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(defaultListId) {
        if (defaultListId != null) {
            viewModel.setDefaultListId(defaultListId)
        }
    }

    // 保存成功反馈停留时长：随无障碍"移除动画"设置缩放（0 时立即关闭）
    val saveSuccessDuration = (SaveSuccessDurationMillis * AnimationTokens.motionScale).toInt()
    if (uiState.saved) {
        LaunchedEffect(Unit) {
            delay(saveSuccessDuration.toLong())
            viewModel.reset()
            onDismiss()
        }
    }

    val sheetContentModifier = Modifier
        .fillMaxWidth()
        .fillMaxHeight(0.9f)
        .background(AppCardBg)
        .padding(horizontal = 24.dp)
        .padding(top = 12.dp, bottom = 32.dp)

    AppBottomSheet(
        onDismiss = {
            if (uiState.hasInput()) {
                showDiscardConfirm = true
            } else {
                onDismiss()
            }
        },
        sheetState = sheetState,
    ) {
        // 表单 → 成功反馈用淡入淡出衔接，替代原来的瞬时硬切
        AnimatedContent(
            targetState = uiState.saved,
            transitionSpec = {
                fadeIn(AnimationTokens.fadeIn()) togetherWith fadeOut(AnimationTokens.tweenStandard())
            },
            label = "saveState",
        ) { saved ->
            if (saved) {
                Column(modifier = sheetContentModifier) {
                    SaveSuccessContent(modifier = Modifier.fillMaxWidth().weight(1f))
                }
            } else {
                Column(modifier = sheetContentModifier) {
                    StepHeader(
                        currentStep = uiState.currentStep,
                        onStepClick = { viewModel.jumpToStep(it) },
                        onBack = { viewModel.goBack() },
                        canGoBack = uiState.currentStep != AddProductStep.NAME,
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    AnimatedContent(
                        targetState = uiState.currentStep,
                        transitionSpec = {
                            val direction = if (targetState.ordinal > initialState.ordinal) 1 else -1
                            // 半幅位移 + 入场减速/出场加速：步骤切换紧凑利落，不拖泥带水
                            (slideInHorizontally(
                                animationSpec = AnimationTokens.enter(),
                                initialOffsetX = { fullWidth -> fullWidth / 2 * direction },
                            ) + fadeIn(AnimationTokens.fadeIn())).togetherWith(
                                slideOutHorizontally(
                                    animationSpec = AnimationTokens.exit(),
                                    targetOffsetX = { fullWidth -> -fullWidth / 2 * direction },
                                ) + fadeOut(AnimationTokens.tweenStandard()),
                            )
                        },
                        label = "stepContent",
                    ) { step ->
                        when (step) {
                            AddProductStep.NAME -> StepName(
                                name = uiState.name,
                                onNameChange = viewModel::onNameChange,
                                reason = uiState.reason,
                                onReasonChange = viewModel::onReasonChange,
                                onNext = viewModel::goForward,
                                onSave = viewModel::save,
                            )
                            AddProductStep.CONDITION -> StepCondition(
                                currentPrice = uiState.currentPrice,
                                targetPrice = uiState.targetPrice,
                                currentPriceError = uiState.currentPriceError,
                                targetPriceError = uiState.targetPriceError,
                                reminderDate = uiState.reminderDate,
                                selectedFestivalId = uiState.targetFestivalId,
                                festivals = uiState.availableFestivals,
                                onCurrentPriceChange = viewModel::onCurrentPriceChange,
                                onTargetPriceChange = viewModel::onTargetPriceChange,
                                onReminderDateChange = viewModel::onReminderDateChange,
                                onFestivalChange = viewModel::onTargetFestivalChange,
                                onNext = viewModel::goForward,
                            )
                            AddProductStep.OPTIONS -> StepOptions(
                                state = uiState,
                                onCategoryChange = viewModel::onCategoryChange,
                                onCustomCategoryChange = viewModel::onCustomCategory,
                                onPriorityChange = viewModel::onPriorityChange,
                                onCoolingDaysChange = viewModel::onCoolingDaysChange,
                                onTagsChange = viewModel::onTagsChange,
                                onSeriesNameChange = viewModel::onSeriesNameChange,
                                onPlatformChange = viewModel::onPlatformChange,
                                onUrlChange = viewModel::onUrlChange,
                                onNoteChange = viewModel::onNoteChange,
                                onToggleList = viewModel::toggleListSelection,
                                onSave = viewModel::save,
                                isSaving = uiState.isSaving,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            title = { Text("放弃编辑？") },
            text = { Text("当前内容尚未保存，确定要放弃吗？") },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardConfirm = false
                    viewModel.reset()
                    onDismiss()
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

