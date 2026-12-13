package com.buylater.core.design

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.design.animation.pressableClickable
import com.buylater.core.theme.*

/**
 * 方向 A 统一顶栏图标按钮：IconTileCorner 圆角 + 卡片底色 + 1dp 描边，
 * 供主屏「清单」、「记录」与「清单详情」共用，消除一二级页顶栏按钮样式割裂。
 */
@Composable
fun TopIconButton(
    @DrawableRes icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
) {
    val bg by animateColorAsState(
        targetValue = if (active) AppSubtleBg else AppCardBg,
        animationSpec = AnimationTokens.tweenFast(),
        label = "topIconBg",
    )
    val border by animateColorAsState(
        targetValue = if (active) AppFg.copy(alpha = 0.25f) else AppBorder,
        animationSpec = AnimationTokens.tweenFast(),
        label = "topIconBorder",
    )
    val tint by animateColorAsState(
        targetValue = if (active) AppFg else AppFgSecondary,
        animationSpec = AnimationTokens.tweenFast(),
        label = "topIconTint",
    )
    Box(
        modifier = modifier
            .size(Dimens.TopActionSize)
            .clip(RoundedCornerShape(IconTileCorner))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(IconTileCorner))
            .pressableClickable(onClick = onClick, haptic = false),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = icon),
            contentDescription = contentDescription,
            modifier = Modifier.size(20.dp),
            colorFilter = ColorFilter.tint(tint),
        )
    }
}

/**
 * 方向 A 瑞士工具风空状态卡片：语义圆点 + 简洁标题与引导文案，无 Emoji 噪音。
 */
@Composable
fun SwissEmptyCard(
    title: String,
    subtitle: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .cardChrome()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(accentColor, CircleShape),
        )
        Text(text = title, style = MaterialTheme.typography.headlineSmall, color = AppFg)
        Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = AppFgSecondary)
    }
}
