package com.buylater.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buylater.core.theme.BuyLaterCard
import com.buylater.core.theme.BuyLaterFg
import com.buylater.core.theme.BuyLaterMuted

/**
 * 通用卡片组件 - 用于详情页信息区块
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
            .background(BuyLaterCard, RoundedCornerShape(20.dp))
            .padding(16.dp),
    ) {
        // 标题
        Text(
            title,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = BuyLaterMuted,
            letterSpacing = 0.5.sp,
            modifier = Modifier.padding(bottom = 12.dp),
        )
        // 内容
        content()
    }
}

/**
 * 信息行 - 用于卡片内的标签-值对
 */
@Composable
fun InfoRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = BuyLaterFg,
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
            color = BuyLaterMuted,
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
