package com.buylater.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.buylater.core.design.Dimens
import com.buylater.core.design.cardChrome
import com.buylater.core.theme.*
import com.buylater.domain.model.ShoppingList
import com.buylater.domain.model.ShoppingFestival
import com.buylater.ui.add.AppTextField
import com.buylater.ui.add.FieldBlock
import com.buylater.ui.add.PrimaryButton
import com.buylater.ui.shared.form.*
import java.time.LocalDate

/** 固定页头与保存栏，三个区块在同一个滚动区内直接展开。 */
@Composable
internal fun ProductEditForm(
    state: ProductEditFormState,
    originalCategoryId: String,
    festivals: List<ShoppingFestival>,
    onStateChange: (ProductEditFormState) -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    isSaving: Boolean = false,
    saveError: String? = null,
    lists: List<ShoppingList> = emptyList(),
    allowCooling: Boolean = true,
) {
    val customCategoryPills = remember(originalCategoryId) {
        if (originalCategoryId.startsWith("custom_")) {
            listOf(originalCategoryId to originalCategoryId.removePrefix("custom_"))
        } else emptyList()
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("编辑商品", style = MaterialTheme.typography.displaySmall, color = AppFg)
                Spacer(Modifier.height(6.dp))
                Text(
                    "重新看看想买的理由，调整你的计划。",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppFgSecondary,
                )
            }
            IconButton(
                onClick = onClose,
                enabled = !isSaving,
                modifier = Modifier
                    .size(Dimens.TopActionSize)
                    .clip(CircleShape)
                    .background(AppSubtleBg),
            ) {
                Icon(Icons.Default.Close, contentDescription = "关闭编辑", tint = AppFgSecondary)
            }
        }

        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            EditFormSection("01", "商品信息", "记下它，也记下为什么想要。") {
                FieldBlock("想买什么") {
                    AppTextField(
                        value = state.title,
                        onValueChange = { onStateChange(state.copy(title = it)) },
                        placeholder = "商品名称（必填）",
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    )
                }
                FieldBlock("为什么想买") {
                    AppTextField(
                        value = state.reason,
                        onValueChange = { onStateChange(state.copy(reason = it)) },
                        placeholder = "现在的你，还和当初一样想要吗？",
                        singleLine = false,
                        minLines = 2,
                        maxLines = 4,
                    )
                }
                CategoryFieldBlock(
                    selectedCategoryId = state.categoryId,
                    onCategorySelect = { onStateChange(state.copy(categoryId = it)) },
                    allowCustomInput = true,
                    customCategoryName = state.categoryId.takeIf { it.startsWith("custom_") }?.removePrefix("custom_").orEmpty(),
                    onCustomCategoryChange = { onStateChange(state.copy(categoryId = if (it.isBlank()) "other" else "custom_$it")) },
                )
                PriorityFieldBlock(
                    priority = state.priority,
                    onPriorityChange = { onStateChange(state.copy(priority = it)) },
                )
            }

            EditFormSection("02", "决策条件", "价格与时间，留给下一次判断。") {
                PriceFieldsBlock(
                    currentPrice = state.currentPrice,
                    targetPrice = state.targetPrice,
                    currentPriceError = state.currentPriceError,
                    targetPriceError = state.targetPriceError,
                    onCurrentPriceChange = { onStateChange(state.copy(currentPrice = it)) },
                    onTargetPriceChange = { onStateChange(state.copy(targetPrice = it)) },
                )
                Text(
                    "价格由你手动更新；价格或任一日期条件满足时，进入待决策。",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppFgSecondary,
                )
                ReminderDateField(
                    reminderDate = state.reminderDate,
                    onReminderDateChange = { onStateChange(state.copy(reminderDate = it)) },
                    showClear = true,
                    initialSelectedDateMillis = state.reminderDate.takeIf { it.isNotBlank() }
                        ?.let { LocalDate.parse(it).toEpochDay() * 86_400_000L },
                )
                if (festivals.isNotEmpty()) {
                    FestivalPillsBlock(
                        selectedFestivalId = state.festivalId,
                        festivals = festivals.map { festival ->
                            if (festival.id == state.festivalId && state.festivalDate != null) festival.copy(date = state.festivalDate) else festival
                        },
                        onFestivalChange = { id -> onStateChange(state.copy(
                            festivalId = id, festivalDate = festivals.find { it.id == id }?.date)) },
                    )
                }
                if (allowCooling) CoolingPeriodFieldBlock(state.coolingDays) { days ->
                    onStateChange(state.copy(coolingDays = days, coolingChanged = true))
                }
                if (allowCooling) Text(if (state.coolingChanged) "保存后应用新的冷静期。" else "不选择则保留现有冷静期。", style = MaterialTheme.typography.bodySmall, color = AppFgSecondary)
            }

            EditFormSection("03", "补充记录", "把购买线索留在这里，之后不用再找。") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.buylater.core.design.SelectablePill("不加入清单", state.listIds.isEmpty(), { onStateChange(state.copy(listIds = emptyList())) })
                    lists.forEach { list ->
                        com.buylater.core.design.SelectablePill(list.name, list.id in state.listIds,
                            { onStateChange(state.copy(listIds = listOf(list.id))) })
                    }
                }
                Column {
                    MoreFieldsBlocks(
                        tags = state.tags,
                        onTagsChange = { onStateChange(state.copy(tags = it)) },
                        seriesName = state.seriesName,
                        onSeriesNameChange = { onStateChange(state.copy(seriesName = it)) },
                        platform = state.platform,
                        onPlatformChange = { onStateChange(state.copy(platform = it)) },
                        url = state.url,
                        onUrlChange = { onStateChange(state.copy(url = it)) },
                        note = state.note,
                        onNoteChange = { onStateChange(state.copy(note = it)) },
                        showTagsAndSeries = true,
                        urlError = state.urlError,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }

        HorizontalDivider(color = AppBorder, modifier = Modifier.padding(top = 12.dp))
        if (saveError != null) Text(
            text = saveError,
            style = MaterialTheme.typography.bodySmall,
            color = if (saveError == null) AppFgSecondary else AppAccentStrong,
            modifier = Modifier.padding(vertical = 10.dp),
        )
        PrimaryButton(
            text = if (isSaving) "保存中..." else "保存修改",
            onClick = onSave,
            enabled = state.canSave && !isSaving,
        )
    }
}

@Composable
private fun EditFormSection(
    number: String,
    title: String,
    description: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall,
                color = AppFg,
                modifier = Modifier.semantics { heading() },
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth().cardChrome().padding(Dimens.CardPadding),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            content = content,
        )
    }
}
