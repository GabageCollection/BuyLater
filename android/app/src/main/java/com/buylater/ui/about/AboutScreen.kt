package com.buylater.ui.about

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buylater.BuildConfig
import com.buylater.core.theme.*

/**
 * 关于页：应用信息、简介、反馈与开源许可入口。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "关于",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppFg,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回",
                            tint = AppFg,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AppWarmBg,
                    scrolledContainerColor = AppWarmBg,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AppWarmBg)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "BuyLater",
                fontSize = 32.sp,
                fontWeight = FontWeight.SemiBold,
                color = AppFg,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "v${BuildConfig.VERSION_NAME}",
                fontSize = 14.sp,
                color = AppFgMuted,
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "BuyLater 是你的「反购物车」。",
                fontSize = 16.sp,
                color = AppFg,
                textAlign = TextAlign.Center,
                lineHeight = 24.sp,
            )
            Text(
                text = "记录那些「想买但暂时不买」的东西，在购物节、降价或提醒到来时，再冷静地决定要不要买。",
                fontSize = 14.sp,
                color = AppFgSecondary,
                textAlign = TextAlign.Center,
                lineHeight = 22.sp,
            )

            Spacer(modifier = Modifier.height(24.dp))

            AboutLinkRow(label = "反馈与建议", onClick = { /* TODO */ })
            AboutLinkRow(label = "开源许可", onClick = { /* TODO */ })

            Spacer(modifier = Modifier.weight(1f))

            Text(
                text = "Made with ❤️ for mindful shopping",
                fontSize = 12.sp,
                color = AppFgMuted,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun AboutLinkRow(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TextButton(
        onClick = onClick,
        modifier = modifier,
    ) {
        Text(
            label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = AppAccentStrong,
        )
    }
}
