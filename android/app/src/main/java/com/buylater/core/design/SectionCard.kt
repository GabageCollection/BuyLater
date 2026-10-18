package com.buylater.core.design

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.theme.*

/**
 * 通用信息卡片：[cardChrome] 标准外壳（暖白背景、1px 暖灰边框、20dp 圆角、无阴影）+ 卡片内边距。
 */
@Composable
fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .cardChrome()
            .padding(Dimens.DetailSectionCardPadding),
    ) {
        Text(
            title,
            style = MaterialTheme.typography.labelMedium,
            color = AppFgMuted,
            modifier = Modifier.padding(bottom = 12.dp),
        )
        content()
    }
}

/**
 * 信息行 - 用于卡片内的标签-值对。
 *
 * 值变化（价格、日期、状态文案等）时向滚动切换，颜色同步过渡，
 * 使详情页"编辑条件"保存后的更新不是突兀跳变。
 */
@Composable
fun InfoRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = AppFg,
) {
    val animatedValueColor by animateColorAsState(
        targetValue = valueColor,
        animationSpec = AnimationTokens.tweenStandard(),
        label = "infoRowValueColor",
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Normal,
            color = AppFgMuted,
        )
        AnimatedContent(
            targetState = value,
            transitionSpec = { AnimationTokens.statValueTransition() },
            modifier = Modifier.widthIn(max = 200.dp),
            label = "infoRowValue",
        ) { v ->
            Text(
                v,
                style = MaterialTheme.typography.labelLarge,
                color = animatedValueColor,
            )
        }
    }
}
