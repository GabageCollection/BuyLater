@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.buylater.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.buylater.core.design.AppBottomSheet
import com.buylater.core.theme.AppCardBg
import com.buylater.core.util.parseReminderDate
import com.buylater.core.util.validatePriceInput
import com.buylater.domain.model.Priority
import com.buylater.domain.model.Product
import com.buylater.domain.model.toLocalDate
import com.buylater.domain.model.ShoppingFestival
import com.buylater.ui.add.AppTextField
import com.buylater.ui.add.FieldBlock
import com.buylater.ui.add.PrimaryButton
import com.buylater.ui.add.StepTitle
import com.buylater.ui.shared.form.CategoryFieldBlock
import com.buylater.ui.shared.form.FestivalPillsBlock
import com.buylater.ui.shared.form.MoreFieldsBlocks
import com.buylater.ui.shared.form.PriceFieldsBlock
import com.buylater.ui.shared.form.PriorityFieldBlock
import com.buylater.ui.shared.form.ReminderDateField

/**
 * 编辑商品表单（底部弹层）：名称、优先级、类型、价格、购物节、提醒日期、平台、链接、备注。
 *
 * 字段 UI 与添加商品流程共用 ui/shared/form 的组件块；保存时由调用方
 * （ProductDetailViewModel.updateProduct）重算状态并持久化。
 */
@Composable
fun EditConditionsSheet(
    product: Product,
    festivals: List<ShoppingFestival>,
    onSave: (Product) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember { mutableStateOf(product.title) }
    var selectedPriority by remember { mutableStateOf(product.priority) }
    var categoryId by remember { mutableStateOf(product.categoryId) }
    var currentPrice by remember { mutableStateOf(product.currentPrice?.toString() ?: "") }
    var targetPrice by remember { mutableStateOf(product.targetPrice?.toString() ?: "") }
    var currentPriceError by remember { mutableStateOf<String?>(null) }
    var targetPriceError by remember { mutableStateOf<String?>(null) }
    var selectedFestivalId by remember { mutableStateOf(product.festivalId) }
    var reminderDate by remember {
        mutableStateOf(
            product.reminderDate
                ?.let { it.toLocalDate().toString() }
                ?: "",
        )
    }
    var note by remember { mutableStateOf(product.note ?: "") }
    var platform by remember { mutableStateOf(product.platform ?: "") }
    var url by remember { mutableStateOf(product.url ?: "") }

    // 已有自定义类型（custom_ 前缀）作为附加 pill 展示，可在枚举与自定义之间切回
    val customCategoryPill = remember(product.categoryId) {
        if (product.categoryId.startsWith("custom_")) {
            listOf(product.categoryId to product.categoryId.removePrefix("custom_"))
        } else {
            emptyList()
        }
    }

    AppBottomSheet(
        onDismiss = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .background(AppCardBg)
                .padding(horizontal = 24.dp)
                .padding(top = 12.dp, bottom = 32.dp),
        ) {
            StepTitle(
                title = "编辑商品",
                subtitle = "名称、价格、购物节、平台等，随时调整。",
            )

            Spacer(modifier = Modifier.height(24.dp))

            Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
                // ===== 名称 =====
                FieldBlock("名称") {
                    AppTextField(
                        value = title,
                        onValueChange = { title = it },
                        placeholder = "商品名称",
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    )
                }

                // ===== 优先级 =====
                PriorityFieldBlock(
                    priority = selectedPriority,
                    onPriorityChange = { selectedPriority = it },
                )

                // ===== 商品类型 =====
                CategoryFieldBlock(
                    selectedCategoryId = categoryId,
                    onCategorySelect = { categoryId = it },
                    extraCategoryPills = customCategoryPill,
                )

                // ===== 价格 =====
                PriceFieldsBlock(
                    currentPrice = currentPrice,
                    targetPrice = targetPrice,
                    currentPriceError = currentPriceError,
                    targetPriceError = targetPriceError,
                    onCurrentPriceChange = { input ->
                        val validated = validatePriceInput(input)
                        currentPrice = validated ?: input
                        currentPriceError =
                            if (validated == null && input.isNotBlank()) "只能输入数字，最多两位小数" else null
                    },
                    onTargetPriceChange = { input ->
                        val validated = validatePriceInput(input)
                        targetPrice = validated ?: input
                        targetPriceError =
                            if (validated == null && input.isNotBlank()) "只能输入数字，最多两位小数" else null
                    },
                )

                // ===== 目标购物节 =====
                FestivalPillsBlock(
                    selectedFestivalId = selectedFestivalId,
                    festivals = festivals,
                    onFestivalChange = { selectedFestivalId = it },
                )

                // ===== 提醒日期 =====
                ReminderDateField(
                    reminderDate = reminderDate,
                    onReminderDateChange = { reminderDate = it },
                    showClear = true,
                    initialSelectedDateMillis = product.reminderDate?.toEpochMilli(),
                )

                // ===== 平台 / 链接 / 备注 =====
                MoreFieldsBlocks(
                    tags = "",
                    onTagsChange = {},
                    seriesName = "",
                    onSeriesNameChange = {},
                    platform = platform,
                    onPlatformChange = { platform = it },
                    url = url,
                    onUrlChange = { url = it },
                    note = note,
                    onNoteChange = { note = it },
                    showTagsAndSeries = false,
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            PrimaryButton(
                text = "保存",
                enabled = title.isNotBlank() && currentPriceError == null && targetPriceError == null,
                onClick = {
                    onSave(
                        product.copy(
                            title = title.trim(),
                            priority = selectedPriority,
                            categoryId = categoryId,
                            currentPrice = currentPrice.toDoubleOrNull(),
                            targetPrice = targetPrice.toDoubleOrNull(),
                            festivalId = selectedFestivalId,
                            reminderDate = reminderDate.takeIf { it.isNotBlank() }
                                ?.let { parseReminderDate(it) },
                            platform = platform.trim().takeIf { it.isNotBlank() },
                            url = url.trim().takeIf { it.isNotBlank() },
                            note = note.trim().takeIf { it.isNotBlank() },
                        ),
                    )
                },
            )
        }
    }
}
