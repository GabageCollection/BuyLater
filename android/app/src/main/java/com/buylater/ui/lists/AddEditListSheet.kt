@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.buylater.ui.lists

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import com.buylater.ui.add.FormSheetHeader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.buylater.core.design.AppBottomSheet
import com.buylater.core.design.Dimens
import com.buylater.core.design.FormSheetDragScale
import com.buylater.core.design.SelectablePill
import com.buylater.core.design.rememberGuardedFormSheetState
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.design.animation.pressableClickable
import com.buylater.core.design.parseColorHex
import com.buylater.core.theme.AppAccentStrong
import com.buylater.core.theme.AppFg
import com.buylater.core.theme.AppFgMuted
import com.buylater.core.theme.AppSubtleBg
import com.buylater.core.theme.CardCorner
import com.buylater.core.theme.IconTileCorner
import com.buylater.core.util.firstDisplayChar
import com.buylater.core.util.formatEventPrice
import com.buylater.domain.model.ListSortRule
import com.buylater.domain.model.ShoppingList
import com.buylater.ui.add.AppTextField
import com.buylater.ui.add.FieldBlock
import com.buylater.ui.add.PrimaryButton
import com.buylater.ui.add.StepTitle
import com.buylater.ui.shared.form.formSheetContentChrome

private val ListFormSaver = listSaver<AddEditListFormState, String>(
    save = { listOf(it.isEditing.toString(), it.baseline.name, it.baseline.colorHex,
        it.baseline.budgetText, it.baseline.sortRule.id, it.baseline.description,
        it.name, it.colorHex, it.budgetText, it.sortRule.id, it.description) },
    restore = {
        AddEditListFormState(it[0].toBoolean(),
            AddEditListFormState.Baseline(it[1], it[2], it[3], ListSortRule.fromId(it[4]), it[5]),
            it[6], it[7], sortRule = ListSortRule.fromId(it[9]), description = it[10]).withBudgetInput(it[8])
    },
)

/** 色块的视觉直径；触控区由 [Dimens.TouchTarget] 撑开，两者刻意不等 */
private val SwatchSize = 32.dp

/**
 * 新建/编辑清单弹窗。
 *
 * 布局与 [com.buylater.ui.add.AddProductSheet] 一致：固定 90% 高度，表单在中间的滚动区，
 * 保存 / 删除固定在底部——不固定高度时 `skipPartiallyExpanded` 会按内容把弹窗顶到满屏。
 *
 * 结构（必填 → 外观 → 预览 → 可选设置）：名称 → 主题色 → 预览 → 预算上限 → 默认排序 → 用途描述。
 * 表单状态收在 [AddEditListFormState] 里（基线快照 + 校验 + 归一化提交内容），
 * 弹窗本身只负责渲染与事件转发。
 *
 * @param isSaving / saveError 由调用方的 ViewModel 提供，写入失败时保留弹窗并展示原因
 */
