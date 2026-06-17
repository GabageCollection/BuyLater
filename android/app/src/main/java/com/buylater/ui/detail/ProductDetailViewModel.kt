package com.buylater.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buylater.data.repository.ProductRepository
import com.buylater.data.repository.toDomain
import com.buylater.data.repository.toEntity
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

data class ProductDetailUiState(
    val product: Product? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val editMode: Boolean = false,
    val showDeleteConfirm: Boolean = false,
    val showAbandonDialog: Boolean = false,
)

@HiltViewModel
class ProductDetailViewModel @Inject constructor(
    private val productRepository: ProductRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProductDetailUiState())
    val uiState: StateFlow<ProductDetailUiState> = _uiState.asStateFlow()

    fun loadProduct(productId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            productRepository.getProductById(productId).collect { entity ->
                if (entity != null) {
                    _uiState.update { it.copy(product = entity.toDomain(), isLoading = false) }
                } else {
                    _uiState.update { it.copy(isLoading = false, errorMessage = "找不到该商品") }
                }
            }
        }
    }

    fun toggleEditMode() {
        _uiState.update { it.copy(editMode = !it.editMode) }
    }

    fun toggleDeleteConfirm() {
        _uiState.update { it.copy(showDeleteConfirm = !it.showDeleteConfirm) }
    }

    fun toggleAbandonDialog() {
        _uiState.update { it.copy(showAbandonDialog = !it.showAbandonDialog) }
    }

    /** 重新想买：将已购买/已放弃的商品恢复为想买状态 */
    fun wantAgain() {
        val product = _uiState.value.product ?: return
        val updated = product.copy(
            status = ProductStatus.WANT,
            purchasedAt = null,
            purchasedPrice = null,
            abandonedReason = null,
            updatedAt = Instant.now(),
        )
        viewModelScope.launch {
            productRepository.updateProduct(updated.toEntity())
        }
    }

    fun updateProduct(product: Product) {
        viewModelScope.launch {
            productRepository.updateProduct(product.copy(updatedAt = Instant.now()).toEntity())
            _uiState.update { it.copy(editMode = false) }
        }
    }

    fun markPurchased(actualPrice: Double?) {
        val product = _uiState.value.product ?: return
        val updated = product.copy(
            status = ProductStatus.PURCHASED,
            purchasedPrice = actualPrice ?: product.currentPrice,
            purchasedAt = Instant.now(),
            updatedAt = Instant.now(),
        )
        viewModelScope.launch {
            productRepository.updateProduct(updated.toEntity())
        }
    }

    fun markAbandoned(reason: String? = null) {
        val product = _uiState.value.product ?: return
        val updated = product.copy(
            status = ProductStatus.ABANDONED,
            abandonedReason = reason,
            updatedAt = Instant.now(),
        )
        viewModelScope.launch {
            productRepository.updateProduct(updated.toEntity())
        }
    }

    fun reCool(days: Int = 7) {
        val product = _uiState.value.product ?: return
        val now = Instant.now()
        val updated = product.copy(
            status = ProductStatus.COOLING,
            coolingStartAt = now,
            coolingEndAt = now.plusSeconds(days * 24L * 60L * 60L),
            updatedAt = now,
        )
        viewModelScope.launch {
            productRepository.updateProduct(updated.toEntity())
        }
    }

    fun continueWaiting() {
        val product = _uiState.value.product ?: return
        val updated = product.copy(
            status = ProductStatus.WANT,
            coolingStartAt = null,
            coolingEndAt = null,
            updatedAt = Instant.now(),
        )
        viewModelScope.launch {
            productRepository.updateProduct(updated.toEntity())
        }
    }

    fun setTargetFestival(festivalId: String) {
        val product = _uiState.value.product ?: return
        val updated = product.copy(
            festivalId = festivalId,
            purchaseStrategy = product.purchaseStrategy + com.buylater.domain.model.PurchaseStrategy.WAIT_FESTIVAL,
            updatedAt = Instant.now(),
        )
        viewModelScope.launch {
            productRepository.updateProduct(updated.toEntity())
        }
    }

    fun deleteProduct() {
        val product = _uiState.value.product ?: return
        viewModelScope.launch {
            productRepository.deleteProduct(product.toEntity())
            _uiState.update { it.copy(showDeleteConfirm = false) }
        }
    }
}
