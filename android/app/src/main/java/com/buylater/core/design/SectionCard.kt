package com.buylater.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buylater.core.theme.*

/**
 * 通用信息卡片：暖白背景、1px 暖灰边框、18dp 圆角、极淡阴影。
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
            .clip(RoundedCornerShape(CardCorner))
            .border(1.dp, AppBorder, RoundedCornerShape(CardCorner))
            .background(AppCardBg)
            .shadow(
                elevation = 1.dp,
                shape = RoundedCornerShape(CardCorner),
                ambientColor = AppShadow,
                spotColor = AppShadow,
            )
            .padding(20.dp),
    ) {
        Text(
            title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = AppFgMuted,
            letterSpacing = 0.3.sp,
            modifier = Modifier.padding(bottom = 14.dp),
        )
        content()
    }
}

/**
 * 信息行 - 用于卡片内的标签-值对。
 */
@Composable
fun InfoRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = AppFg,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            fontSize = 14.sp,
            color = AppFgMuted,
        )
        Text(
            value,
            fontSize = 14.sp,
            color = valueColor,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.widthIn(max = 200.dp),
        )
    }
}
