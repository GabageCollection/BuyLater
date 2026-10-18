package com.buylater.ui.lists.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.buylater.core.design.Dimens
import com.buylater.core.design.ProductCategoryIcon
import com.buylater.core.design.ProductRow
import com.buylater.core.design.SkeletonRows
import com.buylater.core.design.animation.pressableClickable
import com.buylater.core.design.cardChrome
import com.buylater.core.design.parseColorHex
import com.buylater.core.theme.*
import com.buylater.core.util.firstDisplayChar
import com.buylater.core.util.formatFestivalDate
import com.buylater.core.util.formatPrice
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.ShoppingList
import com.buylater.ui.lists.ListsUiState
import com.buylater.ui.lists.UpcomingFestival
import java.time.Instant
import java.time.temporal.ChronoUnit

@Composable
internal fun ListsView(
    uiState: ListsUiState,
    onListClick: (String) -> Unit,
    onProductClick: (String) -> Unit,
    onAllProductsClick: () -> Unit,
    onCoolAgain: (Product) -> Unit,
    onBuy: (Product) -> Unit,
    onAbandon: (Product) -> Unit,
    onDecisionClick: () -> Unit,
    onWaitingClick: () -> Unit,
) {
    if (uiState.isLoading) {
        SkeletonRows(count = 4, modifier = Modifier.fillMaxSize().padding(20.dp))
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = Dimens.BottomDockClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        uiState.actionError?.let { item { Text(it, color = AppAccentStrong) } }
        if (uiState.decisionProducts.isNotEmpty()) {
            item { SectionHeader("该做决定了 · ${uiState.decisionCount} 件", action = onDecisionClick) }
            items(uiState.decisionProducts, key = { "decision-${it.id}" }) { product ->
                DecisionCard(product, { onProductClick(product.id) }, { onCoolAgain(product) }, { onBuy(product) },
                    { onAbandon(product) }, product.id !in uiState.busyProductIds)
            }
        }
        if (uiState.lists.isNotEmpty()) {
            item { SectionHeader("我的清单", "${uiState.lists.size} 个") }
            items(uiState.lists.chunked(2), key = { "lists-${it.first().id}" }) { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { list -> ListCard(list, uiState.listProductCounts[list.id] ?: 0, { onListClick(list.id) }, Modifier.weight(1f)) }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        if (uiState.activeProductCount == 0) {
            item {
                Column(Modifier.fillMaxWidth().cardChrome().padding(20.dp)) {
                    Text(if (uiState.historyCount > 0) "暂时没有待办计划" else "记下第一件想买的东西", style = MaterialTheme.typography.headlineSmall, color = AppFg)
                    Text(if (uiState.historyCount > 0) "历史记录仍在全部商品中。" else "点右下角 +，给冲动一点思考时间。", color = AppFgSecondary)
                    if (uiState.historyCount > 0) TextButton(onAllProductsClick) { Text("查看历史记录") }
                }
            }
        }
        if (uiState.waitingProducts.isNotEmpty()) {
            item { SectionHeader("等待中 · ${uiState.waitingCount} 件", action = onWaitingClick) }
            items(uiState.waitingProducts, key = { "waiting-${it.id}" }) { product ->
                ProductRow(product, { onProductClick(product.id) }, showDivider = false, prototypeStyle = true)
            }
        }
        uiState.upcomingFestival?.let { upcoming ->
            item {
                if (upcoming.waitingCount > 0) FestivalCard(upcoming)
                else Text("下个购物节：${upcoming.festival.name} · ${formatFestivalDate(upcoming.festival.date)}", style = AppNumLabel, color = AppFgSecondary,
                    modifier = Modifier.padding(vertical = 8.dp))
            }
        }
        if (uiState.recentProducts.isNotEmpty()) {
            item { SectionHeader("其他最近记录", action = onAllProductsClick) }
            items(uiState.recentProducts, key = { "recent-${it.id}" }) { product ->
                ProductRow(product, { onProductClick(product.id) }, showDivider = false, prototypeStyle = true)
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, meta: String? = null, action: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(title, style = MaterialTheme.typography.headlineMedium, color = AppFg)
        if (action != null) {
            Text(
                "查看全部",
                modifier = Modifier.heightIn(min = Dimens.TouchTarget).pressableClickable(onClick = action, haptic = false).padding(8.dp).wrapContentHeight(),
                style = MaterialTheme.typography.bodySmall,
                color = AppFgSecondary,
            )
        } else if (meta != null) {
            Text(meta, style = AppNumLabel, color = AppFgSecondary)
        }
    }
}

@Composable
private fun DecisionCard(product: Product, onOpen: () -> Unit, onCoolAgain: () -> Unit, onBuy: () -> Unit, onAbandon: () -> Unit, enabled: Boolean) {
    Column(
        modifier = Modifier.fillMaxWidth().cardChrome().padding(Dimens.CardPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().pressableClickable(onClick = onOpen, haptic = false),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.size(Dimens.ProductTileSize), contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier.fillMaxSize().background(AppSubtleBg, RoundedCornerShape(IconTileCorner)),
                    contentAlignment = Alignment.Center,
                ) { ProductCategoryIcon(product.categoryId) }
                Box(
                    modifier = Modifier.align(Alignment.TopEnd).padding(2.dp).size(Dimens.StatusDotSize)
                        .background(AppStatusAttention, CircleShape),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(product.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                    color = AppFg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(3.dp))
                val days = ChronoUnit.DAYS.between(product.coolingStartAt ?: product.createdAt, com.buylater.core.util.LocalAppNow.current).coerceAtLeast(1)
                Text(
                    if (product.status == ProductStatus.READY_TO_BUY) "购买条件已满足，可以做决定了" else "冷静了 $days 天，回头看看还要不要",
                    style = MaterialTheme.typography.bodySmall, color = AppFgSecondary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }

        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onCoolAgain, enabled = enabled, modifier = Modifier.weight(1f).height(44.dp),
                shape = AppShapes.small, contentPadding = PaddingValues(0.dp)) {
                Text("7 天后再看", color = AppFgSecondary)
            }
            Button(onClick = onBuy, enabled = enabled, modifier = Modifier.weight(1f).height(44.dp),
                shape = AppShapes.small,
                colors = ButtonDefaults.buttonColors(containerColor = AppFg, contentColor = AppCardBg),
                contentPadding = PaddingValues(0.dp)) {
                Text("买了")
            }
        }
        TextButton(onClick = onAbandon, enabled = enabled, modifier = Modifier.fillMaxWidth()) { Text("不再需要，放弃", color = AppFgSecondary) }
    }
}

@Composable
private fun FestivalCard(upcoming: UpcomingFestival) {
    Column(modifier = Modifier.fillMaxWidth().cardChrome().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(upcoming.festival.name, style = MaterialTheme.typography.displayMedium, color = AppFg)
                Spacer(Modifier.height(4.dp))
                Text("${formatFestivalDate(upcoming.festival.date)} · ${upcoming.waitingCount} 件商品等它",
                    style = MaterialTheme.typography.bodySmall, color = AppFgSecondary)
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text("${upcoming.daysUntil}", style = AppDisplayHero, color = AppFg)
                Text("天", style = MaterialTheme.typography.labelLarge, color = AppFgSecondary, modifier = Modifier.padding(bottom = 6.dp))
            }
        }
        if (upcoming.waitingCount > 0) {
            Text(if (upcoming.unknownPriceCount == upcoming.waitingCount) "计划金额待补充"
                else "已计划 ${formatPrice(upcoming.plannedAmount)}" + if (upcoming.unknownPriceCount > 0) " · ${upcoming.unknownPriceCount} 件价格未知" else "",
                style = AppNumLabel, color = AppFgSecondary)
        }
    }
}

@Composable
internal fun ListCard(list: ShoppingList, productCount: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val listColor = parseColorHex(list.colorHex)
    Column(
        modifier = modifier.fillMaxWidth().cardChrome().pressableClickable(onClick = onClick, haptic = false)
            .padding(Dimens.CardPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier.size(44.dp).background(listColor.copy(alpha = 0.12f), RoundedCornerShape(IconTileCorner)),
            contentAlignment = Alignment.Center,
        ) {
            Text(firstDisplayChar(list.name), style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold, color = listColor)
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(list.name, style = MaterialTheme.typography.titleMedium, color = AppFg,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("$productCount 件商品", style = MaterialTheme.typography.bodySmall, color = AppFgMuted)
        }
    }
}
