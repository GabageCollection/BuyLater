package com.buylater.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buylater.data.repository.ProductRepository
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductAction
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.PurchaseStrategy
import com.buylater.domain.model.ShoppingList
import com.buylater.domain.model.getAvailableActions
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

data class ProductDetailUiState(
    val product: Product? = null,
    val availableLists: List<ShoppingList> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val editMode: Boolean = false,
    val showDeleteConfirm: Boolean = false,
    val showAbandonDialog: Boolean = false,
    val selectedAction: ProductAction? = null,
)


@HiltViewModel
class ProductDetailViewModel @Inject constructor(
    private val productRepository: ProductRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProductDetailUiState())
    val uiState: StateFlow<ProductDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            productRepository.getAllLists()
                .collect { lists -> _uiState.update { it.copy(availableLists = lists) } }
        }
    }

    fun loadProduct(productId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            productRepository.getProductById(productId).collect { product ->
                if (product != null) {
                    _uiState.update { it.copy(product = product, isLoading = false) }
                } else {
                    _uiState.update { it.copy(isLoading = false, errorMessage = "找不到该商品") }
                }
            }
        }
    }

    /** 获取当前商品可用的操作列表。 */
    val availableActions: List<com.buylater.domain.model.ProductActionItem>
        get() = _uiState.value.product?.let { getAvailableActions(it) } ?: emptyList()

    fun toggleEditMode() {
        _uiState.update { it.copy(editMode = !it.editMode) }
    }

    fun enterEditMode() {
        _uiState.update { it.copy(editMode = true) }
    }

    fun toggleDeleteConfirm() {
        _uiState.update { it.copy(showDeleteConfirm = !it.showDeleteConfirm) }
    }

    fun toggleAbandonDialog() {
        _uiState.update { it.copy(showAbandonDialog = !it.showAbandonDialog) }
    }

    /** 执行指定操作。 */
    fun executeAction(action: ProductAction) {
        when (action) {
            ProductAction.MarkAsBought -> markAsBought(null)
            ProductAction.Abandon -> toggleAbandonDialog()
            ProductAction.CoolAgain -> coolAgain(7)
            ProductAction.WaitForPrice -> waitForPrice()
            ProductAction.WaitForFestival -> waitForFestival()
            ProductAction.ContinueWaiting -> continueWaiting()
            ProductAction.SkipCooling -> skipCooling()
            ProductAction.EditConditions -> enterEditMode()
            ProductAction.BuyEarly -> markAsBought(null)
            ProductAction.ReCapture -> reCapture()
            ProductAction.DeleteProduct -> toggleDeleteConfirm()
        }
    }

    /** 重新想买：将已购/已放弃的商品恢复为已记录状态。 */
    fun reCapture() {
        val product = _uiState.value.product ?: return
        val updated = product.copy(
            status = ProductStatus.CAPTURED,
            purchasedAt = null,
            purchasedPrice = null,
            abandonedReason = null,
            festivalId = null,
            targetPrice = null,
            reminderDate = null,
            coolingStartAt = null,
            coolingEndAt = null,
            updatedAt = Instant.now(),
        )
        viewModelScope.launch { productRepository.updateProduct(updated) }
    }

    fun updateProduct(product: Product) {
        viewModelScope.launch {
            productRepository.updateProduct(product.copy(updatedAt = Instant.now()))
            _uiState.update { it.copy(editMode = false) }
        }
    }

    fun markAsBought(actualPrice: Double?) {
        val product = _uiState.value.product ?: return
        val updated = product.copy(
            status = ProductStatus.BOUGHT,
            purchasedPrice = actualPrice ?: product.currentPrice,
            purchasedAt = Instant.now(),
            updatedAt = Instant.now(),
        )
        viewModelScope.launch { productRepository.updateProduct(updated) }
    }

    fun markAbandoned(reason: String? = null) {
        val product = _uiState.value.product ?: return
        val updated = product.copy(
            status = ProductStatus.ABANDONED,
            abandonedReason = reason,
            updatedAt = Instant.now(),
        )
        viewModelScope.launch { productRepository.updateProduct(updated) }
    }

    /** 再冷静：重置冷静期。 */
    fun coolAgain(days: Int = 7) {
        val product = _uiState.value.product ?: return
        val now = Instant.now()
        val updated = product.copy(
            status = ProductStatus.COOLING,
            coolingStartAt = now,
            coolingEndAt = now.plusSeconds(days * 24L * 60L * 60L),
            updatedAt = now,
        )
        viewModelScope.launch { productRepository.updateProduct(updated) }
    }

    /** 继续等待：回到已记录状态，清空所有临时条件。 */
    fun continueWaiting() {
        val product = _uiState.value.product ?: return
        val updated = product.copy(
            status = ProductStatus.CAPTURED,
            coolingStartAt = null,
            coolingEndAt = null,
            festivalId = null,
            targetPrice = null,
            reminderDate = null,
            updatedAt = Instant.now(),
        )
        viewModelScope.launch { productRepository.updateProduct(updated) }
    }

    /** 跳过冷静期：直接进入待复盘。 */
    fun skipCooling() {
        val product = _uiState.value.product ?: return
        val updated = product.copy(
            status = ProductStatus.REVIEW_DUE,
            coolingStartAt = null,
            coolingEndAt = null,
            updatedAt = Instant.now(),
        )
        viewModelScope.launch { productRepository.updateProduct(updated) }
    }

    /** 设置为等降价状态。 */
    fun waitForPrice() {
        val product = _uiState.value.product ?: return
        val updated = product.copy(
            status = ProductStatus.WAITING_PRICE,
            updatedAt = Instant.now(),
        )
        viewModelScope.launch { productRepository.updateProduct(updated) }
    }

    /** 设置为等购物节状态。 */
    fun waitForFestival() {
        val product = _uiState.value.product ?: return
        val updated = product.copy(
            status = ProductStatus.WAITING_FESTIVAL,
            updatedAt = Instant.now(),
        )
        viewModelScope.launch { productRepository.updateProduct(updated) }
    }

    /** 设置目标购物节。 */
    fun setTargetFestival(festivalId: String) {
        val product = _uiState.value.product ?: return
        val updated = product.copy(
            festivalId = festivalId,
            status = ProductStatus.WAITING_FESTIVAL,
            purchaseStrategy = product.purchaseStrategy + PurchaseStrategy.WAIT_FESTIVAL,
            updatedAt = Instant.now(),
        )
        viewModelScope.launch { productRepository.updateProduct(updated) }
    }

    fun deleteProduct() {
        val product = _uiState.value.product ?: return
        viewModelScope.launch {
            productRepository.deleteProduct(product)
            _uiState.update { it.copy(showDeleteConfirm = false) }
        }
    }
}

