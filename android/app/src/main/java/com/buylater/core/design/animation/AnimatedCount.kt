package com.buylater.core.design.animation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle

@Composable
fun AnimatedCount(
    count: Int,
    style: TextStyle,
    modifier: Modifier = Modifier,
    durationMillis: Int = 400,
) {
    val animatedCount by animateIntAsState(
        targetValue = count,
        animationSpec = tween(durationMillis, easing = FastOutSlowInEasing),
        label = "animatedCount",
    )

    Text(
        text = animatedCount.toString(),
        style = style,
        modifier = modifier,
    )
}
