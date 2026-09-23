package com.buylater.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.buylater.core.theme.AppBorder
import com.buylater.core.theme.AppCardBg
import com.buylater.core.theme.CardCorner

/**
 * 卡片的标准外壳：CardCorner 圆角裁切 + 1dp 暖灰描边 + 卡片背景，无投影。
 *
 * 全项目所有"卡片"（商品行、分组标题、区块卡片、列表项容器等）都用它拼装，
 * 不要在各处重写这三行修饰符；卡片内部的内边距用 Dimens.CardPadding。
 */
@Composable
fun Modifier.cardChrome(): Modifier = this
    .clip(RoundedCornerShape(CardCorner))
    .border(1.dp, AppBorder, RoundedCornerShape(CardCorner))
    .background(AppCardBg)
