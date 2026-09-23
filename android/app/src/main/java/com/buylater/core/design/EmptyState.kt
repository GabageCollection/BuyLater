package com.buylater.core.design

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.theme.AppFgSecondary

/**
 * 温和的空状态：用引导性问题替代“暂无数据”。
 */
@Composable
fun EmptyState(
    icon: String,
    message: String,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(AnimationTokens.fadeIn()) + scaleIn(
            initialScale = 0.96f,
            animationSpec = AnimationTokens.tweenEmphasized(),
        ),
        exit = fadeOut(AnimationTokens.exit()),
    ) {
        // 系统"移除动画"时不启动图标浮动无限循环
        val floatOffset by if (AnimationTokens.isMotionEnabled) {
            val infiniteTransition = rememberInfiniteTransition(label = "emptyIconFloat")
            val floatDuration = (3200 * AnimationTokens.motionScale).toInt()
            infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = -3f,
                animationSpec = infiniteRepeatable(
                    animation = keyframes {
                        durationMillis = floatDuration
                        0f at 0
                        -3f at floatDuration / 2
                        0f at floatDuration
                    },
                ),
                label = "emptyIconFloatY",
            )
        } else {
            remember { mutableStateOf(0f) }
        }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = icon,
                    fontSize = 44.sp,
                    modifier = Modifier.graphicsLayer { translationY = floatOffset },
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppFgSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 40.dp),
                )
            }
        }
    }
}
