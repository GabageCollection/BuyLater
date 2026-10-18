package com.buylater.ui.add

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import com.buylater.core.theme.AppAccentStrong
import com.buylater.core.util.formatEventPrice
import com.buylater.core.util.validatePriceInput
import com.buylater.domain.model.Product

@Composable
internal fun PurchaseDialog(
    product: Product,
    isSaving: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onConfirm: (Double?) -> Unit,
) {
    var price by rememberSaveable(product.id) { mutableStateOf(product.currentPrice?.let(::formatEventPrice).orEmpty()) }
    val valid = validatePriceInput(price) != null
    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text("标记已购买") },
        text = {
            Column {
                Text("记录「${product.title}」的实际成交价；留空使用当前价。")
                AppTextField(price, { if (!isSaving) price = it }, "实际成交价（可选）",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = !valid, errorText = "请输入有效金额，最多两位小数")
                error?.let { Text(it, color = AppAccentStrong) }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(price.toDoubleOrNull()) }, enabled = valid && !isSaving) {
                Text(if (isSaving) "保存中..." else "确认已购买")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !isSaving) { Text("取消") } },
    )
}
