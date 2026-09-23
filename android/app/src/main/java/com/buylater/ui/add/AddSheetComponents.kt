@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.buylater.ui.add

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.unit.dp
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.design.animation.pressableClickable
import com.buylater.core.theme.*

internal val StepDotActive: Color
    @Composable @ReadOnlyComposable get() = AppFg
internal val StepDotInactive: Color
    @Composable @ReadOnlyComposable get() = AppBorderSubtle


@Composable
internal fun StepHeader(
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
                    // padding 在点击之后、size 之内：图标仍画 24dp，触控区放大到 32dp
                    .size(32.dp)
                    .clip(CircleShape)
                    .pressableClickable(onClick = onBack, haptic = false)
                    .padding(4.dp),
            )
        } else {
            Spacer(modifier = Modifier.width(32.dp))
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
                        .clip(CircleShape)
                        .background(dotColor)
                        // 只允许点已走过的步骤回退；跳到未来步骤会被 ViewModel 拒绝，
                        // 这里同步禁用，避免"点了没反应"的错觉
                        .pressableClickable(
                            onClick = { onStepClick(step) },
                            haptic = false,
                            enabled = isCurrent || isPast,
                        ),
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.width(32.dp))
    }
}

/** 表单字段块：统一样式的标签 + 8dp 间距 + 内容 */
@Composable
internal fun FieldBlock(label: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = AppFg,
        )
        content()
    }
}

@Composable
internal fun StepTitle(title: String, subtitle: String? = null) {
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
internal fun AppTextField(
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
                .clip(RoundedCornerShape(PillCorner))
                .background(AppCardBg)
                .border(1.dp, if (isError) AppAccentStrong else AppBorder, RoundedCornerShape(PillCorner))
                .padding(horizontal = 20.dp, vertical = 4.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            TextField(
                value = value,
                onValueChange = onValueChange,
                placeholder = {
                    Text(
                        placeholder,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Normal,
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
                textStyle = LocalTextStyle.current.merge(MaterialTheme.typography.titleMedium).copy(
                    color = AppFg,
                    fontWeight = FontWeight.Normal,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (isError && errorText != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = errorText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Normal,
                color = AppAccentStrong,
                modifier = Modifier.padding(start = 4.dp),
            )
        }
    }
}

@Composable
internal fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val containerColor = if (enabled) AppFg else AppDisabledBg
    val contentColor = if (enabled) AppCardBg else AppFgMuted

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(CardCorner))
            .background(containerColor)
            .pressableClickable(onClick = onClick, enabled = enabled),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = contentColor,
        )
    }
}

/**
 * 次要操作按钮（"直接完成"/"跳过"）：描边样式，但按压反馈与 [PrimaryButton] 一致。
 * 用 M3 OutlinedButton 只有 ripple、没有按压缩放，与同屏主按钮观感不统一。
 */
@Composable
internal fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val contentColor = if (enabled) AppFgSecondary else AppFgMuted

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(CardCorner))
            .border(1.dp, AppBorder, RoundedCornerShape(CardCorner))
            // 次要操作不触发触觉反馈，把"确认感"留给主按钮
            .pressableClickable(onClick = onClick, enabled = enabled, haptic = false),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = contentColor,
        )
    }
}


/** 保存成功反馈：勾号弹性放大 + 引导文案，短暂展示后由调用方关闭 Sheet。 */
@Composable
internal fun SaveSuccessContent(modifier: Modifier = Modifier) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.4f,
        animationSpec = AnimationTokens.springPop(),
        label = "successScale",
    )
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .clip(CircleShape)
                .background(AppAccent.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = AppAccentStrong,
                modifier = Modifier.size(32.dp),
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text("已记录，先别急", style = MaterialTheme.typography.headlineMedium, color = AppFg)
        Spacer(modifier = Modifier.height(4.dp))
        Text("到合适的时候再回来决定", style = MaterialTheme.typography.bodySmall, color = AppFgMuted)
    }
}