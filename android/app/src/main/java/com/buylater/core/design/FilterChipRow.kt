package com.buylater.core.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.theme.*

/**
 * 暖色调筛选标签行：浅灰 pill，选中深棕灰背景 + 米白字。
 */
@Composable
fun FilterChipRow(
    label: String,
    options: List<Pair<String, String>>,
    selectedId: String?,
    onSelected: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = AppFgMuted,
            letterSpacing = 0.3.sp,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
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
        targetValue = if (selected) AppFg else AppSubtleBg,
        animationSpec = AnimationTokens.tweenFast(),
        label = "chipBg",
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) AppCardBg else AppFgSecondary,
        animationSpec = AnimationTokens.tweenFast(),
        label = "chipText",
    )

    val pillShape = RoundedCornerShape(SmallPillCorner)

    Box(
        modifier = Modifier
            .clip(pillShape)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            color = textColor,
        )
    }
}
