package com.buylater.ui.add

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buylater.data.repository.ProductRepository
import com.buylater.domain.model.Priority
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.PurchaseStrategy
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.format.DateTimeParseException
import java.util.UUID
import javax.inject.Inject

data class AddProductUiState(
    val name: String = "",
    val category: ProductCategory = ProductCategory.OTHER,
    val status: ProductStatus = ProductStatus.WANT,
    val customCategory: String = "",
    val customStatus: String = "",
    val currentPrice: String = "",
    val targetPrice: String = "",
    val coolingDays: Int? = null,
    val targetFestivalId: String? = null,
    val priority: Priority = Priority.OPTIONAL,
    val tags: String = "",
    val seriesName: String = "",
    val reminderDate: String = "",
    val isSaving: Boolean = false,
    val saved: Boolean = false,
)

@HiltViewModel
class AddProductViewModel @Inject constructor(
    private val productRepository: ProductRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddProductUiState())
    val uiState: StateFlow<AddProductUiState> = _uiState.asStateFlow()

    fun onNameChange(name: String) { _uiState.update { it.copy(name = name) } }
    fun onCategoryChange(category: ProductCategory) { _uiState.update { it.copy(category = category, customCategory = "") } }
    fun onStatusChange(status: ProductStatus) { _uiState.update { it.copy(status = status, customStatus = "") } }
    fun onCustomCategory(name: String) { _uiState.update { it.copy(customCategory = name) } }
    fun onCustomStatus(name: String) { _uiState.update { it.copy(customStatus = name) } }
    fun onCurrentPriceChange(price: String) { _uiState.update { it.copy(currentPrice = price) } }
    fun onTargetPriceChange(price: String) { _uiState.update { it.copy(targetPrice = price) } }
    fun onCoolingDaysChange(days: Int?) { _uiState.update { it.copy(coolingDays = days) } }
    fun onTargetFestivalChange(festivalId: String?) { _uiState.update { it.copy(targetFestivalId = festivalId) } }
    fun onPriorityChange(priority: Priority) { _uiState.update { it.copy(priority = priority) } }
    fun onTagsChange(tags: String) { _uiState.update { it.copy(tags = tags) } }
    fun onSeriesNameChange(seriesName: String) { _uiState.update { it.copy(seriesName = seriesName) } }
    fun onReminderDateChange(reminderDate: String) { _uiState.update { it.copy(reminderDate = reminderDate) } }

    fun save() {
        val state = _uiState.value
        if (state.name.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val now = Instant.now()

            // 解析标签（逗号分隔）
            val tagsList = state.tags.split(",").map { it.trim() }.filter { it.isNotBlank() }

            // 解析提醒日期
            val reminderDateInstant = state.reminderDate.takeIf { it.isNotBlank() }?.let {
                try {
                    java.time.LocalDate.parse(it).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant()
                } catch (e: DateTimeParseException) {
                    Log.w("AddProductViewModel", "提醒日期解析失败: $it", e)
                    null
                }
            }

            val note = buildString {
                if (state.customCategory.isNotBlank()) append("类型:${state.customCategory}")
                if (state.customStatus.isNotBlank()) {
                    if (isNotEmpty()) append(" | ")
                    append("状态:${state.customStatus}")
                }
            }.trim().takeIf { it.isNotEmpty() }

            val purchaseStrategy = buildList {
                if (state.targetFestivalId != null) add(PurchaseStrategy.WAIT_FESTIVAL)
                if (state.targetPrice.toDoubleOrNull() != null) add(PurchaseStrategy.WAIT_PRICE_DROP)
                if (reminderDateInstant != null) add(PurchaseStrategy.REMINDER_DATE)
                if (state.seriesName.isNotBlank()) add(PurchaseStrategy.SERIES_COMPLETE)
            }

            val coolingStartAt = if (state.coolingDays != null && state.coolingDays > 0) now else null
            val coolingEndAt = if (state.coolingDays != null && state.coolingDays > 0) {
                now.plusSeconds(state.coolingDays * 24L * 60L * 60L)
            } else null

            val actualStatus = if (state.coolingDays != null && state.coolingDays > 0) {
                ProductStatus.COOLING
            } else {
                state.status
            }

            val product = Product(
                id = UUID.randomUUID().toString(),
                title = state.name.trim(),
                categoryId = state.category.id,
                status = actualStatus,
                priority = state.priority,
                purchaseStrategy = purchaseStrategy,
                tags = tagsList,
                currentPrice = state.currentPrice.toDoubleOrNull(),
                targetPrice = state.targetPrice.toDoubleOrNull(),
                platform = null,
                url = null,
                festivalId = state.targetFestivalId,
                reminderDate = reminderDateInstant,
                coolingStartAt = coolingStartAt,
                coolingEndAt = coolingEndAt,
                seriesName = state.seriesName.takeIf { it.isNotBlank() },
                budgetGroupId = null,
                note = note,
                createdAt = now,
                updatedAt = now,
                purchasedAt = null,
                purchasedPrice = null,
                abandonedReason = null,
            )
            productRepository.insertProduct(product)
            _uiState.update { it.copy(isSaving = false, saved = true) }
        }
    }

    fun reset() { _uiState.value = AddProductUiState() }
}
