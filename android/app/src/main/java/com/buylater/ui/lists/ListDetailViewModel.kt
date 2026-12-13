package com.buylater.ui.lists

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buylater.core.notification.ExactReminderPlanner
import com.buylater.core.util.AppClock
import com.buylater.domain.model.ListSortRule
import com.buylater.domain.model.Priority
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductAction
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.PurchaseIntent
import com.buylater.domain.model.ShoppingFestival
import com.buylater.domain.model.ShoppingList
import com.buylater.domain.model.isActive
import com.buylater.domain.model.partitionDecisionDueWith
import com.buylater.domain.model.summarizeBudget
import com.buylater.domain.model.withEffectiveStatus
import com.buylater.domain.repository.FestivalRepository
import com.buylater.domain.repository.ProductRepository
import com.buylater.domain.repository.ShoppingListRepository
import com.buylater.domain.usecase.ExecuteProductActionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

data class ListDetailUiState(
    val list: ShoppingList? = null,
    val products: List<Product> = emptyList(),
    /** 该清单下商品实际出现过的类型（id 与显示名），供筛选面板平铺：枚举按定义顺序，自定义类型排在后面 */
    val categories: List<Pair<String, String>> = emptyList(),
    /** 优先级筛选（null = 全部） */
    val activePriorityFilter: Priority? = null,
    /** 商品类型筛选，存 categoryId（null = 全部） */
    val activeCategoryFilter: String? = null,
    /** 按清单默认排序规则排序、并应用筛选后的商品（在 ViewModel 算一次，避免重组期重复计算） */
    val sortedProducts: List<Product> = emptyList(),
    val decisionProducts: List<Product> = emptyList(),
    val restProducts: List<Product> = emptyList(),
    /** 双轨分区（活跃模式下生效，遵循清单排序规则） */
    val needProducts: List<Product> = emptyList(),
    val wantDecisionProducts: List<Product> = emptyList(),
    val wantWaitingProducts: List<Product> = emptyList(),
    val productCount: Int = 0,
    val totalCurrentPrice: Double = 0.0,
    val festivals: List<ShoppingFestival> = emptyList(),
    val isLoading: Boolean = true,
    val showEditSheet: Boolean = false,
    val showFilterSheet: Boolean = false,
    val historyProducts: List<Product> = emptyList(),
    val showHistory: Boolean = false,
    val unknownPriceCount: Int = 0,
    val sortOverride: ListSortRule? = null,
    val deleted: Boolean = false,
    val busyProductIds: Set<String> = emptySet(),
    val actionError: String? = null,
) {
    val activeFilterCount: Int
        get() = (if (activePriorityFilter != null) 1 else 0) +
            (if (activeCategoryFilter != null) 1 else 0)

    val hasFilter: Boolean get() = activeFilterCount > 0

    val activeSortRule: ListSortRule
        get() = sortOverride ?: list?.sortRule ?: ListSortRule.CREATED_DESC
}

