@file:OptIn(ExperimentalMaterial3Api::class)

package com.buylater.ui.detail

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.buylater.core.design.AppBottomSheet
import com.buylater.core.design.FormSheetDragScale
import com.buylater.core.design.rememberGuardedFormSheetState
import com.buylater.core.theme.AppAccentStrong
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import com.buylater.domain.model.ShoppingList
import com.buylater.domain.model.isTerminal
import com.buylater.domain.model.Priority
import com.buylater.domain.model.Product
import com.buylater.domain.model.ShoppingFestival
import com.buylater.ui.shared.form.formSheetContentChrome

private val ProductEditFormSaver = listSaver<ProductEditFormState, String>(
    save = {
        listOf(
            it.title, it.reason, it.categoryId, it.priority.id, it.currentPrice,
            it.targetPrice, it.festivalId.orEmpty(), it.reminderDate, it.platform, it.url, it.note,
            Json.encodeToString(it.listIds), it.tags, it.seriesName, it.coolingDays?.toString().orEmpty(),
            it.coolingChanged.toString(), it.festivalDate.orEmpty(),
        )
    },
    restore = {
        ProductEditFormState(
            it[0], it[1], it[2], Priority.fromId(it[3]), it[4], it[5],
            it[6].ifEmpty { null }, it[7], it[8], it[9], it[10],
            Json.decodeFromString<List<String>>(it[11]), it[12], it[13], it[14].toIntOrNull(),
            it[15].toBoolean(), it[16].ifEmpty { null },
        )
    },
)

@Composable
fun EditConditionsSheet(
    product: Product,
    festivals: List<ShoppingFestival>,
    onSave: (Product) -> Unit,
    onDismiss: () -> Unit,
    isSaving: Boolean = false,
    saveError: String? = null,
    lists: List<ShoppingList> = emptyList(),
) {
    val initialProduct = remember(product.id) { product }
    val initialState = remember(product.id) { ProductEditFormState.from(initialProduct) }
    var state by rememberSaveable(product.id, stateSaver = ProductEditFormSaver) {
        mutableStateOf(initialState)
    }
    var showDiscardConfirm by rememberSaveable(product.id) { mutableStateOf(false) }
    val hasChanges = state != initialState
    val guardedSheet = rememberGuardedFormSheetState(
        guardDismiss = { isSaving || hasChanges },
        onDismissBlocked = { if (!isSaving) showDiscardConfirm = true },
        onDismiss = onDismiss,
    )

    AppBottomSheet(
        onDismiss = onDismiss,
        sheetState = guardedSheet.sheetState,
        dragScale = FormSheetDragScale,
    ) {
        ProductEditForm(
            state = state,
            originalCategoryId = initialProduct.categoryId,
            festivals = festivals,
            lists = lists,
            allowCooling = !initialProduct.isTerminal(),
            onStateChange = { if (!isSaving) state = it },
            onSave = { if (state.canSave && !isSaving) onSave(state.applyTo(initialProduct)) },
            onClose = {
                if (hasChanges) showDiscardConfirm = true else guardedSheet.dismissBypassingGuard()
            },
            isSaving = isSaving,
            saveError = saveError,
            modifier = Modifier.formSheetContentChrome(),
        )
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            title = { Text("放弃编辑？") },
            text = { Text("当前内容尚未保存，确定要放弃吗？") },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardConfirm = false
                    guardedSheet.dismissBypassingGuard()
                }) { Text("放弃", color = AppAccentStrong) }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirm = false }) { Text("继续编辑") }
            },
        )
    }
}
