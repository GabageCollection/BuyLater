package com.buylater.ui.add

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buylater.data.repository.ProductRepository
import com.buylater.data.repository.toEntity
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.ProductStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.UUID
import javax.inject.Inject

data class AddProductUiState(
    val name: String = "",
    val category: ProductCategory = ProductCategory.OTHER,
    val status: ProductStatus = ProductStatus.WANT_TO_BUY,
    val customCategory: String = "",
    val customStatus: String = "",
    val currentPrice: String = "",
    val targetPrice: String = "",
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

    fun save() {
        val state = _uiState.value
        if (state.name.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val now = Instant.now()
            val note = buildString {
                if (state.customCategory.isNotBlank()) append("类型:${state.customCategory}")
                if (state.customStatus.isNotBlank()) {
                    if (isNotEmpty()) append(" | ")
                    append("状态:${state.customStatus}")
                }
            }.trim().takeIf { it.isNotEmpty() }
            val tags = buildList {
                if (state.customCategory.isNotBlank()) add(state.customCategory)
            }
            val product = Product(
                id = UUID.randomUUID().toString(),
                name = state.name.trim(),
                category = state.category,
                status = state.status,
                currentPrice = state.currentPrice.toDoubleOrNull(),
                targetPrice = state.targetPrice.toDoubleOrNull(),
                tags = tags,
                festivalTags = emptyList(),
                targetDate = null,
                releaseDate = null,
                coolingDays = null,
                coolingStart = null,
                series = null,
                note = note,
                imagePath = null,
                link = null,
                priority = 3,
                actualPrice = null,
                purchasedAt = null,
                createdAt = now,
                updatedAt = now,
            )
            productRepository.insertProduct(product.toEntity())
            _uiState.update { it.copy(isSaving = false, saved = true) }
        }
    }

    fun reset() { _uiState.value = AddProductUiState() }
}
