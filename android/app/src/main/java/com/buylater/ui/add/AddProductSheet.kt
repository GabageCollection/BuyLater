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

private val SheetTopCorner = SheetCorner
private val InputCorner = PillCorner
private val ButtonCorner = 20.dp
private val StepDotActive: Color
    @Composable @ReadOnlyComposable get() = AppFg
private val StepDotInactive: Color
    @Composable @ReadOnlyComposable get() = AppBorderSubtle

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

    if (uiState.saved) {
        LaunchedEffect(Unit) {
            viewModel.reset()
            onDismiss()
        }
        return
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

@Composable
private fun StepHeader(
    currentStep: AddProductStep,
    onStepClick: (AddProductStep) -> Unit,
    onBack: () -> Unit,
    canGoBack: Boolean,
) {
    val steps = AddProductStep.entries.toList()

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (canGoBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "返回上一步",
                tint = AppFgSecondary,
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onBack)
                    .padding(4.dp),
            )
        } else {
            Spacer(modifier = Modifier.width(24.dp))
        }

        Spacer(modifier = Modifier.weight(1f))

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            steps.forEach { step ->
                val isCurrent = step == currentStep
                val isPast = step.ordinal < currentStep.ordinal
                val dotColor = when {
                    isCurrent || isPast -> StepDotActive
                    else -> StepDotInactive
                }
                Box(
                    modifier = Modifier
                        .size(if (isCurrent) 8.dp else 7.dp)
                        .clip(RoundedCornerShape(50))
                        .background(dotColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            enabled = true,
                        ) { onStepClick(step) },
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.width(24.dp))
    }
}

@Composable
private fun StepTitle(title: String, subtitle: String? = null) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = AppFg,
        )
        if (subtitle != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = AppFgMuted,
            )
        }
    }
}

@Composable
private fun ClaudeTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    isError: Boolean = false,
    errorText: String? = null,
    readOnly: Boolean = false,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .clip(RoundedCornerShape(InputCorner))
                .background(AppCardBg)
                .border(1.dp, if (isError) AppAccentStrong else AppBorder, RoundedCornerShape(InputCorner))
                .padding(horizontal = 20.dp, vertical = 4.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            TextField(
                value = value,
                onValueChange = onValueChange,
                placeholder = {
                    Text(
                        placeholder,
                        fontSize = 16.sp,
                        color = AppFgMuted,
                    )
                },
                singleLine = singleLine,
                minLines = minLines,
                maxLines = maxLines,
                keyboardOptions = keyboardOptions,
                isError = isError,
                readOnly = readOnly,
                trailingIcon = trailingIcon,
                colors = TextFieldDefaults.colors(
                    unfocusedContainerColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                    errorIndicatorColor = Color.Transparent,
                ),
                textStyle = LocalTextStyle.current.copy(
                    fontSize = 16.sp,
                    color = AppFg,
                    lineHeight = 24.sp,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (isError && errorText != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = errorText,
                fontSize = 12.sp,
                color = AppAccentStrong,
                modifier = Modifier.padding(start = 4.dp),
            )
        }
    }
}

@Composable
private fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) AnimationTokens.PressScale else 1f,
        animationSpec = AnimationTokens.tweenFast(),
        label = "primaryButtonScale",
    )

    val hasInput = enabled
    val containerColor = if (hasInput) AppFg else AppDisabledBg
    val contentColor = if (hasInput) AppCardBg else AppFgMuted

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(ButtonCorner))
            .background(containerColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = contentColor,
        )
    }
}

