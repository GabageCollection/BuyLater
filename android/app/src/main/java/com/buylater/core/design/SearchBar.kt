package com.buylater.core.design

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.buylater.R
import com.buylater.core.design.animation.pressableClickable
import com.buylater.core.theme.AppBorder
import com.buylater.core.theme.AppCardBg
import com.buylater.core.theme.AppFg
import com.buylater.core.theme.AppFgMuted
import com.buylater.core.theme.AppFgSecondary
import com.buylater.core.theme.AppSubtleBg
import com.buylater.core.theme.SearchBarCorner

/** 暖白卡片风格搜索栏：无投影；聚焦时用 2dp 次级墨色平面描边形成清晰 focus ring。 */
@Composable
fun AppSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "搜索想买的商品...",
    onClear: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(SearchBarCorner)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .border(if (focused) 2.dp else 1.dp, if (focused) AppFgSecondary else AppBorder, shape)
            .background(AppCardBg, shape),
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
                Image(
                    painter = painterResource(id = R.drawable.ic_search),
                    contentDescription = "搜索",
                    modifier = Modifier.size(20.dp),
                    colorFilter = ColorFilter.tint(AppFgMuted),
                )
            },
            trailingIcon = if (query.isNotEmpty() && onClear != null) {
                {
                    Box(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(Dimens.TouchTarget)
                            .background(AppSubtleBg, CircleShape)
                            .pressableClickable(onClick = onClear, haptic = false)
                            .semantics { contentDescription = "清空输入" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_close),
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            colorFilter = ColorFilter.tint(AppFgSecondary),
                        )
                    }
                }
            } else null,
            singleLine = true,
            shape = shape,
            colors = TextFieldDefaults.colors(
                unfocusedContainerColor = Color.Transparent,
                focusedContainerColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                errorIndicatorColor = Color.Transparent,
                unfocusedLeadingIconColor = AppFgMuted,
                focusedLeadingIconColor = AppFgMuted,
                unfocusedPlaceholderColor = AppFgMuted,
                focusedPlaceholderColor = AppFgMuted,
                unfocusedTextColor = AppFg,
                focusedTextColor = AppFg,
                disabledContainerColor = Color.Transparent,
            ),
            textStyle = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Normal),
            modifier = Modifier
                .fillMaxWidth()
                .then(focusRequester?.let { Modifier.focusRequester(it) } ?: Modifier)
                .onFocusChanged { focused = it.isFocused },
        )
    }
}
