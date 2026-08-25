@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.buylater.ui.add

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.theme.*
import com.buylater.domain.model.Priority
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.ShoppingFestival
import com.buylater.domain.model.ShoppingList
import com.buylater.ui.wishlist.parseColorHex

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

    // 保存成功：先展示短暂的成功反馈，再关闭 Sheet
    if (uiState.saved) {
        LaunchedEffect(Unit) {
            delay(650)
            viewModel.reset()
            onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (uiState.hasInput()) {
                showDiscardConfirm = true
            } else {
                onDismiss()
            }
        },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = SheetTopCorner, topEnd = SheetTopCorner),
        dragHandle = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(StepDotInactive),
                )
            }
        },
        containerColor = AppCardBg,
        contentColor = AppFg,
        tonalElevation = 0.dp,
        scrimColor = AppFg.copy(alpha = 0.28f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f)
                .background(AppCardBg)
                .padding(horizontal = 24.dp)
                .padding(top = 12.dp, bottom = 32.dp),
        ) {
            if (uiState.saved) {
                SaveSuccessContent(modifier = Modifier.fillMaxWidth().weight(1f))
            } else {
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
                    (slideInHorizontally(
                        animationSpec = tween(AnimationTokens.DurationNormal),
                        initialOffsetX = { fullWidth -> fullWidth * direction },
                    ) + fadeIn(tween(AnimationTokens.DurationNormal))).togetherWith(
                        slideOutHorizontally(
                            animationSpec = tween(AnimationTokens.DurationNormal),
                            targetOffsetX = { fullWidth -> -fullWidth * direction },
                        ) + fadeOut(tween(AnimationTokens.DurationNormal)),
                    )
                },
                label = "stepContent",
            ) { step ->
                when (step) {
                    AddProductStep.NAME -> StepName(
                        name = uiState.name,
                        onNameChange = viewModel::onNameChange,
                        onNext = viewModel::goForward,
                        onQuickSave = viewModel::saveQuick,
                    )
                    AddProductStep.REASON -> StepReason(
                        reason = uiState.reason,
                        onReasonChange = viewModel::onReasonChange,
                        onNext = viewModel::goForward,
                        onSkip = viewModel::goForward,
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

