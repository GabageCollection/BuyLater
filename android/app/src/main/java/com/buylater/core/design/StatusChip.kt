package com.buylater.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buylater.core.theme.statusBgColor
import com.buylater.domain.model.ProductStatus

@Composable
fun StatusChip(
    status: ProductStatus,
    modifier: Modifier = Modifier,
) {
    Text(
        text = status.displayName,
        color = Color(status.color),
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(statusBgColor(Color(status.color)))
            .padding(horizontal = 10.dp, vertical = 3.dp),
    )
}
