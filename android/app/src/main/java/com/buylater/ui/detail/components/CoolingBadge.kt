package com.buylater.ui.detail.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buylater.core.theme.BuyLaterMuted
import com.buylater.core.theme.BuyLaterSurface
import com.buylater.core.theme.StatusCooling
import com.buylater.core.theme.statusBgColor
import com.buylater.core.util.CoolingRemaining

@Composable
fun CoolingBadge(remaining: CoolingRemaining, modifier: Modifier = Modifier) {
    val bg = if (remaining.expired) BuyLaterSurface else statusBgColor(StatusCooling)
    val textColor = if (remaining.expired) BuyLaterMuted else StatusCooling

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(bg, MaterialTheme.shapes.medium)
            .padding(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (remaining.expired) "✅" else "🧊",
                fontSize = 22.sp,
            )
            Column {
                Text(
                    if (remaining.expired) "冷静期已结束" else "冷静期中",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = textColor,
                )
                Text(
                    if (remaining.expired) "可以重新评估是否购买" else "剩余 ${remaining.days} 天 ${remaining.hours} 小时",
                    fontSize = 12.sp,
                    color = textColor,
                )
            }
        }
    }
}
