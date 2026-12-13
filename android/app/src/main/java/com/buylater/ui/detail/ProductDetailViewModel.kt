package com.buylater.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buylater.core.notification.ExactReminderPlanner
import com.buylater.core.util.formatEventPrice
import com.buylater.domain.repository.FestivalRepository
import com.buylater.domain.repository.ProductRepository
import com.buylater.domain.repository.ShoppingListRepository
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductAction
import com.buylater.domain.model.ShoppingFestival
import com.buylater.domain.model.ShoppingList
import com.buylater.domain.model.computePersistentStatus
import com.buylater.domain.usecase.ExecuteProductActionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import java.time.Instant
import javax.inject.Inject
import com.buylater.core.util.AppClock
import com.buylater.domain.model.boundFestivalDate
import kotlinx.coroutines.Job

data class ProductDetailUiState(
    val product: Product? = null,
    val availableLists: List<ShoppingList> = emptyList(),
    val availableFestivals: List<ShoppingFestival> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val editMode: Boolean = false,
    val isSavingEdit: Boolean = false,
    val editSaveError: String? = null,
    val showDeleteConfirm: Boolean = false,
    val showAbandonDialog: Boolean = false,
    val showBuyDialog: Boolean = false,
    val showPriceUpdateDialog: Boolean = false,
    val showRecaptureConfirm: Boolean = false,
    val isActionRunning: Boolean = false,
    val actionError: String? = null,
    val deleted: Boolean = false,
    val now: Instant = Instant.now(),
)

