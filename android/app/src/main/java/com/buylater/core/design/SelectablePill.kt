package com.buylater.core.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.buylater.core.theme.AppSubtleBg
import com.buylater.core.theme.SmallPillCorner

/**
 * 全项目唯一的可选 pill：快速标签、筛选面板、表单选项一律用它。
 *
 * 选中态 [selectedContainerColor] 底 + 卡片色字，未选中弱强调底 + 次级文字；
 * 底色、文字色、描边色都随选中态过渡，整组 pill 切换时不会跳变。
 *
 * @param bordered 需要描边的场景（筛选面板）传 true；未选中描边用 AppBorder
 * @param selectedContainerColor 选中态底色，默认主文字色；需要强调色的场景（如设置页主题选择）传 AppAccent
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
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) selectedContainerColor else AppSubtleBg,
        animationSpec = AnimationTokens.tweenFast(),
        label = "selectablePillContainer",
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) AppCardBg else AppFgSecondary,
        animationSpec = AnimationTokens.tweenFast(),
        label = "selectablePillText",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) selectedContainerColor else AppBorder,
        animationSpec = AnimationTokens.tweenFast(),
        label = "selectablePillBorder",
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(SmallPillCorner))
            .background(containerColor)
            .then(
                if (bordered) {
                    Modifier.border(1.dp, borderColor, RoundedCornerShape(SmallPillCorner))
                } else {
                    Modifier
                },
            )
            .pressableClickable(onClick = onClick, haptic = false)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingDotColor != null) {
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
