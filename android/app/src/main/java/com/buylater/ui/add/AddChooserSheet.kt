@file:OptIn(ExperimentalMaterial3Api::class)

package com.buylater.ui.add

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.buylater.R
import com.buylater.core.design.AppBottomSheet
import com.buylater.core.design.animation.pressableClickable
import com.buylater.core.design.cardChrome
import com.buylater.core.theme.AppCardBg
import com.buylater.core.theme.AppFg
import com.buylater.core.theme.AppFgMuted
import com.buylater.core.theme.AppSubtleBg
import com.buylater.core.theme.IconTileCorner

/**
 * 全局 FAB 点击后的添加选择面板：先选"添加商品 / 新建清单"，再进入各自的弹窗表单。
 */
@Composable
fun AddChooserSheet(
    onAddProduct: () -> Unit,
    onAddList: () -> Unit,
    onDismiss: () -> Unit,
) {
    AppBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppCardBg)
                .padding(horizontal = 24.dp)
                .padding(top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "添加",
                style = MaterialTheme.typography.headlineMedium,
                color = AppFg,
                modifier = Modifier.padding(bottom = 4.dp),
            )

            AddChooserRow(
                iconRes = R.drawable.ic_products,
                title = "添加商品",
                subtitle = "记录一个想买的东西",
                onClick = onAddProduct,
            )
            AddChooserRow(
                iconRes = R.drawable.ic_lists,
                title = "新建清单",
                subtitle = "把想买的整理成一组",
                onClick = onAddList,
            )

            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsBottomHeight(WindowInsets.navigationBars)
            )
        }
    }
}

@Composable
private fun AddChooserRow(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .cardChrome()
            .pressableClickable(onClick = onClick, haptic = false)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(IconTileCorner))
                .background(AppSubtleBg),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(22.dp),
                colorFilter = ColorFilter.tint(AppFg),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = AppFg,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = AppFgMuted,
            )
        }
    }
}