@HiltViewModel
class ProductDetailViewModel @Inject constructor(
    private val productRepository: ProductRepository,
    private val shoppingListRepository: ShoppingListRepository,
    private val festivalRepository: FestivalRepository,
    private val executeProductActionUseCase: ExecuteProductActionUseCase,
    private val exactReminderPlanner: ExactReminderPlanner,
    clock: AppClock = AppClock(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProductDetailUiState())
    val uiState: StateFlow<ProductDetailUiState> = _uiState.asStateFlow()

    /** 决策动作的即时反馈事件（详情页用 Snackbar 展示） */
    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private var productJob: Job? = null

    init {
        viewModelScope.launch { clock.now.collect { now -> _uiState.update { it.copy(now = now) } } }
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
        productJob?.cancel()
        productJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            productRepository.getProductById(productId).collect { product ->
                if (product != null) {
                    _uiState.update { it.copy(product = product, isLoading = false, errorMessage = null) }
                } else {
                    _uiState.update { it.copy(isLoading = false, errorMessage = "找不到该商品") }
                }
            }
        }
    }

    /** 切换编辑模式（打开/关闭编辑条件表单）。 */
    fun toggleEditMode() {
        if (_uiState.value.isSavingEdit || _uiState.value.isActionRunning) return
        _uiState.update { it.copy(editMode = !it.editMode, editSaveError = null) }
    }

    fun enterEditMode() {
        _uiState.update { it.copy(editMode = true, editSaveError = null) }
    }

    fun toggleDeleteConfirm() {
        if (_uiState.value.isActionRunning) return
        _uiState.update { it.copy(showDeleteConfirm = !it.showDeleteConfirm) }
    }

    fun toggleAbandonDialog() {
        if (_uiState.value.isActionRunning) return
        _uiState.update { it.copy(showAbandonDialog = !it.showAbandonDialog) }
    }

    fun toggleBuyDialog() {
        if (_uiState.value.isActionRunning) return
        _uiState.update { it.copy(showBuyDialog = !it.showBuyDialog) }
    }

    fun togglePriceUpdateDialog() {
        if (_uiState.value.isActionRunning || _uiState.value.isSavingEdit) return
        _uiState.update { it.copy(showPriceUpdateDialog = !it.showPriceUpdateDialog, actionError = null) }
    }

    /** 快捷更新当前价格并按合并购物节重算持久化状态。 */
    fun updateCurrentPrice(price: Double?) {
        val product = _uiState.value.product ?: return
        runAction {
            val now = Instant.now()
            val festivals = _uiState.value.availableFestivals
            val draft = product.copy(currentPrice = price)
            val finalStatus = computePersistentStatus(draft, now, festivals)
            val updated = draft.copy(status = finalStatus, updatedAt = now)
            saveAndPlanReminder(updated)
            _uiState.update { it.copy(showPriceUpdateDialog = false) }
            val message = when {
                price == null -> "已清除当前价格"
                updated.isPriceReached -> "当前价 ¥${formatEventPrice(price)}，已达到目标价"
                else -> "已更新当前价 ¥${formatEventPrice(price)}"
            }
            _events.tryEmit(message)
        }
    }

    /** 执行指定操作。 */
    fun executeAction(action: ProductAction) {
        if (_uiState.value.isActionRunning || _uiState.value.isSavingEdit) return
        when (action) {
            ProductAction.MarkAsBought -> toggleBuyDialog()
            ProductAction.Abandon -> toggleAbandonDialog()
            ProductAction.DeleteProduct -> toggleDeleteConfirm()
            ProductAction.EditConditions -> enterEditMode()
            ProductAction.ReCapture -> _uiState.update { it.copy(showRecaptureConfirm = true) }
            else -> applyAction(action)
        }
    }

    /** 执行操作并持久化（用于不需要额外输入的操作）。 */
    private fun applyAction(action: ProductAction) {
        val product = _uiState.value.product ?: return
        val updated = executeProductActionUseCase(product, action)
        if (updated == product) return
        runAction {
            saveAndPlanReminder(updated)
            val feedback = when (action) {
                ProductAction.SwitchToNeed -> "已转入「需要买」"
                ProductAction.SwitchToWant -> "已转入「再想想」，开始冷静 7 天"
                ProductAction.CoolAgain -> "已开启 7 天冷静期"
                ProductAction.SkipCooling -> "已结束冷静，可做决定了"
                else -> null
            }
            feedback?.let { _events.tryEmit(it) }
        }
    }

    fun dismissRecapture() {
        if (_uiState.value.isActionRunning) return
        _uiState.update { it.copy(showRecaptureConfirm = false) }
    }

    fun confirmRecapture() {
        val product = _uiState.value.product ?: return
        val updated = executeProductActionUseCase(product, ProductAction.ReCapture)
        if (updated == product) {
            dismissRecapture()
            return
        }
        runAction {
            saveAndPlanReminder(updated)
            _uiState.update { it.copy(showRecaptureConfirm = false) }
        }
    }

    private fun runAction(block: suspend () -> Unit) {
        if (_uiState.value.isActionRunning || _uiState.value.isSavingEdit) return
        _uiState.update { it.copy(isActionRunning = true, actionError = null) }
        viewModelScope.launch {
            try { block() }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { _uiState.update { it.copy(actionError = "操作未完成，请重试") } }
            finally { _uiState.update { it.copy(isActionRunning = false) } }
        }
    }

    private suspend fun saveAndPlanReminder(product: Product) {
        productRepository.saveProductWithLists(product)
        exactReminderPlanner.planFor(product)
    }

    /** 标记已购买，可输入实际成交价。 */
    fun markAsBought(actualPrice: Double?) {
        val product = _uiState.value.product ?: return
        val updated = executeProductActionUseCase(
            product = product,
            action = ProductAction.MarkAsBought,
            actualPrice = actualPrice,
        )
        runAction {
            saveAndPlanReminder(updated)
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
        runAction {
            saveAndPlanReminder(updated)
            _uiState.update { it.copy(showAbandonDialog = false) }
            // 正反馈：放弃一件商品 = 省下了它的价格
            val savedPrice = product.currentPrice ?: product.targetPrice
            _events.tryEmit(
                savedPrice?.let { "已放弃，省下了 ¥${formatEventPrice(it)}" } ?: "已放弃，少了一件不必要的东西"
            )
        }
    }

    /**
     * 保存编辑后的商品：按 AddProductViewModel 的既有模式，
     * 用内置 + 自定义合并购物节列表重算状态后持久化。
     */
    fun updateProduct(product: Product) {
        if (_uiState.value.isSavingEdit || _uiState.value.isActionRunning) return
        _uiState.update { it.copy(isSavingEdit = true, editSaveError = null) }
        viewModelScope.launch {
            try {
                val now = Instant.now()
                val original = _uiState.value.product
                val festivals = _uiState.value.availableFestivals
                val bound = if (product.festivalId == null) null else product.festivalDate
                    ?: if (product.festivalId == original?.festivalId) original.boundFestivalDate(festivals, now)?.toString()
                    else festivals.find { it.id == product.festivalId }?.date
                val draft = product.copy(festivalDate = bound)
                val finalStatus = computePersistentStatus(draft, now, festivals)
                val finalProduct = draft.copy(status = finalStatus, updatedAt = now)
                saveAndPlanReminder(finalProduct)
                _uiState.update { it.copy(editMode = false) }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _uiState.update { it.copy(editSaveError = "保存未完成，请重试。") }
            } finally {
                _uiState.update { it.copy(isSavingEdit = false) }
            }
        }
    }

    fun deleteProduct() {
        val product = _uiState.value.product ?: return
        runAction {
            productRepository.deleteProduct(product)
            exactReminderPlanner.cancelFor(product.id)
            _uiState.update { it.copy(showDeleteConfirm = false, deleted = true) }
        }
    }
}
