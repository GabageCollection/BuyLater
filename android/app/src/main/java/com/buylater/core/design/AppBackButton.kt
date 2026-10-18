package com.buylater.core.design

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.buylater.R
import com.buylater.core.design.animation.pressableClickable
import com.buylater.core.theme.AppFg

@Composable
internal fun AppBackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(Dimens.TopActionSize)
            .clip(CircleShape)
            .pressableClickable(onClick = onClick, haptic = false),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_arrow_back),
            contentDescription = "返回",
            modifier = Modifier.size(22.dp),
            colorFilter = ColorFilter.tint(AppFg),
        )
    }
}