@Composable
private fun StepName(
    name: String,
    onNameChange: (String) -> Unit,
    onNext: () -> Unit,
    onQuickSave: () -> Unit,
) {
    val canNext = name.isNotBlank()

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        StepTitle(
            title = "记下一个想法",
            subtitle = "先把它放在这里，不用现在决定。",
        )

        Spacer(modifier = Modifier.height(28.dp))

        ClaudeTextField(
            value = name,
            onValueChange = onNameChange,
            placeholder = "比如：游戏、数码产品、收藏品...",
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        )

        Spacer(modifier = Modifier.weight(1f))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PrimaryButton(
                text = "继续",
                onClick = onNext,
                enabled = canNext,
            )
            OutlinedButton(
                onClick = onQuickSave,
                enabled = canNext,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(ButtonCorner),
                border = androidx.compose.foundation.BorderStroke(1.dp, AppBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = AppFgSecondary,
                ),
            ) {
                Text("直接完成", fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun StepReason(
    reason: String,
    onReasonChange: (String) -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        StepTitle(
            title = "是什么让你想它？",
            subtitle = "这能帮你冷静后判断，是真的需要，还是一时冲动。",
        )

        Spacer(modifier = Modifier.height(28.dp))

        ClaudeTextField(
            value = reason,
            onValueChange = onReasonChange,
            placeholder = "比如：旧键盘坏了、被朋友种草、想等降价...",
            singleLine = false,
            minLines = 4,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        )

        Spacer(modifier = Modifier.weight(1f))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PrimaryButton(
                text = "继续",
                onClick = onNext,
                enabled = true,
            )
            OutlinedButton(
                onClick = onSkip,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(ButtonCorner),
                border = androidx.compose.foundation.BorderStroke(1.dp, AppBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = AppFgSecondary,
                ),
            ) {
                Text("跳过", fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun StepCondition(
    currentPrice: String,
    targetPrice: String,
    currentPriceError: String?,
    targetPriceError: String?,
    reminderDate: String,
    selectedFestivalId: String?,
    festivals: List<ShoppingFestival>,
    onCurrentPriceChange: (String) -> Unit,
    onTargetPriceChange: (String) -> Unit,
    onReminderDateChange: (String) -> Unit,
    onFestivalChange: (String?) -> Unit,
    onNext: () -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        StepTitle(
            title = "达到什么条件时，它才值得买？",
            subtitle = "目标价、购物节或提醒日期，任选一个或都不选。",
        )

        Spacer(modifier = Modifier.height(28.dp))

        Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "价格",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = AppFg,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ClaudeTextField(
                        value = currentPrice,
                        onValueChange = onCurrentPriceChange,
                        placeholder = "当前价格",
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next,
                        ),
                        isError = currentPriceError != null,
                        errorText = currentPriceError,
                    )
                    ClaudeTextField(
                        value = targetPrice,
                        onValueChange = onTargetPriceChange,
                        placeholder = "目标价格",
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next,
                        ),
                        isError = targetPriceError != null,
                        errorText = targetPriceError,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "目标购物节",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = AppFg,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    festivals.forEach { festival ->
                        val selected = selectedFestivalId == festival.id
                        SelectablePill(
                            selected = selected,
                            onClick = { onFestivalChange(if (selected) null else festival.id) },
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(Color(festival.color), CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = festival.name,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                                color = if (selected) AppCardBg else AppFg,
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "提醒日期",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = AppFg,
                )
                ClaudeTextField(
                    value = reminderDate,
                    onValueChange = {},
                    placeholder = "选择日期",
                    readOnly = true,
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = "选择日期",
                            tint = AppFgMuted,
                            modifier = Modifier.clickable { showDatePicker = true },
                        )
                    },
                    modifier = Modifier.clickable { showDatePicker = true },
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        PrimaryButton(
            text = "继续",
            onClick = onNext,
        )
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            // selectedDateMillis 是 UTC 零点毫秒，必须用 UTC 解读，否则负时区少一天
                            val instant = java.time.Instant.ofEpochMilli(millis)
                            val localDate = instant.atZone(java.time.ZoneOffset.UTC).toLocalDate()
                            onReminderDateChange(localDate.toString())
                        }
                        showDatePicker = false
                    }
                ) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("取消") }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun StepOptions(
    state: AddProductUiState,
    onCategoryChange: (ProductCategory) -> Unit,
    onCustomCategoryChange: (String) -> Unit,
    onPriorityChange: (Priority) -> Unit,
    onCoolingDaysChange: (Int?) -> Unit,
    onTagsChange: (String) -> Unit,
    onSeriesNameChange: (String) -> Unit,
    onPlatformChange: (String) -> Unit,
    onUrlChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onToggleList: (String) -> Unit,
    onSave: () -> Unit,
    isSaving: Boolean,
) {
    var showCustomCategory by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        StepTitle(
            title = "还想补充什么？",
            subtitle = "这些都是可选的，可以直接完成。",
        )

        Spacer(modifier = Modifier.height(24.dp))

        Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "商品类型",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = AppFg,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ProductCategory.entries.take(8).forEach { category ->
                        val selected = state.category == category
                        SelectablePill(
                            selected = selected,
                            onClick = { onCategoryChange(category) },
                        ) {
                            Text(
                                text = category.displayName,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                                color = if (selected) AppCardBg else AppFg,
                            )
                        }
                    }
                }
                if (!showCustomCategory && state.customCategory.isBlank()) {
                    Text(
                        "+ 自定义类型",
                        fontSize = 13.sp,
                        color = AppFgSecondary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showCustomCategory = true }
                            .padding(vertical = 4.dp),
                    )
                }
                if (showCustomCategory || state.customCategory.isNotBlank()) {
                    ClaudeTextField(
                        value = state.customCategory,
                        onValueChange = onCustomCategoryChange,
                        placeholder = "自定义类型",
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "优先级",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = AppFg,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Priority.entries.forEach { priority ->
                        val selected = state.priority == priority
                        SelectablePill(
                            selected = selected,
                            onClick = { onPriorityChange(priority) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = priority.displayName,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                                color = if (selected) AppCardBg else AppFg,
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "冷静期",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = AppFg,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val coolingOptions = listOf(null, 3, 7, 14, 30)
                    coolingOptions.forEach { days ->
                        val selected = state.coolingDays == days
                        val label = if (days == null) "不设置" else "${days}天"
                        SelectablePill(
                            selected = selected,
                            onClick = { onCoolingDaysChange(days) },
                        ) {
                            Text(
                                text = label,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                                color = if (selected) AppCardBg else AppFg,
                            )
                        }
                    }
                }
            }

            if (state.availableLists.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "加入清单",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = AppFg,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        state.availableLists.forEach { list ->
                            val selected = list.id in state.selectedListIds
                            val listColor = parseColorHex(list.colorHex)
                            SelectablePill(
                                selected = selected,
                                onClick = { onToggleList(list.id) },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .background(listColor, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = list.name,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                                    color = if (selected) AppCardBg else AppFg,
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "标签",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = AppFg,
                )
                ClaudeTextField(
                    value = state.tags,
                    onValueChange = onTagsChange,
                    placeholder = "用逗号分隔，如：游戏, Steam, 限定版",
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "系列名称",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = AppFg,
                )
                ClaudeTextField(
                    value = state.seriesName,
                    onValueChange = onSeriesNameChange,
                    placeholder = "如：塞尔达系列、Apple 生态",
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "购买平台",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = AppFg,
                )
                ClaudeTextField(
                    value = state.platform,
                    onValueChange = onPlatformChange,
                    placeholder = "如：淘宝、京东、Steam",
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "商品链接",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = AppFg,
                )
                ClaudeTextField(
                    value = state.url,
                    onValueChange = onUrlChange,
                    placeholder = "https://...",
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "备注",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = AppFg,
                )
                ClaudeTextField(
                    value = state.note,
                    onValueChange = onNoteChange,
                    placeholder = "其他想记录的信息...",
                    singleLine = false,
                    minLines = 3,
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        PrimaryButton(
            text = if (isSaving) "保存中..." else "完成",
            onClick = onSave,
            enabled = !isSaving,
        )
    }
}

@Composable
private fun SelectablePill(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) AnimationTokens.PressScale else 1f,
        animationSpec = AnimationTokens.tweenFast(),
        label = "pillScale",
    )

    Row(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) AppFg else AppCardBg)
            .border(1.dp, if (selected) AppFg else AppBorder, RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        content = content,
    )
}
