package com.buylater.ui.festival.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.theme.AppAccentStrong
import com.buylater.core.theme.AppCardBg
import com.buylater.core.theme.AppFg
import com.buylater.core.theme.AppFgMuted
import com.buylater.core.theme.AppFgSecondary

/**
 * 信息汇总页统计项：大数字 + 弱说明。
 */
@Composable
fun ReviewStatItem(
    label: String,
    value: String,
    subtext: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        AnimatedContent(
            targetState = value,
            transitionSpec = {
                (slideInVertically(animationSpec = AnimationTokens.enter()) { it / 2 } + fadeIn(AnimationTokens.fadeIn())) togetherWith
                    (slideOutVertically(animationSpec = AnimationTokens.exit()) { -it / 2 } + fadeOut(AnimationTokens.tweenStandard()))
            },
            label = "reviewStatValue",
        ) { v ->
            Text(v, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = AppFg)
        }
        Spacer(Modifier.height(3.dp))
        Text(label, fontSize = 12.sp, color = AppFgMuted)
        Spacer(Modifier.height(2.dp))
        Text(subtext, fontSize = 11.sp, color = AppFgSecondary)
    }
}
