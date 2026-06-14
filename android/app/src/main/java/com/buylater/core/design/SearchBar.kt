package com.buylater.core.design

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
                color = Color(0xFF86868B),
            )
        },
        leadingIcon = {
            Icon(
                Icons.Filled.Search,
                contentDescription = "搜索",
                tint = Color(0xFF6E6E73),
            )
        },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = Color(0xFFF5F5F7),
            focusedContainerColor = Color(0xFFF5F5F7),
            unfocusedBorderColor = Color.Transparent,
            focusedBorderColor = Color(0xFF0071E3),
        ),
        textStyle = LocalTextStyle.current.copy(fontSize = 17.sp),
        modifier = modifier.fillMaxWidth(),
    )
}
