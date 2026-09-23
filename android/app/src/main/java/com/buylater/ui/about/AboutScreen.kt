package com.buylater.ui.about

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.buylater.BuildConfig
import com.buylater.core.design.animation.pressableClickable
import com.buylater.core.theme.*

/** 主要开源依赖（均以 Apache License 2.0 发布） */
private val OPEN_SOURCE_LIBS = listOf(
    "Jetpack Compose",
    "Kotlin Coroutines",
    "Room",
    "Dagger Hilt",
    "Navigation",
    "WorkManager",
    "Coil",
)

/**
 * 关于页：应用信息、简介与开源许可入口。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    onBack: () -> Unit,
) {
    var showLicensesDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "关于",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = AppFg,
                    )
                },
                navigationIcon = {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .pressableClickable(onClick = onBack, haptic = false),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回",
                            modifier = Modifier.size(22.dp),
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
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = "BuyLater",
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = AppFg,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Normal,
                    color = AppFgSecondary,
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "BuyLater 是你的「反购物车」。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppFg,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "记录那些「想买但暂时不买」的东西，在购物节、降价或提醒到来时，再冷静地决定要不要买。",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppFgSecondary,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(24.dp))

                AboutLinkRow(label = "开源许可", onClick = { showLicensesDialog = true })
            }

            Text(
                text = "Made with ❤️ for mindful shopping",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Normal,
                color = AppFgMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 40.dp),
            )
        }
    }

    if (showLicensesDialog) {
        AlertDialog(
            onDismissRequest = { showLicensesDialog = false },
            title = { Text("开源许可") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OPEN_SOURCE_LIBS.forEach { name ->
                        Text(name, style = MaterialTheme.typography.titleSmall)
                    }
                    Text(
                        "以上均以 Apache License 2.0 发布",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Normal,
                        color = AppFgSecondary,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showLicensesDialog = false }) {
                    Text("关闭")
                }
            },
        )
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
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = AppAccent,
        )
    }
}
