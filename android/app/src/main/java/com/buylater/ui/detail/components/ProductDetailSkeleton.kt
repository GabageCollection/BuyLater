package com.buylater.ui.detail.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.buylater.core.design.Placeholder

@Composable
fun ProductDetailSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Hero icon
        Placeholder(modifier = Modifier.size(72.dp), shape = RoundedCornerShape(18.dp))
        // Title
        Placeholder(modifier = Modifier.size(width = 180.dp, height = 24.dp))
        // Chips
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Placeholder(modifier = Modifier.size(width = 60.dp, height = 20.dp), shape = RoundedCornerShape(50))
            Placeholder(modifier = Modifier.size(width = 80.dp, height = 20.dp), shape = RoundedCornerShape(50))
        }
        // Cards
        repeat(3) {
            Placeholder(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                shape = RoundedCornerShape(20.dp),
            )
        }
    }
}
