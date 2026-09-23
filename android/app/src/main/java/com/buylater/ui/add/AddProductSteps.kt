@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.buylater.ui.add

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.design.animation.pressableClickable
import com.buylater.core.theme.*
import com.buylater.domain.model.Priority
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.ShoppingFestival
import com.buylater.ui.shared.form.CategoryFieldBlock
import com.buylater.ui.shared.form.CoolingPeriodFieldBlock
import com.buylater.ui.shared.form.FestivalPillsBlock
import com.buylater.ui.shared.form.ListSelectionFieldBlock
import com.buylater.ui.shared.form.MoreFieldsBlocks
import com.buylater.ui.shared.form.PriceFieldsBlock
import com.buylater.ui.shared.form.PriorityFieldBlock
import com.buylater.ui.shared.form.ReminderDateField

@Composable
internal fun StepName(
    name: String,
    onNameChange: (String) -> Unit,
    reason: String,
    onReasonChange: (String) -> Unit,
    onNext: () -> Unit,
    onSave: () -> Unit,
) {
    val canNext = name.isNotBlank()

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            StepTitle(
                title = "记下一个想法",
                subtitle = "先把它放在这里，不用现在决定。",
            )

            Spacer(modifier = Modifier.height(28.dp))

            AppTextField(
                value = name,
                onValueChange = onNameChange,
                placeholder = "比如：游戏、数码产品、收藏品...",
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )

            Spacer(modifier = Modifier.height(22.dp))

            AppTextField(
                value = reason,
                onValueChange = onReasonChange,
                placeholder = "比如：旧键盘坏了、被朋友种草、想等降价...",
                singleLine = false,
                minLines = 3,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PrimaryButton(
                text = "保存",
                onClick = onSave,
                enabled = canNext,
            )
            Text(
                text = "添加更多条件",
                style = MaterialTheme.typography.bodyMedium,
                color = if (canNext) AppFgSecondary else AppFgMuted,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clip(AppShapes.extraSmall)
                    .pressableClickable(onClick = onNext, enabled = canNext, haptic = false)
                    .padding(vertical = 8.dp),
            )
        }
    }
}

@Composable
internal fun StepCondition(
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
            PriceFieldsBlock(
                currentPrice = currentPrice,
                targetPrice = targetPrice,
                currentPriceError = currentPriceError,
                targetPriceError = targetPriceError,
                onCurrentPriceChange = onCurrentPriceChange,
                onTargetPriceChange = onTargetPriceChange,
            )

            FestivalPillsBlock(
                selectedFestivalId = selectedFestivalId,
                festivals = festivals,
                onFestivalChange = onFestivalChange,
            )

            ReminderDateField(
                reminderDate = reminderDate,
                onReminderDateChange = onReminderDateChange,
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        PrimaryButton(
            text = "继续",
            onClick = onNext,
        )
    }
}

@Composable
internal fun StepOptions(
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

        Spacer(modifier = Modifier.height(28.dp))

        Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
            CategoryFieldBlock(
                selectedCategoryId = state.category.id,
                onCategorySelect = { onCategoryChange(ProductCategory.fromId(it)) },
                visibleCategories = ProductCategory.entries.take(8),
                customCategoryName = state.customCategory,
                onCustomCategoryChange = onCustomCategoryChange,
                allowCustomInput = true,
            )

            PriorityFieldBlock(
                priority = state.priority,
                onPriorityChange = onPriorityChange,
            )

            CoolingPeriodFieldBlock(
                coolingDays = state.coolingDays,
                onCoolingDaysChange = onCoolingDaysChange,
            )

            if (state.availableLists.isNotEmpty()) {
                ListSelectionFieldBlock(
                    lists = state.availableLists,
                    selectedListIds = state.selectedListIds,
                    onToggleList = onToggleList,
                )
            }

            var moreFieldsExpanded by rememberSaveable { mutableStateOf(false) }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(AppShapes.extraSmall)
                    .pressableClickable(
                        onClick = { moreFieldsExpanded = !moreFieldsExpanded },
                        haptic = false,
                    )
                    .padding(vertical = 4.dp),
            ) {
                Text(
                    text = "更多字段",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppFgSecondary,
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = if (moreFieldsExpanded) {
                        Icons.Default.KeyboardArrowUp
                    } else {
                        Icons.Default.KeyboardArrowDown
                    },
                    contentDescription = if (moreFieldsExpanded) "收起" else "展开",
                    tint = AppFgMuted,
                )
            }

            AnimatedVisibility(
                visible = moreFieldsExpanded,
                enter = expandVertically(AnimationTokens.tweenEmphasized()) + fadeIn(AnimationTokens.fadeIn()),
                exit = shrinkVertically(AnimationTokens.tweenStandard()) + fadeOut(AnimationTokens.tweenStandard()),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
                    MoreFieldsBlocks(
                        tags = state.tags,
                        onTagsChange = onTagsChange,
                        seriesName = state.seriesName,
                        onSeriesNameChange = onSeriesNameChange,
                        platform = state.platform,
                        onPlatformChange = onPlatformChange,
                        url = state.url,
                        onUrlChange = onUrlChange,
                        note = state.note,
                        onNoteChange = onNoteChange,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        if (state.saveError != null) {
            Text(
                text = state.saveError,
                style = MaterialTheme.typography.bodySmall,
                color = AppAccentStrong,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }

        PrimaryButton(
            text = if (isSaving) "保存中..." else "完成",
            onClick = onSave,
            enabled = !isSaving,
        )
    }
}
