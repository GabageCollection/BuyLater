package com.buylater.ui.add

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.core.design.StatusChip
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.ProductStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProductSheet(
    viewModel: AddProductViewModel = hiltViewModel(),
    onDismiss: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    if (uiState.saved) {
        LaunchedEffect(Unit) {
            viewModel.reset()
            onDismiss()
        }
        return
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("想买什么？", style = MaterialTheme.typography.displayLarge)

            // 商品名称
            OutlinedTextField(
                value = uiState.name,
                onValueChange = viewModel::onNameChange,
                label = { Text("商品名称") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            // 商品类型 — 4列网格
            Text("商品类型", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            val mainCategories = ProductCategory.entries.take(8)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                mainCategories.chunked(4).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        row.forEach { cat ->
                            val selected = uiState.category == cat
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { viewModel.onCategoryChange(cat) }
                                    .then(
                                        if (selected) Modifier.background(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                            MaterialTheme.shapes.medium,
                                        ) else Modifier
                                    )
                                    .padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(cat.emoji, fontSize = 22.sp)
                                Text(cat.displayName, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }

            // 状态快捷选择
            Text("状态 (可选)", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ProductStatus.entries
                    .filter { it !in listOf(ProductStatus.PURCHASED, ProductStatus.ABANDONED) }
                    .forEach { st ->
                        val selected = uiState.status == st
                        StatusChip(
                            status = st,
                            modifier = Modifier
                                .clickable { viewModel.onStatusChange(st) }
                                .then(
                                    if (selected) Modifier.background(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                        MaterialTheme.shapes.extraLarge,
                                    ) else Modifier
                                ),
                        )
                    }
            }

            // 价格行
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = uiState.currentPrice,
                    onValueChange = viewModel::onCurrentPriceChange,
                    label = { Text("当前价格") },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    prefix = { Text("¥") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = uiState.targetPrice,
                    onValueChange = viewModel::onTargetPriceChange,
                    label = { Text("目标价格") },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    prefix = { Text("¥") },
                    singleLine = true,
                )
            }

            // 保存按钮
            Button(
                onClick = viewModel::save,
                modifier = Modifier.fillMaxWidth(),
                enabled = uiState.name.isNotBlank() && !uiState.isSaving,
            ) {
                Text("保存")
            }
        }
    }
}
