package com.buylater.ui.shared.form

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.buylater.core.theme.AppCardBg

@Composable
internal fun Modifier.formSheetContentChrome(): Modifier =
    this
        .fillMaxWidth()
        .fillMaxHeight(0.9f)
        .background(AppCardBg)
        .padding(horizontal = 24.dp)
        .padding(top = 12.dp, bottom = 32.dp)
        .imePadding()
