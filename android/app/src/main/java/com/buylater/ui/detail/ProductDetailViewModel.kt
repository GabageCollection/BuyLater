package com.buylater.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buylater.core.notification.ExactReminderPlanner
import com.buylater.domain.repository.FestivalRepository
import com.buylater.domain.repository.ProductRepository
import com.buylater.domain.repository.ShoppingListRepository
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductAction
import com.buylater.domain.model.ShoppingFestival
import com.buylater.domain.model.ShoppingList
import com.buylater.domain.usecase.DetermineProductStatusUseCase
import com.buylater.domain.usecase.ExecuteProductActionUseCase
import com.buylater.domain.usecase.SaveProductUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

data class ProductDetailUiState(
    val product: Product? = null,
    val availableLists: List<ShoppingList> = emptyList(),
    val availableFestivals: List<ShoppingFestival> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val editMode: Boolean = false,
    val showDeleteConfirm: Boolean = false,
    val showAbandonDialog: Boolean = false,
    val showBuyDialog: Boolean = false,
)

@HiltViewModel
class ProductDetailViewModel @Inject constructor(
    private val productRepository: ProductRepository,
    private val shoppingListRepository: ShoppingListRepository,
    private val festivalRepository: FestivalRepository,
    private val executeProductActionUseCase: ExecuteProductActionUseCase,
    private val determineProductStatusUseCase: DetermineProductStatusUseCase,
    private val saveProductUseCase: SaveProductUseCase,
    private val exactReminderPlanner: ExactReminderPlanner,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProductDetailUiState())
    val uiState: StateFlow<ProductDetailUiState> = _uiState.asStateFlow()

    /** 决策动作的即时反馈事件（详情页用 Snackbar 展示） */
    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val events: SharedFlow<String> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            shoppingListRepository.getAllLists()
                .collect { lists -> _uiState.update { it.copy(availableLists = lists) } }
        }
        viewModelScope.launch {
            festivalRepository.loadPresetFestivalsFlow()
                .collect { festivals -> _uiState.update { it.copy(availableFestivals = festivals) } }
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

    /** 切换编辑模式（打开/关闭编辑条件表单）。 */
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

    fun toggleBuyDialog() {
        _uiState.update { it.copy(showBuyDialog = !it.showBuyDialog) }
    }

    /** 执行指定操作。 */
    fun executeAction(action: ProductAction) {
        when (action) {
            ProductAction.MarkAsBought, ProductAction.BuyEarly -> toggleBuyDialog()
            ProductAction.Abandon -> toggleAbandonDialog()
            ProductAction.DeleteProduct -> toggleDeleteConfirm()
            ProductAction.EditConditions -> enterEditMode()
            else -> applyAction(action)
        }
    }

    /** 执行操作并持久化（用于不需要额外输入的操作）。 */
    private fun applyAction(action: ProductAction) {
        val product = _uiState.value.product ?: return
        val updated = executeProductActionUseCase(product, action)
        if (updated != product) {
            viewModelScope.launch {
                saveProductUseCase.update(updated)
                exactReminderPlanner.planFor(updated)
            }
        }
    }

    /** 标记已购买，可输入实际成交价。 */
    fun markAsBought(actualPrice: Double?) {
        val product = _uiState.value.product ?: return
        val updated = executeProductActionUseCase(
            product = product,
            action = ProductAction.MarkAsBought,
            actualPrice = actualPrice,
        )
        viewModelScope.launch {
            saveProductUseCase.update(updated)
            exactReminderPlanner.planFor(updated)
            _events.tryEmit(
                actualPrice?.let { "已标记购买，实付 ¥${formatEventPrice(it)}" } ?: "已标记购买"
            )
            _uiState.update { it.copy(showBuyDialog = false) }
        }
    }

    /** 标记已放弃。 */
    fun markAbandoned(reason: String? = null) {
        val product = _uiState.value.product ?: return
        val updated = executeProductActionUseCase(
            product = product,
            action = ProductAction.Abandon,
            abandonReason = reason,
        )
        viewModelScope.launch {
            saveProductUseCase.update(updated)
            exactReminderPlanner.planFor(updated)
            // 正反馈：放弃一件商品 = 省下了它的价格
            val savedPrice = product.currentPrice ?: product.targetPrice
            _events.tryEmit(
                savedPrice?.let { "已放弃，省下了 ¥${formatEventPrice(it)}" } ?: "已放弃，少了一件不必要的东西"
            )
        }
    }

    /** 事件文案用的紧凑价格格式：去掉整数末尾的 .0 */
    private fun formatEventPrice(price: Double): String =
        if (price % 1.0 == 0.0) price.toLong().toString() else price.toString()

    /**
     * 保存编辑后的商品：按 AddProductViewModel 的既有模式，
     * 用内置 + 自定义合并购物节列表重算状态后持久化。
     */
    fun updateProduct(product: Product) {
        viewModelScope.launch {
            val now = Instant.now()
            val finalStatus = determineProductStatusUseCase(product, now, festivalRepository.loadPresetFestivals())
            val finalProduct = product.copy(status = finalStatus, updatedAt = now)
            saveProductUseCase.update(finalProduct)
            exactReminderPlanner.planFor(finalProduct)
            _uiState.update { it.copy(editMode = false) }
        }
    }

    fun deleteProduct() {
        val product = _uiState.value.product ?: return
        viewModelScope.launch {
            productRepository.deleteProduct(product)
            exactReminderPlanner.cancelFor(product.id)
            _uiState.update { it.copy(showDeleteConfirm = false) }
        }
    }
}
