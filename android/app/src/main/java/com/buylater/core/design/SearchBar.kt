package com.buylater.core.design

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.buylater.core.theme.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AppSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "搜索商品名称...",
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(
                placeholder,
                fontSize = 15.sp,
                color = BuyLaterMuted,
            )
        },
        leadingIcon = {
            Icon(
                Icons.Filled.Search,
                contentDescription = "搜索",
                tint = BuyLaterMuted,
            )
        },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = BuyLaterSurface,
            focusedContainerColor = BuyLaterSurface,
            unfocusedBorderColor = Color.Transparent,
            focusedBorderColor = BuyLaterAccent,
        ),
        textStyle = LocalTextStyle.current.copy(fontSize = 17.sp),
        modifier = modifier.fillMaxWidth(),
    )
}
