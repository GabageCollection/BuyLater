package com.buylater.ui.festival.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buylater.core.theme.BuyLaterAccent
import com.buylater.core.theme.BuyLaterFg
import com.buylater.core.theme.BuyLaterMuted

@Composable
fun ReviewStatItem(
    label: String,
    value: String,
    subtext: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = BuyLaterFg)
        Spacer(Modifier.height(4.dp))
        Text(label, fontSize = 12.sp, color = BuyLaterMuted)
        Spacer(Modifier.height(2.dp))
        Text(subtext, fontSize = 11.sp, color = BuyLaterAccent)
    }
}
