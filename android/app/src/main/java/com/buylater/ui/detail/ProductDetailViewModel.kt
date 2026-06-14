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
            actualPrice = actualPrice ?: product.currentPrice,
            purchasedAt = Instant.now(),
            updatedAt = Instant.now(),
        )
        viewModelScope.launch {
            productRepository.updateProduct(updated.toEntity())
        }
    }

    fun markAbandoned() {
        val product = _uiState.value.product ?: return
        val updated = product.copy(
            status = ProductStatus.ABANDONED,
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
