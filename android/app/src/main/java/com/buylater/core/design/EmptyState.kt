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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.theme.AppFg
import com.buylater.core.theme.AppFgSecondary
import com.buylater.core.theme.AppEmptyStateIcon

/**
 * 温和的空状态：用引导性问题替代“暂无数据”。
 */
@Composable
fun EmptyState(
    icon: String,
    message: String,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    carded: Boolean = false,
    title: String? = null,
    subtitle: String? = null,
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
        // 卡片模式不绘制图标，或系统移除动画时，不启动浮动循环。
        // 从卡片模式切回图标模式时，浮动动画从初始位置重新开始。
        val floatOffset by if (!carded && AnimationTokens.isMotionEnabled) {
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
            remember { mutableFloatStateOf(0f) }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (carded) Modifier.cardChrome() else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = if (carded) Modifier.padding(horizontal = 20.dp, vertical = 28.dp) else Modifier,
            ) {
                if (!carded) {
                    Text(
                        text = icon,
                        fontSize = AppEmptyStateIcon,
                        modifier = Modifier.graphicsLayer { translationY = floatOffset },
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
                if (carded && title != null) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = AppFg,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
                Text(
                    text = subtitle ?: message,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppFgSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = if (carded) 0.dp else 40.dp),
                )
            }
        }
    }
}
