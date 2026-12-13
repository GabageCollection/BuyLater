@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.buylater.ui.add

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.buylater.core.design.Dimens
import com.buylater.core.design.SelectablePill
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.design.animation.pressableClickable
import com.buylater.core.design.parseColorHex
import com.buylater.core.theme.*
import com.buylater.core.util.ParsedShareProduct
import com.buylater.domain.model.Priority
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.PurchaseIntent
import com.buylater.ui.shared.form.CategoryFieldBlock
import com.buylater.ui.shared.form.CoolingPeriodFieldBlock
import com.buylater.ui.shared.form.FestivalPillsBlock
import com.buylater.ui.shared.form.PriorityFieldBlock
import com.buylater.ui.shared.form.ReminderDateField

/**
 * 渐进式快记表单：
 * 顶部大号 [ 需要买 | 再想想 ] 分段切换 → 名称 + 价格 + 场景清单直接呈现；
 * 「再想想」默认带出冷静期胶囊；其余动机、链接、购物节、分类、提醒日期按需展开。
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
    onIntentChange: (PurchaseIntent) -> Unit = {},
    onCoolingDaysChange: (Int?) -> Unit = {},
    onFestivalChange: (String?) -> Unit = {},
    onPlatformChange: (String) -> Unit = {},
    onUrlChange: (String) -> Unit = {},
    autoFocusName: Boolean = false,
    clipboardSuggestion: ParsedShareProduct? = null,
    onApplyClipboardSuggestion: (ParsedShareProduct) -> Unit = {},
    onDismissClipboardSuggestion: () -> Unit = {},
) {
    var expandedMore by remember(state.fromShare) {
        mutableStateOf(
            state.fromShare ||
                state.reason.isNotBlank() ||
                state.platform.isNotBlank() ||
                state.url.isNotBlank() ||
                state.reminderDate.isNotBlank() ||
                state.selectedFestivalId != null
        )
    }
    val nameFocusRequester = remember { FocusRequester() }
    LaunchedEffect(autoFocusName) {
        if (autoFocusName && state.name.isBlank()) {
            runCatching { nameFocusRequester.requestFocus() }
        }
    }

    val isNeed = state.intent == PurchaseIntent.NEED
    val trackAccent = if (isNeed) AppNeedAccent else AppWantAccent

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 620.dp),
    ) {
        // 1. 顶部行：双轨分段开关 + 关闭按钮
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            IntentSegmentSwitch(
                selected = state.intent,
                onSelect = onIntentChange,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onClose,
                enabled = !isSaving,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(AppSubtleBg),
            ) {
                Icon(Icons.Default.Close, contentDescription = "关闭", tint = AppFgSecondary, modifier = Modifier.size(18.dp))
            }
        }

        // 中间内容区（可滚动，默认不展开时非常紧凑）
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 剪贴板口令/链接一键识别轻提示条
            AnimatedVisibility(
                visible = clipboardSuggestion != null,
                enter = expandVertically(AnimationTokens.enter()) + fadeIn(AnimationTokens.fadeIn()),
                exit = shrinkVertically(AnimationTokens.exit()) + fadeOut(AnimationTokens.tweenStandard()),
            ) {
                clipboardSuggestion?.let { parsed ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(SmallPillCorner))
                            .background(AppWantSubtleBg)
                            .border(1.dp, AppWantAccent.copy(alpha = 0.35f), RoundedCornerShape(SmallPillCorner))
                            .pressableClickable(onClick = { onApplyClipboardSuggestion(parsed) }, haptic = false)
                            .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "检测到剪贴板${parsed.platform?.let { " · $it" } ?: "商品链接"}，点击填充",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = AppWantAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = parsed.title,
                                style = MaterialTheme.typography.bodySmall,
                                color = AppFgSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = onDismissClipboardSuggestion,
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "忽略剪贴板提示",
                                tint = AppFgMuted,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            // 2. 名称输入
            AppTextField(
                value = state.name,
                onValueChange = onNameChange,
                placeholder = if (isNeed) "还缺什么？（如：电动牙刷头、数据线）" else "想买什么？（如：机械键盘、降噪耳机）",
                textFieldModifier = Modifier.focusRequester(nameFocusRequester),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )

            // 3. 价格输入（需要买=预估价，再想想=目标价）
            AppTextField(
                value = state.targetPrice,
                onValueChange = onTargetPriceChange,
                placeholder = if (isNeed) "预估价格（可选，元）" else "目标价格（可选，元）",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                isError = state.targetPriceError != null,
                errorText = state.targetPriceError,
            )

            // 4. 再想想轨道：直接露出冷静期胶囊
            AnimatedVisibility(
                visible = !isNeed,
                enter = expandVertically(AnimationTokens.enter()) + fadeIn(AnimationTokens.fadeIn()),
                exit = shrinkVertically(AnimationTokens.exit()) + fadeOut(AnimationTokens.tweenStandard()),
            ) {
                CoolingPeriodFieldBlock(
                    coolingDays = state.coolingDays,
                    onCoolingDaysChange = onCoolingDaysChange,
                )
            }

            // 5. 单行场景清单胶囊
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("清单", style = MaterialTheme.typography.labelMedium, color = AppFgSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.availableLists, key = { it.id }) { list ->
                        SelectablePill(
                            label = list.name,
                            selected = list.id in state.selectedListIds,
                            onClick = { onSelectList(list.id) },
                            leadingDotColor = parseColorHex(list.colorHex),
                        )
                    }
                    item(key = "add_list_inline") {
                        SelectablePill(
                            label = "+ 新建清单",
                            selected = false,
                            onClick = onCreateList,
                        )
                    }
                }
                createListError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = AppDestructive)
                }
            }

            // 6. 按需展开：动机 / 链接 / 购物节 / 分类 / 提醒日期
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(SmallPillCorner))
                    .pressableClickable(onClick = { expandedMore = !expandedMore }, haptic = false)
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (expandedMore) "收起更多选项" else if (isNeed) "补充备注、链接、提醒或分类" else "补充动机、购物节、链接或分类",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = AppFgSecondary,
                )
                Text(
                    text = if (expandedMore) "收起" else "展开",
                    style = MaterialTheme.typography.labelMedium,
                    color = trackAccent,
                )
            }

            AnimatedVisibility(
                visible = expandedMore,
                enter = expandVertically(AnimationTokens.enter()) + fadeIn(AnimationTokens.fadeIn()),
                exit = shrinkVertically(AnimationTokens.exit()) + fadeOut(AnimationTokens.tweenStandard()),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    FieldBlock(if (isNeed) "备注 / 规格" else "为什么想买") {
                        AppTextField(
                            value = state.reason,
                            onValueChange = onReasonChange,
                            placeholder = if (isNeed) "可选，如型号、数量、购买渠道" else "可选，写下此刻想拥有的理由",
                            singleLine = false,
                            minLines = 2,
                            maxLines = 4,
                        )
                    }

                    if (!isNeed && state.availableFestivals.isNotEmpty()) {
                        FestivalPillsBlock(
                            selectedFestivalId = state.selectedFestivalId,
                            festivals = state.availableFestivals,
                            onFestivalChange = onFestivalChange,
                        )
                    }

                    FieldBlock("来源平台") {
                        AppTextField(
                            value = state.platform,
                            onValueChange = onPlatformChange,
                            placeholder = "如：淘宝、京东、山姆、Steam",
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        )
                    }

                    FieldBlock("商品链接") {
                        AppTextField(
                            value = state.url,
                            onValueChange = onUrlChange,
                            placeholder = "https://...",
                            isError = state.urlError != null,
                            errorText = state.urlError,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        )
                    }

                    ReminderDateField(
                        reminderDate = state.reminderDate,
                        onReminderDateChange = onReminderDateChange,
                    )

                    CategoryFieldBlock(
                        selectedCategoryId = state.category.id,
                        onCategorySelect = { onCategoryChange(ProductCategory.fromId(it)) },
                        categories = ProductCategory.entries,
                        customCategoryName = state.customCategory,
                        onCustomCategoryChange = onCustomCategoryChange,
                        allowCustomInput = true,
                    )

                    PriorityFieldBlock(
                        priority = state.priority,
                        onPriorityChange = onPriorityChange,
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        if (state.saveError != null) {
            Text(
                text = state.saveError,
                style = MaterialTheme.typography.bodySmall,
                color = AppDestructive,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }

        val saveEnabled = state.name.isNotBlank() && state.targetPriceError == null && state.urlError == null && !isSaving
        val saveBg by animateColorAsState(
            targetValue = if (isNeed) AppNeedAccent else AppFg,
            animationSpec = AnimationTokens.tweenStandard(),
            label = "saveButtonBg",
        )
        Button(
            onClick = onSave,
            enabled = saveEnabled,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(SmallPillCorner),
            colors = ButtonDefaults.buttonColors(
                containerColor = saveBg,
                contentColor = AppCardBg,
                disabledContainerColor = AppDisabledBg,
                disabledContentColor = AppFgMuted,
            ),
        ) {
            Text(
                text = when {
                    isSaving -> "保存中..."
                    isNeed -> "记入需要买"
                    else -> "记入再想想"
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/** 弹簧滑动胶囊分段开关：白色高亮指示块随需要买 / 再想想弹性平滑滑动。 */
@Composable
internal fun IntentSegmentSwitch(
    selected: PurchaseIntent,
    onSelect: (PurchaseIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isNeed = selected == PurchaseIntent.NEED
    val thumbBorder by animateColorAsState(
        targetValue = (if (isNeed) AppNeedAccent else AppWantAccent).copy(alpha = 0.55f),
        animationSpec = AnimationTokens.tweenStandard(),
        label = "intentThumbBorder",
    )

    BoxWithConstraints(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(SmallPillCorner))
            .background(AppSubtleBg)
            .padding(3.dp),
    ) {
        val segmentWidth = maxWidth / 2
        val thumbOffset by animateDpAsState(
            targetValue = if (isNeed) 0.dp else segmentWidth,
            animationSpec = AnimationTokens.springPop(dampingRatio = 0.78f),
            label = "intentThumbOffset",
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                .width(segmentWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(9.dp))
                .background(AppCardBg)
                .border(1.dp, thumbBorder, RoundedCornerShape(9.dp)),
        )

        Row(modifier = Modifier.fillMaxSize()) {
            IntentSegmentLabel(
                label = "需要买",
                isSelected = isNeed,
                accentColor = AppNeedAccent,
                onClick = { onSelect(PurchaseIntent.NEED) },
                modifier = Modifier.weight(1f),
            )
            IntentSegmentLabel(
                label = "再想想",
                isSelected = !isNeed,
                accentColor = AppWantAccent,
                onClick = { onSelect(PurchaseIntent.WANT) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun IntentSegmentLabel(
    label: String,
    isSelected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val textColor by animateColorAsState(
        targetValue = if (isSelected) AppFg else AppFgSecondary,
        animationSpec = AnimationTokens.tweenFast(),
        label = "intentLabelColor",
    )
    Row(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(9.dp))
            .semantics { this.selected = isSelected }
            .pressableClickable(onClick = onClick, haptic = false),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .background(if (isSelected) accentColor else accentColor.copy(alpha = 0.45f), CircleShape),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            color = textColor,
        )
    }
}
