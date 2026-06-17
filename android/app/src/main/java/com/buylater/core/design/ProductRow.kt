package com.buylater.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buylater.core.util.formatPrice
import com.buylater.domain.model.PRESET_FESTIVALS
import com.buylater.domain.model.Product
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun ProductRow(
    product: Product,
    onClick: () -> Unit,
    showDivider: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 类型图标 - 浅灰圆角背景
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(
                        Color(0xFFF5F6FA),
                        RoundedCornerShape(12.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(getCategoryEmoji(product.categoryId), fontSize = 22.sp)
            }

            // 信息区
            Column(modifier = Modifier.weight(1f)) {
                // 第一行：商品名称
                Text(
                    text = product.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF1C1C1E),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                // 第二行：状态名 + 价格信息
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = product.status.displayName,
                        color = Color(product.status.color),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    if (product.currentPrice != null) {
                        Text(
                            text = "¥${String.format("%.0f", product.currentPrice)}",
                            color = Color(0xFF86868B),
                            fontSize = 12.sp,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        )
                    }
                    // 目标价差额
                    if (product.targetPrice != null && product.currentPrice != null) {
                        val gap = product.currentPrice - product.targetPrice
                        if (gap > 0) {
                            Text(
                                text = "差¥${String.format("%.0f", gap)}",
                                color = Color(0xFFFF9500),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        } else if (gap <= 0) {
                            Text(
                                text = "✓达目标",
                                color = Color(0xFF34C759),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
                // 第三行：标签 + 购物节信息
                val tags = buildTagList(product)
                val festivalInfo = buildFestivalInfo(product)
                if (tags.isNotEmpty() || festivalInfo != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (festivalInfo != null) {
                            Text(
                                text = festivalInfo,
                                fontSize = 11.sp,
                                color = Color(0xFF0A84FF),
                                modifier = Modifier
                                    .background(Color(0xFFEAF4FF), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                maxLines = 1,
                            )
                        }
                        tags.take(2).forEach { tag ->
                            Text(
                                text = tag,
                                fontSize = 11.sp,
                                color = Color(0xFF424245),
                                modifier = Modifier
                                    .background(Color(0xFFF5F5F7), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // 右侧：日期
            val dateStr = formatListDate(product.createdAt)
            if (dateStr != null) {
                Text(
                    dateStr,
                    fontSize = 10.sp,
                    color = Color(0xFF86868B),
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
        }

        if (showDivider) {
            HorizontalDivider(color = Color(0xFFE5E5EA))
        }
    }
}

private fun buildTagList(product: Product): List<String> {
    val tags = mutableListOf<String>()
    tags.addAll(product.tags)
    product.festivalId?.let { fid ->
        val f = PRESET_FESTIVALS.find { it.id == fid }
        if (f != null && f.name !in tags) {
            tags.add(f.name)
        }
    }
    return tags
}

private fun buildFestivalInfo(product: Product): String? {
    val festivalId = product.festivalId ?: return null
    val festival = PRESET_FESTIVALS.find { it.id == festivalId } ?: return null
    val days = com.buylater.domain.model.getDaysUntil(festival.date)
    return "${festival.name} 还有 ${days} 天"
}

private fun formatListDate(instant: java.time.Instant?): String? {
    if (instant == null) return null
    return instant.atZone(ZoneId.systemDefault())
        .toLocalDateTime()
        .format(DateTimeFormatter.ofPattern("M/d"))
}

private fun buildPriceText(product: Product): String {
    return when {
        product.currentPrice != null -> {
            val current = "¥${String.format("%.0f", product.currentPrice)}"
            if (product.targetPrice != null) {
                "$current → ¥${String.format("%.0f", product.targetPrice)}"
            } else {
                current
            }
        }
        product.targetPrice != null -> "→ ¥${String.format("%.0f", product.targetPrice)}"
        else -> ""
    }
}

private fun getCategoryEmoji(categoryId: String): String {
    return when (categoryId) {
        "game-cart" -> "🎮"
        "digital-game" -> "💾"
        "dlc" -> "📦"
        "game-console" -> "🕹️"
        "game-accessory" -> "🎧"
        "digital" -> "📱"
        "peripheral" -> "⌨️"
        "collectible" -> "💎"
        "daily" -> "🏠"
        "food" -> "🛒"
        else -> "📌"
    }
}