@HiltViewModel
class ListDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val shoppingListRepository: ShoppingListRepository,
    festivalRepository: FestivalRepository,
    private val productRepository: ProductRepository,
    private val executeProductActionUseCase: ExecuteProductActionUseCase,
    private val exactReminderPlanner: ExactReminderPlanner,
    private val clock: AppClock = AppClock(),
) : ViewModel() {

    private val listId: String = checkNotNull(savedStateHandle["listId"])

    private val _uiState = MutableStateFlow(ListDetailUiState())
    val uiState: StateFlow<ListDetailUiState> = _uiState.asStateFlow()

    // 编辑清单弹窗的保存状态：独立成流，避免被 combine 的 copy 覆盖
    private val _listSaveState = MutableStateFlow(ListSaveState())
    val listSaveState: StateFlow<ListSaveState> = _listSaveState.asStateFlow()

    private val _quickBoughtEvents = MutableSharedFlow<QuickBoughtEvent>(extraBufferCapacity = 1)
    val quickBoughtEvents: SharedFlow<QuickBoughtEvent> = _quickBoughtEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            combine(
                shoppingListRepository.getListById(listId),
                shoppingListRepository.getProductsByListId(listId),
                festivalRepository.loadPresetFestivalsFlow(),
                clock.now,
            ) { list, products, festivals, now ->
                // 只更新数据字段，保留 showEditSheet / 筛选条件等瞬态字段，
                // 否则编辑 sheet 打开期间任何 DB 更新都会把 sheet 悄悄关掉
                val state = _uiState.value
                // 清单只呈现活跃商品：已购买/已放弃的属于历史记录，
                // 继续计入件数会让头部数字与列表行数不符，还会让预算进度条被历史金额撑满。
                val activeProducts = products.filter { it.isActive() }
                // 用"当前有效状态"呈现，避免列表页与详情页口径不一致
                val effective = activeProducts.withEffectiveStatus(now, festivals)
                val history = products.filterNot { it.isActive() }
                val visible = if (state.showHistory) history else effective
                val sortRule = state.sortOverride ?: list?.sortRule ?: ListSortRule.CREATED_DESC
                val sorted = sortRule.sort(visible)
                val categories = visible.presentCategories()
                val categoryFilter = state.activeCategoryFilter?.takeIf { id -> categories.any { it.first == id } }
                val filtered = sorted.applyFilter(state.activePriorityFilter, categoryFilter)
                val partition = partitionDecisionDueWith(
                    products = filtered,
                    order = { sortRule.sort(it) },
                    now = now,
                    festivals = festivals,
                )
                val needList = if (state.showHistory) emptyList() else filtered.filter { it.intent == PurchaseIntent.NEED }
                val wantPartition = if (state.showHistory) {
                    com.buylater.domain.model.DecisionPartition(emptyList(), emptyList())
                } else {
                    partitionDecisionDueWith(
                        products = filtered.filter { it.intent == PurchaseIntent.WANT },
                        order = { sortRule.sort(it) },
                        now = now,
                        festivals = festivals,
                    )
                }
                state.copy(
                    list = list,
                    products = effective,
                    categories = categories,
                    activeCategoryFilter = categoryFilter,
                    historyProducts = history,
                    sortedProducts = filtered,
                    decisionProducts = partition.decision,
                    restProducts = partition.rest,
                    needProducts = needList,
                    wantDecisionProducts = wantPartition.decision,
                    wantWaitingProducts = wantPartition.rest,
                    productCount = effective.size,
                    totalCurrentPrice = summarizeBudget(effective, list?.budgetCap).planned,
                    unknownPriceCount = effective.count { it.plannedPrice == null },
                    festivals = festivals,
                    isLoading = false,
                )
            }.collect { _uiState.value = it }
        }
    }

    fun setSort(rule: ListSortRule) {
        _uiState.update { it.copy(sortOverride = rule).withFilter(it.activePriorityFilter, it.activeCategoryFilter) }
    }

    fun toggleHistory() {
        _uiState.update { it.copy(showHistory = !it.showHistory, activeCategoryFilter = null).withFilter(null, null) }
    }

    fun showEditSheet() {
        _listSaveState.value = ListSaveState()
        _uiState.update { it.copy(showEditSheet = true) }
    }

    fun dismissSheet() {
        _listSaveState.value = ListSaveState()
        _uiState.update { it.copy(showEditSheet = false) }
    }

    fun showFilterSheet() {
        _uiState.update { it.copy(showFilterSheet = true) }
    }

    fun dismissFilterSheet() {
        _uiState.update { it.copy(showFilterSheet = false) }
    }

    /** 以下筛选只重算展示列表，不重新订阅仓库 */
    fun onPriorityFilter(priority: Priority?) {
        _uiState.update { it.withFilter(priority = priority, categoryId = it.activeCategoryFilter) }
    }

    fun onCategoryFilter(categoryId: String?) {
        _uiState.update { it.withFilter(priority = it.activePriorityFilter, categoryId = categoryId) }
    }

    fun clearFilters() {
        _uiState.update { it.withFilter(priority = null, categoryId = null) }
    }

    /** 清单内「需要买」一键勾选买下，支持通过 Snackbar 撤销。 */
    fun quickMarkBought(product: Product) {
        if (product.id in _uiState.value.busyProductIds) return
        _uiState.update { it.copy(busyProductIds = it.busyProductIds + product.id, actionError = null) }
        viewModelScope.launch {
            try {
                val updated = executeProductActionUseCase(
                    product = product,
                    action = ProductAction.MarkAsBought,
                    actualPrice = product.plannedPrice,
                )
                productRepository.saveProductWithLists(updated)
                exactReminderPlanner.planFor(updated)
                _quickBoughtEvents.tryEmit(
                    QuickBoughtEvent(originalProduct = product, message = "已买下「${product.title}」")
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(actionError = "操作未完成，请重试") }
            } finally {
                _uiState.update { it.copy(busyProductIds = it.busyProductIds - product.id) }
            }
        }
    }

    /** 撤销清单内刚刚的一键买下。 */
    fun undoQuickBought(originalProduct: Product) {
        if (originalProduct.id in _uiState.value.busyProductIds) return
        _uiState.update { it.copy(busyProductIds = it.busyProductIds + originalProduct.id, actionError = null) }
        viewModelScope.launch {
            try {
                productRepository.saveProductWithLists(originalProduct.copy(updatedAt = Instant.now()))
                exactReminderPlanner.planFor(originalProduct)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(actionError = "撤销失败，可在记录页重新加入") }
            } finally {
                _uiState.update { it.copy(busyProductIds = it.busyProductIds - originalProduct.id) }
            }
        }
    }

    private fun ListDetailUiState.withFilter(priority: Priority?, categoryId: String?): ListDetailUiState {
        val visible = if (showHistory) historyProducts else products
        val sortRule = sortOverride ?: list?.sortRule ?: ListSortRule.CREATED_DESC
        val sorted = sortRule.sort(visible)
        val filtered = sorted.applyFilter(priority, categoryId)
        val partition = partitionDecisionDueWith(
            products = filtered,
            order = { sortRule.sort(it) },
            now = clock.now.value,
            festivals = festivals,
        )
        val needList = if (showHistory) emptyList() else filtered.filter { it.intent == PurchaseIntent.NEED }
        val wantPartition = if (showHistory) {
            com.buylater.domain.model.DecisionPartition(emptyList(), emptyList())
        } else {
            partitionDecisionDueWith(
                products = filtered.filter { it.intent == PurchaseIntent.WANT },
                order = { sortRule.sort(it) },
                now = clock.now.value,
                festivals = festivals,
            )
        }
        return copy(
            activePriorityFilter = priority,
            activeCategoryFilter = categoryId,
            categories = visible.presentCategories(),
            sortedProducts = filtered,
            decisionProducts = partition.decision,
            restProducts = partition.rest,
            needProducts = needList,
            wantDecisionProducts = wantPartition.decision,
            wantWaitingProducts = wantPartition.rest,
        )
    }

    /**
     * 保存清单修改。写入失败不抛出（否则协程异常会崩溃应用），
     * 而是把错误放进 [listSaveState] 由弹窗展示；成功后置 saved，由界面关闭弹窗。
     */
    fun updateList(list: ShoppingList) {
        if (_listSaveState.value.isSaving) return
        _listSaveState.value = ListSaveState(isSaving = true)
        viewModelScope.launch {
            _listSaveState.value = try {
                shoppingListRepository.updateList(list)
                ListSaveState(saved = true)
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                Log.e(TAG, "保存清单失败", e)
                ListSaveState(error = ListSaveState.SAVE_ERROR)
            }
        }
    }

    fun deleteList(list: ShoppingList) {
        if (_listSaveState.value.isSaving) return
        _listSaveState.value = ListSaveState(isSaving = true)
        viewModelScope.launch {
            try {
                shoppingListRepository.deleteList(list)
                _uiState.update { it.copy(deleted = true, showEditSheet = false) }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                _listSaveState.value = ListSaveState(error = "删除未完成，请重试")
            }
        }
    }

    private companion object {
        const val TAG = "ListDetailViewModel"
    }
}

/**
 * 收集清单内商品实际出现过的类型，转成 (id, 显示名)：
 * 枚举类型按 [ProductCategory] 的定义顺序，自定义类型（`custom_` 前缀）去前缀后按名称排在后面。
 */
private fun List<Product>.presentCategories(): List<Pair<String, String>> {
    val ids = map { it.categoryId }.distinct()
    val known = ProductCategory.entries.filter { it.id in ids }.map { it.id to it.displayName }
    val custom = ids.filter { it.startsWith(CUSTOM_CATEGORY_PREFIX) }
        .sorted()
        .map { it to it.removePrefix(CUSTOM_CATEGORY_PREFIX) }
    return known + custom
}

/** 按优先级 / 商品类型筛选：null 表示该项不筛 */
private fun List<Product>.applyFilter(priority: Priority?, categoryId: String?): List<Product> =
    filter { product ->
        (priority == null || product.priority == priority) &&
            (categoryId == null || product.categoryId == categoryId)
    }

private const val CUSTOM_CATEGORY_PREFIX = "custom_"
