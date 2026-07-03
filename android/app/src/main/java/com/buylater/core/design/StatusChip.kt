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
import com.buylater.core.theme.AppAccent
import com.buylater.core.theme.AppCardBg
import com.buylater.core.theme.AppFgMuted
import com.buylater.domain.model.ProductStatus

/**
 * 状态胶囊标签：默认弱文字，需要关注时使用陶土色弱背景。
 */
@Composable
fun StatusChip(
    status: ProductStatus,
    modifier: Modifier = Modifier,
    attention: Boolean = status == ProductStatus.PENDING_DECISION,
) {
    if (attention) {
        Text(
            text = status.displayName,
            color = AppAccent,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = modifier
                .clip(RoundedCornerShape(50))
                .background(AppAccent.copy(alpha = 0.1f))
                .padding(horizontal = 10.dp, vertical = 3.dp),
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
