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
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.PurchaseIntent
import com.buylater.domain.model.ShoppingFestival
import com.buylater.ui.shared.form.formSheetContentChrome
import java.time.Instant

private val ProductBaselineSaver = listSaver<Product, String>(
    save = {
        listOf(
            it.id,
            it.title,
            it.reason.orEmpty(),
            it.categoryId,
            it.status.id,
            it.priority.id,
            Json.encodeToString(it.tags),
            it.currentPrice?.toString().orEmpty(),
            it.targetPrice?.toString().orEmpty(),
            it.platform.orEmpty(),
            it.url.orEmpty(),
            it.festivalId.orEmpty(),
            it.reminderDate?.toEpochMilli()?.toString().orEmpty(),
            it.coolingStartAt?.toEpochMilli()?.toString().orEmpty(),
            it.coolingEndAt?.toEpochMilli()?.toString().orEmpty(),
            it.seriesName.orEmpty(),
            Json.encodeToString(it.listIds),
            it.note.orEmpty(),
            it.createdAt.toEpochMilli().toString(),
            it.updatedAt.toEpochMilli().toString(),
            it.purchasedAt?.toEpochMilli()?.toString().orEmpty(),
            it.purchasedPrice?.toString().orEmpty(),
            it.abandonedReason.orEmpty(),
            it.festivalDate.orEmpty(),
            it.intent.id,
        )
    },
    restore = {
        Product(
            id = it[0],
            title = it[1],
            reason = it[2].ifEmpty { null },
            categoryId = it[3],
            status = ProductStatus.fromId(it[4]),
            priority = Priority.fromId(it[5]),
            tags = Json.decodeFromString<List<String>>(it[6]),
            currentPrice = it[7].toDoubleOrNull(),
            targetPrice = it[8].toDoubleOrNull(),
            platform = it[9].ifEmpty { null },
            url = it[10].ifEmpty { null },
            festivalId = it[11].ifEmpty { null },
            reminderDate = it[12].toLongOrNull()?.let(Instant::ofEpochMilli),
            coolingStartAt = it[13].toLongOrNull()?.let(Instant::ofEpochMilli),
            coolingEndAt = it[14].toLongOrNull()?.let(Instant::ofEpochMilli),
            seriesName = it[15].ifEmpty { null },
            listIds = Json.decodeFromString<List<String>>(it[16]),
            note = it[17].ifEmpty { null },
            createdAt = Instant.ofEpochMilli(it[18].toLong()),
            updatedAt = Instant.ofEpochMilli(it[19].toLong()),
            purchasedAt = it[20].toLongOrNull()?.let(Instant::ofEpochMilli),
            purchasedPrice = it[21].toDoubleOrNull(),
            abandonedReason = it[22].ifEmpty { null },
            festivalDate = it[23].ifEmpty { null },
            intent = PurchaseIntent.fromId(it.getOrNull(24)),
        )
    },
)

private val ProductEditFormSaver = listSaver<ProductEditFormState, String>(
    save = {
        listOf(
            it.title, it.reason, it.categoryId, it.priority.id, it.currentPrice,
            it.targetPrice, it.festivalId.orEmpty(), it.reminderDate, it.platform, it.url, it.note,
            Json.encodeToString(it.listIds), it.tags, it.seriesName, it.coolingDays?.toString().orEmpty(),
            it.coolingChanged.toString(), it.festivalDate.orEmpty(), it.intent.id,
        )
    },
    restore = {
        ProductEditFormState(
            it[0], it[1], it[2], Priority.fromId(it[3]), it[4], it[5],
            it[6].ifEmpty { null }, it[7], it[8], it[9], it[10],
            Json.decodeFromString<List<String>>(it[11]), it[12], it[13], it[14].toIntOrNull(),
            it[15].toBoolean(), it[16].ifEmpty { null }, PurchaseIntent.fromId(it.getOrNull(17)),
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
    val initialProduct by rememberSaveable(product.id, stateSaver = ProductBaselineSaver) {
        mutableStateOf(product)
    }
    val initialState = remember(initialProduct) { ProductEditFormState.from(initialProduct) }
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
