package com.buylater.ui.detail.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buylater.core.design.StatusChip
import com.buylater.domain.model.Product

@Composable
fun DetailHero(product: Product, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.large),
            contentAlignment = Alignment.Center,
        ) {
            Text(com.buylater.core.util.getCategoryEmoji(product.categoryId), fontSize = 36.sp)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                product.title,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 28.sp,
            )
            Spacer(modifier = Modifier.height(6.dp))
            StatusChip(status = product.status)
        }
    }
}
