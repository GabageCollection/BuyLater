package com.buylater.core.design

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import com.buylater.core.design.animation.AnimationTokens
import com.buylater.core.design.animation.pressableClickable
import com.buylater.core.theme.*

/** 可折叠分区标题行：标题 + 数量（可选描述）+ 展开箭头，商品概览页与清单详情页共用。 */
@Composable
fun GroupHeader(
    title: String,
    count: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    description: String? = null,
    carded: Boolean = true,
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = AnimationTokens.tweenFast(),
        label = "groupArrowRotation",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (carded) Modifier.cardChrome() else Modifier)
            .pressableClickable(onClick = onToggle, haptic = false)
            .padding(
                horizontal = if (carded) 16.dp else 0.dp,
                vertical = if (carded) 13.dp else 2.dp,
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = if (carded) MaterialTheme.typography.titleMedium else AppSectionHeader,
                color = AppFg,
            )
            Text(
                text = description?.let { "$count 件 · $it" } ?: "$count 件",
                style = if (carded) MaterialTheme.typography.labelMedium else AppNumLabel,
                color = AppFgSecondary,
            )
        }
        Icon(
            imageVector = Icons.Default.KeyboardArrowDown,
            contentDescription = if (expanded) "折叠" else "展开",
            tint = AppFgSecondary,
            modifier = Modifier
                .size(if (carded) 20.dp else 16.dp)
                .rotate(rotation),
        )
    }
}

