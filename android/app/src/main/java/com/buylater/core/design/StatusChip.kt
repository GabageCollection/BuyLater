package com.buylater.core.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.theme.*
import com.buylater.domain.model.ProductStatus

/**
 * 状态胶囊标签：展示对外简化的三档状态文案（记录中 / 等待中 / 该做决定了）；
 * 默认弱文字，需要关注（待复盘/可购买）时叠一层陶土色弱背景。
 *
 * 状态切换（如 待复盘 → 已购买）时文字色与背景色平滑过渡，不再瞬时跳变；
 * 两种呈现共用同一套内边距，避免切换瞬间整体宽度跳动。
 */
@Composable
fun StatusChip(
    status: ProductStatus,
    modifier: Modifier = Modifier,
) {
    val needsAttention = status == ProductStatus.REVIEW_DUE || status == ProductStatus.READY_TO_BUY

    val textColor by animateColorAsState(
        targetValue = if (needsAttention) AppAccentStrong else AppFgMuted,
        animationSpec = AnimationTokens.tweenStandard(),
        label = "statusChipText",
    )
    val containerColor by animateColorAsState(
        targetValue = if (needsAttention) AppAccent.copy(alpha = 0.10f) else Color.Transparent,
        animationSpec = AnimationTokens.tweenStandard(),
        label = "statusChipContainer",
    )
    // 强弱状态之间用不同的字重呈现；颜色已平滑过渡，字重随状态直出即可
    Text(
        text = status.simpleDisplayName,
        color = textColor,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (needsAttention) FontWeight.Medium else FontWeight.Normal,
        modifier = modifier
            .clip(CircleShape)
            .background(containerColor)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}