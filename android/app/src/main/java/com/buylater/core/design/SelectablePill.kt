package com.buylater.core.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.design.animation.pressableClickable
import com.buylater.core.theme.AppBorder
import com.buylater.core.theme.AppCardBg
import com.buylater.core.theme.AppFg
import com.buylater.core.theme.AppFgSecondary
import com.buylater.core.theme.CapsuleShape

enum class SelectablePillVariant {
    OUTLINED,
    FILLED,
}

/**
 * 全项目唯一的可选 pill：快速标签、筛选面板、表单选项一律用它。
 *
 * 原型样式：全圆胶囊、始终描边；选中态使用 5% 主色弱底和选中色描边，不使用实心反白。
 * 底色、文字色、描边色都随选中态过渡，整组 pill 切换时不会跳变。
 *
 * @param bordered 为兼容既有调用点保留；原型化后所有 pill 统一显示描边
 * @param selectedContainerColor 选中态描边与弱底颜色，默认主文字色；设置页可传 AppAccent
 * @param leadingDotColor 前置圆点（购物节/清单的颜色标识），null 时不显示
 */
@Composable
fun SelectablePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    bordered: Boolean = false,
    selectedContainerColor: Color = AppFg,
    leadingDotColor: Color? = null,
    variant: SelectablePillVariant = SelectablePillVariant.OUTLINED,
    leadingContent: (@Composable () -> Unit)? = null,
) {
    val selectedBackground = selectedContainerColor.copy(alpha = 0.05f)
    val containerColor by animateColorAsState(
        targetValue = when {
            variant == SelectablePillVariant.FILLED && selected -> selectedContainerColor
            selected -> selectedBackground
            else -> Color.Transparent
        },
        animationSpec = AnimationTokens.tweenFast(),
        label = "selectablePillContainer",
    )
    val textColor by animateColorAsState(
        targetValue = if (variant == SelectablePillVariant.FILLED && selected) AppCardBg
        else if (selected) selectedContainerColor else AppFgSecondary,
        animationSpec = AnimationTokens.tweenFast(),
        label = "selectablePillText",
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            variant == SelectablePillVariant.FILLED && selected -> selectedContainerColor
            selected -> selectedContainerColor
            else -> AppBorder
        },
        animationSpec = AnimationTokens.tweenFast(),
        label = "selectablePillBorder",
    )

    Row(
        modifier = modifier
            .clip(CapsuleShape)
            .background(containerColor)
            .border(1.dp, borderColor, CapsuleShape)
            .semantics { this.selected = selected }
            .pressableClickable(onClick = onClick, haptic = false)
            .heightIn(min = Dimens.TouchTarget)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingContent != null) {
            leadingContent()
            Spacer(modifier = Modifier.width(6.dp))
        } else if (leadingDotColor != null) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(leadingDotColor, CircleShape),
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = textColor,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
        )
    }
}
