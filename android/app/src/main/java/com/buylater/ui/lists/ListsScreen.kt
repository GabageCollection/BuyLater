package com.buylater.ui.lists

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import com.buylater.ui.products.StatusGroupFilter
import com.buylater.ui.add.PurchaseDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.R
import com.buylater.core.design.Dimens
import com.buylater.core.design.animation.pressableClickable
import com.buylater.core.theme.*
import com.buylater.ui.lists.components.ListsView
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductAction
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun ListsScreen(
    onListClick: (String) -> Unit,
    onProductClick: (String) -> Unit,
    onAllProductsClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onFilteredProductsClick: (StatusGroupFilter?) -> Unit = { onAllProductsClick() },
    viewModel: ListsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var pendingPurchase by remember { mutableStateOf<Product?>(null) }
    val today = uiState.now.atZone(java.time.ZoneId.systemDefault()).toLocalDate()
    val weekday = today.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.CHINA)

    Column(modifier = Modifier.fillMaxSize().background(AppWarmBg)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${today.monthValue}月${today.dayOfMonth}日 · $weekday · 共 ${uiState.activeProductCount} 件在清单里",
                    style = AppNumLabel,
                    color = AppFgSecondary,
                )
                Spacer(Modifier.height(6.dp))
                Text(text = "概览", style = AppPageTitle, color = AppFg)
            }
            TopActionButton(
                icon = R.drawable.ic_settings,
                contentDescription = "设置",
                tint = AppFgSecondary,
                onClick = onSettingsClick,
            )
        }

        ListsView(
            uiState = uiState,
            onListClick = onListClick,
            onProductClick = onProductClick,
            onAllProductsClick = onAllProductsClick,
            onCoolAgain = { viewModel.decide(it, ProductAction.CoolAgain) },
            onBuy = { pendingPurchase = it },
            onAbandon = { viewModel.decide(it, ProductAction.Abandon) },
            onDecisionClick = { onFilteredProductsClick(StatusGroupFilter.DECIDABLE) },
            onWaitingClick = { onFilteredProductsClick(StatusGroupFilter.WAITING) },
        )
    }

    pendingPurchase?.let { product ->
        PurchaseDialog(product, isSaving = product.id in uiState.busyProductIds,
            error = uiState.actionError, onDismiss = { pendingPurchase = null },
            onConfirm = { price -> viewModel.decide(product, ProductAction.MarkAsBought, price) })
        androidx.compose.runtime.LaunchedEffect(uiState.decisionProducts, uiState.busyProductIds) {
            if (product.id !in uiState.busyProductIds && uiState.actionError == null && uiState.decisionProducts.none { it.id == product.id }) pendingPurchase = null
        }
    }
}

@Composable
private fun TopActionButton(
    icon: Int,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(Dimens.TopActionSize)
            .clip(RoundedCornerShape(IconTileCorner))
            .background(AppCardBg)
            .border(1.dp, AppBorder, RoundedCornerShape(IconTileCorner))
            .pressableClickable(onClick = onClick, haptic = false),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = icon),
            contentDescription = contentDescription,
            modifier = Modifier.size(22.dp),
            colorFilter = ColorFilter.tint(tint),
        )
    }
}
