@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.buylater.ui.add

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.buylater.core.theme.*
import com.buylater.domain.model.Priority
import com.buylater.domain.model.ProductCategory
import com.buylater.ui.shared.form.CategoryFieldBlock
import com.buylater.ui.shared.form.ListSelectionFieldBlock
import com.buylater.ui.shared.form.PriorityFieldBlock
import com.buylater.ui.shared.form.ReminderDateField

/**
 * 添加商品单页表单：所有可填写内容都直接平铺在同一个滚动页面中。
 * 名称是唯一必填项，其余条件可以留空，保存按钮固定在底部。
 */
@Composable
internal fun AddProductForm(
    state: AddProductUiState,
    onNameChange: (String) -> Unit,
    onReasonChange: (String) -> Unit,
    onTargetPriceChange: (String) -> Unit,
    onReminderDateChange: (String) -> Unit,
    onCategoryChange: (ProductCategory) -> Unit,
    onCustomCategoryChange: (String) -> Unit,
    onPriorityChange: (Priority) -> Unit,
    onSelectList: (String) -> Unit,
    onCreateList: () -> Unit,
    isCreatingList: Boolean,
    createListError: String?,
    onSave: () -> Unit,
    isSaving: Boolean,
    onClose: () -> Unit = {},
) {
    Column(modifier = Modifier.fillMaxSize()) {
        FormSheetHeader("记下一个想法", "只有名称必填，价格由你手动更新。", onClose, !isSaving)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
        ) {
            FieldBlock("想买什么") {
                AppTextField(
                    value = state.name,
                    onValueChange = onNameChange,
                    placeholder = "商品名称",
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            FieldBlock("目标价格") {
                AppTextField(
                    value = state.targetPrice,
                    onValueChange = onTargetPriceChange,
                    placeholder = "目标价格",
                    keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal),
                    isError = state.targetPriceError != null,
                    errorText = state.targetPriceError,
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            FieldBlock("为什么想买") {
                AppTextField(
                    value = state.reason,
                    onValueChange = onReasonChange,
                    placeholder = "可选，记下当时的理由",
                    singleLine = false,
                    minLines = 2,
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // ---- 分类与优先级：先归类，再标想要程度 ----
            CategoryFieldBlock(
                selectedCategoryId = state.category.id,
                onCategorySelect = { onCategoryChange(ProductCategory.fromId(it)) },
                categories = ProductCategory.entries,
                customCategoryName = state.customCategory,
                onCustomCategoryChange = onCustomCategoryChange,
                allowCustomInput = true,
            )

            Spacer(modifier = Modifier.height(20.dp))

            PriorityFieldBlock(
                priority = state.priority,
                onPriorityChange = onPriorityChange,
            )

            Spacer(modifier = Modifier.height(20.dp))

            // ---- 时间与归属：提醒日期决定何时回看，清单决定它归在哪儿 ----
            ReminderDateField(
                reminderDate = state.reminderDate,
                onReminderDateChange = onReminderDateChange,
            )

            Spacer(modifier = Modifier.height(20.dp))

            run {
                ListSelectionFieldBlock(
                    lists = state.availableLists,
                    selectedListId = state.selectedListIds.firstOrNull(),
                    onSelectList = onSelectList,
                    onCreateList = onCreateList,
                    isCreating = isCreatingList,
                    createError = createListError,
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }

        // ---- 固定在底部的保存按钮：滚动内容再长也不用找 ----
        if (state.saveError != null) {
            Text(
                text = state.saveError,
                style = MaterialTheme.typography.bodySmall,
                color = AppAccentStrong,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }

        PrimaryButton(
            text = if (isSaving) "保存中..." else "保存",
            onClick = onSave,
            enabled = state.name.isNotBlank() && state.targetPriceError == null && !isSaving,
        )
    }
}

