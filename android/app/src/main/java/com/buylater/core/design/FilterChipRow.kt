package com.buylater.core.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.buylater.core.theme.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buylater.core.design.animation.AnimationTokens

@Composable
fun FilterChipRow(
    label: String,
    options: List<Pair<String, String>>,
    selectedId: String?,
    onSelected: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        // iOS 风格筛选标签标题：小字号、大写感、字母间距
        Text(
            label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = BuyLaterMuted,
            letterSpacing = 0.5.sp,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // "全部" 按钮
            FilterChipPill(
                text = "全部",
                selected = selectedId == null,
                onClick = { onSelected(null) },
            )
            options.forEach { (id, name) ->
                FilterChipPill(
                    text = name,
                    selected = selectedId == id,
                    onClick = { onSelected(id) },
                )
            }
        }
    }
}

@Composable
private fun FilterChipPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(
        targetValue = if (selected) BuyLaterAccent else BuyLaterCard,
        animationSpec = AnimationTokens.tweenFast(),
        label = "chipBg",
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) BuyLaterAccentOn else BuyLaterFg2,
        animationSpec = AnimationTokens.tweenFast(),
        label = "chipText",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) BuyLaterAccent else BuyLaterInputBorder,
        animationSpec = AnimationTokens.tweenFast(),
        label = "chipBorder",
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.03f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "chipScale",
    )

    val pillShape = RoundedCornerShape(percent = 50)

    Box(
        modifier = Modifier
            .clip(pillShape)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .background(bg)
            .border(1.dp, borderColor, pillShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = textColor,
        )
    }
}
