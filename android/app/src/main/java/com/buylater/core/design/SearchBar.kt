package com.buylater.core.design

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.buylater.core.theme.*
import androidx.compose.ui.unit.dp

/**
 * 暖白卡片风格搜索栏：轻边框、圆角胶囊、柔和 placeholder，高度约 54dp。
 */
@Composable
fun AppSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "搜索想买的商品...",
) {
    TextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(
                placeholder,
                style = MaterialTheme.typography.bodyMedium,
                color = AppFgMuted,
            )
        },
        leadingIcon = {
            Icon(
                Icons.Filled.Search,
                contentDescription = "搜索",
                tint = AppFgMuted,
                modifier = Modifier.size(20.dp),
            )
        },
        singleLine = true,
        shape = RoundedCornerShape(PillCorner),
        colors = TextFieldDefaults.colors(
            unfocusedContainerColor = AppCardBg,
            focusedContainerColor = AppCardBg,
            unfocusedIndicatorColor = AppBorder,
            focusedIndicatorColor = AppBorder,
            disabledIndicatorColor = Color.Transparent,
            errorIndicatorColor = Color.Transparent,
            unfocusedLeadingIconColor = AppFgMuted,
            focusedLeadingIconColor = AppFgMuted,
            unfocusedPlaceholderColor = AppFgMuted,
            focusedPlaceholderColor = AppFgMuted,
            unfocusedTextColor = AppFg,
            focusedTextColor = AppFg,
            disabledContainerColor = AppCardBg,
        ),
        textStyle = LocalTextStyle.current.merge(MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal)),
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp),
    )
}
