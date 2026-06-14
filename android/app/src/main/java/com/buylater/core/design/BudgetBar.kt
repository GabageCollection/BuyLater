package com.buylater.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.buylater.core.theme.BuyLaterDanger
import com.buylater.core.theme.BuyLaterSuccess
import com.buylater.core.theme.BuyLaterWarn

@Composable
fun BudgetBar(percentage: Int, modifier: Modifier = Modifier) {
    val color = when {
        percentage > 100 -> BuyLaterDanger
        percentage > 80 -> BuyLaterWarn
        else -> BuyLaterSuccess
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(MaterialTheme.colorScheme.surface),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction = minOf(percentage, 100) / 100f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(3.dp))
                .background(color),
        )
    }
}
