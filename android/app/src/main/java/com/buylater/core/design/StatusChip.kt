package com.buylater.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buylater.core.theme.*
import com.buylater.domain.model.ProductStatus

/**
 * 状态胶囊标签：默认弱文字，需要关注时使用陶土色弱背景。
 */
@Composable
fun StatusChip(
    status: ProductStatus,
    modifier: Modifier = Modifier,
    attention: Boolean = status == ProductStatus.REVIEW_DUE || status == ProductStatus.READY_TO_BUY,
) {
    if (attention) {
        Text(
            text = status.displayName,
            color = AppAccentStrong,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = modifier
                .clip(RoundedCornerShape(50))
                .background(AppAccent.copy(alpha = 0.10f))
                .padding(horizontal = 10.dp, vertical = 4.dp),
        )
    } else {
        Text(
            text = status.displayName,
            color = AppFgMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = modifier,
        )
    }
}