@Composable
fun AddEditListSheet(
    list: ShoppingList? = null,
    onDismiss: () -> Unit,
    onSave: (AddEditListInput) -> Unit,
    onDelete: (() -> Unit)? = null,
    isSaving: Boolean = false,
    saveError: String? = null,
) {
    // 以清单 id 作 key：同一组合被复用于另一条清单时表单会重建，基线也随之重新快照
    var form by rememberSaveable(list?.id, stateSaver = ListFormSaver) { mutableStateOf(AddEditListFormState.from(list)) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showDiscardConfirm by remember { mutableStateOf(false) }

    // 防误关口径与 AddProductSheet 一致：有未保存修改时下拉/甩动/点遮罩/系统返回
    // 都会被守卫回弹并弹"放弃编辑？"确认框；没改过（基线不随外部数据漂移，不会误报）直接关闭。
    // 确认放弃后走 dismissBypassingGuard() 动画滑出，并在动画完成后移除弹窗组合。
    val guardedSheet = rememberGuardedFormSheetState(
        guardDismiss = { isSaving || form.hasInput() },
        onDismissBlocked = { if (!isSaving) showDiscardConfirm = true },
        onDismiss = onDismiss,
    )

    AppBottomSheet(
        onDismiss = onDismiss,
        sheetState = guardedSheet.sheetState,
        dragScale = FormSheetDragScale,
    ) {
        // 固定 90% 高度 + 滚动表单 + 底部固定按钮，与 AddProductSheet 的整页表单口径一致：
        // 不固定高度时 skipPartiallyExpanded 会按内容高度把弹窗顶到满屏。
        // imePadding() 是底部固定按钮的必需品——window 是 edge-to-edge 的，键盘弹出时窗口不会
        // 自己缩小（API 30+），不补这一层 inset 按钮会被键盘盖住。
        val sheetContentModifier = Modifier.formSheetContentChrome()

        Column(modifier = sheetContentModifier) {
            FormSheetHeader(if (form.isEditing) "编辑清单" else "新建清单", "名称必填，其他设置可稍后调整。", {
                if (form.hasInput()) showDiscardConfirm = true else guardedSheet.dismissBypassingGuard()
            }, !isSaving)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                // ---- 名称：唯一必填项，放在最前 ----
                FieldBlock(label = "清单名称") {
                    AppTextField(
                        value = form.name,
                        onValueChange = { if (!isSaving) form = form.copy(name = it) },
                        placeholder = "输入清单名称，如：双 11 清单",
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    )
                }

                // ---- 主题色 ----
                FieldBlock(label = "主题色") {
                    ListColorSwatches(
                        selectedHex = form.colorHex,
                        onSelect = { if (!isSaving) form = form.copy(colorHex = it) },
                    )
                }

                // ---- 预算上限 ----
                FieldBlock(label = "预算上限（可选）") {
                    AppTextField(
                        value = form.budgetText,
                        onValueChange = { if (!isSaving) form = form.withBudgetInput(it) },
                        placeholder = "如 1000",
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done,
                        ),
                        isError = form.budgetError != null,
                        errorText = form.budgetError,
                    )
                }

                // 实时预览：名称与配色定好后再看效果，颜色 + 名称 + 预算所见即所得
                ListPreviewCard(
                    name = form.name,
                    colorHex = form.colorHex,
                    budget = form.budgetCap,
                )

                // ---- 清单内默认排序 ----
                FieldBlock(label = "清单内默认排序") {
                    var expanded by remember { mutableStateOf(false) }
                    Box {
                        SelectablePill(form.sortRule.displayName + " ▾", selected = true,
                            onClick = { if (!isSaving) expanded = true })
                        DropdownMenu(expanded, { expanded = false }) {
                            ListSortRule.entries.forEach { rule ->
                                DropdownMenuItem(text = { Text(rule.displayName) }, onClick = {
                                    form = form.copy(sortRule = rule); expanded = false
                                })
                            }
                        }
                    }
                }

                // ---- 用途描述 ----
                FieldBlock(label = "用途描述（可选）") {
                    AppTextField(
                        value = form.description,
                        onValueChange = { if (!isSaving) form = form.copy(description = it) },
                        placeholder = "记录这个清单的用途或规划...",
                        singleLine = false,
                        minLines = 2,
                        maxLines = 4,
                    )
                }
            }

            // ---- 固定在底部的保存 / 删除：滚动内容再长也不用找 ----
            if (saveError != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = saveError,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppAccentStrong,
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            PrimaryButton(
                text = when {
                    isSaving -> if (form.isEditing) "保存中..." else "创建中..."
                    form.isEditing -> "保存修改"
                    else -> "创建清单"
                },
                onClick = { onSave(form.toInput()) },
                enabled = form.isSaveEnabled && !isSaving,
            )

            // 删除按钮（编辑模式）
            if (form.isEditing && onDelete != null) {
                Spacer(modifier = Modifier.height(12.dp))
                DestructiveButton(
                    text = "删除清单",
                    onClick = { showDeleteConfirm = true },
                    enabled = !isSaving,
                )
            }
        }
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            title = { Text("放弃编辑？") },
            text = { Text("当前内容尚未保存，确定要退出吗？") },
            confirmButton = {
                TextButton(enabled = !isSaving, onClick = {
                    showDiscardConfirm = false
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

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("确认删除") },
            text = { Text("删除后清单中的商品不会被删除，但会移出该清单。确定要继续吗？") },
            confirmButton = {
                TextButton(enabled = !isSaving, onClick = {
                    showDeleteConfirm = false
                    onDelete?.invoke()
                }) {
                    Text("删除", color = AppAccentStrong)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("取消")
                }
            },
        )
    }
}

/**
 * 主题色色块组。
 *
 * - `FlowRow` 自动换行：9 个色块在窄屏（≤320dp）上不会再溢出被裁；
 * - 触控区 [Dimens.TouchTarget]、视觉圆 [SwatchSize]：可点范围够大，视觉仍然紧凑；
 * - `selectableGroup` + `Role.RadioButton` + `selected`/`contentDescription`：
 *   视障用户能逐个听到颜色名与选中态。
 */
@Composable
private fun ListColorSwatches(
    selectedHex: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    // 已存颜色可能不在调色板里（历史数据 / 导入的备份）：补一个"当前颜色"色块，
    // 否则编辑这类清单时会出现"一个都没选中"的空选中态
    val options = remember(selectedHex) {
        val known = ListColorOptions.any { it.hex.equals(selectedHex, ignoreCase = true) }
        if (known) ListColorOptions else ListColorOptions + ListColorOption(selectedHex, "当前颜色")
    }

    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { option ->
            val isSelected = option.hex.equals(selectedHex, ignoreCase = true)
            val borderColor by animateColorAsState(
                targetValue = if (isSelected) AppFg else Color.Transparent,
                animationSpec = AnimationTokens.tweenFast(),
                label = "colorBorder",
            )

            Box(
                modifier = Modifier
                    .size(Dimens.TouchTarget)
                    .clip(CircleShape)
                    .pressableClickable(
                        onClick = { onSelect(option.hex) },
                        role = Role.RadioButton,
                        haptic = false,
                    )
                    .semantics {
                        selected = isSelected
                        contentDescription = option.name
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(SwatchSize)
                        .clip(CircleShape)
                        .background(parseColorHex(option.hex))
                        .border(3.dp, borderColor, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            // 选中态由 semantics 的 selected 播报，图标只作视觉补充
                            contentDescription = null,
                            // 调色板全是中深色，白色对勾在深浅两套主题下都有足够对比；
                            // 这是"内容叠在彩色块上"，没有对应的主题令牌可用
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * 实时预览：颜色首字标签 + 名称 + 预算。
 *
 * 弹窗自身就是 `AppCardBg` 卡片，这里用 `AppSubtleBg` 弱强调底
 * 而不是 `cardChrome()`，否则同色卡片套卡片只剩描边、没有层次。
 *
 * @param budget 已通过校验的预算；为 null 表示未设置（非法输入不会显示成有效金额）
 */
@Composable
private fun ListPreviewCard(
    name: String,
    colorHex: String,
    budget: Double?,
    modifier: Modifier = Modifier,
) {
    val listColor = parseColorHex(colorHex)
    val trimmedName = name.trim()
    val displayName = trimmedName.ifEmpty { "清单预览" }
    // 不用 take(1)：emoji 开头的名称会被切成孤立代理项
    val initial = firstDisplayChar(displayName)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(CardCorner))
            .background(AppSubtleBg)
            .padding(Dimens.CardPadding),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(IconTileCorner))
                .background(listColor.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = initial,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = listColor,
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = displayName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = if (trimmedName.isEmpty()) AppFgMuted else AppFg,
                maxLines = 1,
            )
            Text(
                text = if (budget != null) "预算上限：¥${formatEventPrice(budget)}" else "未设预算上限",
                style = MaterialTheme.typography.bodySmall,
                color = AppFgMuted,
            )
        }
    }
}

// 破坏性操作按钮：ui/add 的 SecondaryButton 无破坏性变体，沿用它的尺寸/圆角，只换描边与文字色
@Composable
private fun DestructiveButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(CardCorner))
            .border(1.dp, AppAccentStrong, RoundedCornerShape(CardCorner))
            .pressableClickable(onClick = onClick, haptic = false, enabled = enabled),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = AppAccentStrong,
        )
    }
}
