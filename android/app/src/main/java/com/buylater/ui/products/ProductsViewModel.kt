package com.buylater.ui.products

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buylater.data.local.FilterPreferences
import com.buylater.data.local.FilterSnapshot
import com.buylater.domain.repository.FestivalRepository
import com.buylater.domain.repository.ProductRepository
import com.buylater.domain.model.Priority
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.ShoppingFestival
import com.buylater.domain.model.ShoppingList
import com.buylater.domain.model.partitionDecisionDue
import com.buylater.domain.repository.ShoppingListRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

enum class PriceRangeFilter(val label: String, val min: Double?, val max: Double?) {
    ALL("全部", null, null),
    UNDER_100("100元以下", null, 100.0),
    BETWEEN_100_500("100-500元", 100.0, 500.0),
    BETWEEN_500_1000("500-1000元", 500.0, 1000.0),
    OVER_1000("1000元以上", 1000.0, null),
}

/** 状态筛选的三组划分：把 8 个商品状态归并为用户可理解的三组。 */
enum class StatusGroupFilter(val label: String, val statuses: Set<ProductStatus>) {
    RECORDED("记录中", setOf(ProductStatus.CAPTURED)),
    WAITING("等待中", setOf(ProductStatus.COOLING, ProductStatus.WAITING_PRICE, ProductStatus.WAITING_FESTIVAL)),
    DECIDABLE("该做决定了", setOf(ProductStatus.REVIEW_DUE, ProductStatus.READY_TO_BUY)),
}

data class ProductsUiState(
    // 基础数据
    val lists: List<ShoppingList> = emptyList(),
    val allProducts: List<Product> = emptyList(),
    val festivals: List<ShoppingFestival> = emptyList(),
    val isLoading: Boolean = true,

    // 底部筛选面板
    val showFilterPanel: Boolean = false,
    // "未分类"是清单区块里的特殊 chip（不属于任何清单的商品）
    val unlistedOnly: Boolean = false,
    val selectedListIds: List<String> = emptyList(),
    val activeStatusGroup: StatusGroupFilter? = null,
    val activePriorityFilter: Priority? = null,
    val activePriceRange: PriceRangeFilter = PriceRangeFilter.ALL,
    val activeFestivalFilter: String? = null,

    // "本周需决策"分区展开状态（默认展开；瞬态，不落持久化）
    val decisionExpanded: Boolean = true,

    // —— 派生数据：由 ViewModel 在数据/筛选变化时计算一次并存储 ——
    // 不做成 getter，避免 Compose 重组期间反复执行全量过滤与分区（O(n)）
    val filteredProducts: List<Product> = emptyList(),
    val decisionProducts: List<Product> = emptyList(),
    val restProducts: List<Product> = emptyList(),
) {
    /** 是否应用了任何筛选 */
    val hasAdvancedFilters: Boolean
        get() = unlistedOnly ||
            selectedListIds.isNotEmpty() ||
            activeStatusGroup != null ||
            activePriorityFilter != null ||
            activePriceRange != PriceRangeFilter.ALL ||
            activeFestivalFilter != null

    val activeFilterCount: Int
        get() = (if (unlistedOnly) 1 else 0) +
            selectedListIds.size +
            (if (activeStatusGroup != null) 1 else 0) +
            (if (activePriorityFilter != null) 1 else 0) +
            (if (activePriceRange != PriceRangeFilter.ALL) 1 else 0) +
            (if (activeFestivalFilter != null) 1 else 0)
}

/** 应用"未分类"与高级筛选。价格上限为开区间，避免边界值同时命中两个区间（如 100 元）。 */
private fun computeFilteredProducts(state: ProductsUiState, now: Instant = Instant.now()): List<Product> {
    var result = state.allProducts.filter { it.status != ProductStatus.BOUGHT && it.status != ProductStatus.ABANDONED }

    // "未分类"：只保留不属于任何清单的商品
    if (state.unlistedOnly) {
        result = result.filter { it.listIds.isEmpty() }
    }

    // 多清单筛选：有交集即匹配
    if (state.selectedListIds.isNotEmpty()) {
        result = result.filter { product -> product.listIds.any { it in state.selectedListIds } }
    }

    // 状态
    state.activeStatusGroup?.let { g -> result = result.filter { it.status in g.statuses } }

    // 优先级
    state.activePriorityFilter?.let { priority -> result = result.filter { it.priority == priority } }

    // 价格区间
    if (state.activePriceRange != PriceRangeFilter.ALL) {
        result = result.filter { product ->
            val price = product.currentPrice ?: return@filter false
            val minOk = state.activePriceRange.min?.let { price >= it } != false
            val maxOk = state.activePriceRange.max?.let { price < it } != false
            minOk && maxOk
        }
    }

    // 购物节
    state.activeFestivalFilter?.let { fid -> result = result.filter { it.festivalId == fid } }

    return result
}

/** 重新计算派生数据。任何影响 filteredProducts 的字段变化后都必须调用。 */
private fun ProductsUiState.withDerived(now: Instant = Instant.now()): ProductsUiState {
    val filtered = computeFilteredProducts(this, now)
    val partition = partitionDecisionDue(filtered, now = now, festivals = festivals)
    return copy(
        filteredProducts = filtered,
        decisionProducts = partition.decision,
        restProducts = partition.rest,
    )
}

@HiltViewModel
class ProductsViewModel @Inject constructor(
    private val shoppingListRepository: ShoppingListRepository,
    private val productRepository: ProductRepository,
    private val festivalRepository: FestivalRepository,
    private val filterPreferences: FilterPreferences,
) : ViewModel() {

    private val _uiState: MutableStateFlow<ProductsUiState>
    val uiState: StateFlow<ProductsUiState>

    init {
        _uiState = MutableStateFlow(ProductsUiState().withDerived())
        uiState = _uiState.asStateFlow()

        // 从持久化中恢复筛选状态（单次 DataStore 读取）；
        // 枚举名解析失败时回退默认值（防止枚举重命名后崩溃），状态分组兼容旧版状态 id（已在 parseStatusGroup 处理）
        viewModelScope.launch {
            val snapshot = filterPreferences.load()
            _uiState.update {
                it.copy(
                    unlistedOnly = snapshot.unlistedOnly,
                    selectedListIds = snapshot.selectedListIds.toList(),
                    activeStatusGroup = parseStatusGroup(snapshot.activeStatus),
                    activePriorityFilter = snapshot.activePriority,
                    activePriceRange = runCatching { PriceRangeFilter.valueOf(snapshot.activePriceRange) }.getOrDefault(PriceRangeFilter.ALL),
                    activeFestivalFilter = snapshot.activeFestival,
                ).withDerived()
            }
        }

        viewModelScope.launch {
            combine(
                shoppingListRepository.getAllLists(),
                productRepository.getAllProducts(),
                festivalRepository.loadPresetFestivalsFlow(),
            ) { lists, products, festivals ->
                _uiState.value.copy(
                    lists = lists,
                    allProducts = products,
                    festivals = festivals,
                    isLoading = false,
                )
            }.collect { _uiState.value = it.withDerived() }
        }
    }

    /**
     * 修改状态。
     * @param recompute 是否重算派生数据（filteredProducts/decisionProducts/restProducts）；只改瞬态 UI 字段（弹窗开关）时传 false，
     *                  避免打开一个弹窗就全量过滤+分区一遍
     * @param persist 是否持久化筛选偏好；只有筛选变化才需要
     */
    private fun updateState(
        recompute: Boolean = true,
        persist: Boolean = true,
        transform: (ProductsUiState) -> ProductsUiState,
    ) {
        val newState = transform(_uiState.value).let { if (recompute) it.withDerived() else it }
        _uiState.value = newState
        if (persist) persistFilters(newState)
    }

    /** DataStore 写入为挂起操作：fire-and-forget，单次事务写入整个快照，失败不影响界面状态 */
    private fun persistFilters(state: ProductsUiState) {
        viewModelScope.launch {
            filterPreferences.save(state.toSnapshot())
        }
    }

    private fun ProductsUiState.toSnapshot() = FilterSnapshot(
        unlistedOnly = unlistedOnly,
        selectedListIds = selectedListIds.toSet(),
        activeStatus = activeStatusGroup?.name,
        activePriority = activePriorityFilter,
        activePriceRange = activePriceRange.name,
        activeFestival = activeFestivalFilter,
    )

    // "未分类"筛选（清单区块里的特殊 chip，开关式：再点一次取消）
    fun onUnlistedToggle() { updateState { it.copy(unlistedOnly = !it.unlistedOnly) } }

    // 底部筛选面板（瞬态 UI：不重算、不持久化）
    fun showFilterPanel() { updateState(recompute = false, persist = false) { it.copy(showFilterPanel = true) } }
    fun dismissFilterPanel() { updateState(recompute = false, persist = false) { it.copy(showFilterPanel = false) } }

    fun toggleListFilter(listId: String) {
        updateState { state ->
            val updated = if (listId in state.selectedListIds) {
                state.selectedListIds - listId
            } else {
                state.selectedListIds + listId
            }
            state.copy(selectedListIds = updated)
        }
    }

    fun onStatusGroupFilter(group: StatusGroupFilter?) { updateState { it.copy(activeStatusGroup = group) } }
    fun onPriorityFilter(priority: Priority?) { updateState { it.copy(activePriorityFilter = priority) } }
    fun onPriceRangeFilter(range: PriceRangeFilter) { updateState { it.copy(activePriceRange = range) } }
    fun onFestivalFilter(festivalId: String?) { updateState { it.copy(activeFestivalFilter = festivalId) } }

    /** 清空全部筛选，重置为默认"全部" */
    fun clearAllFilters() {
        updateState {
            it.copy(
                unlistedOnly = false,
                selectedListIds = emptyList(),
                activeStatusGroup = null,
                activePriorityFilter = null,
                activePriceRange = PriceRangeFilter.ALL,
                activeFestivalFilter = null,
            )
        }
    }

    /** 切换"本周需决策"分区展开/折叠（瞬态 UI：不影响派生数据，展开状态也不落持久化） */
    fun toggleDecisionExpansion() {
        updateState(recompute = false, persist = false) { it.copy(decisionExpanded = !it.decisionExpanded) }
    }
}

/**
 * 解析持久化的状态筛选分组：优先组枚举名（DECIDABLE），
 * 兼容旧版存的状态枚举名/旧 id（如 "cooling"、"ready_to_buy"），映射到对应组；无法识别回退 null。
 */
private fun parseStatusGroup(raw: String?): StatusGroupFilter? {
    raw ?: return null
    runCatching { StatusGroupFilter.valueOf(raw) }.getOrNull()?.let { return it }
    val legacyStatus = runCatching { ProductStatus.valueOf(raw) }.getOrNull()
        ?: ProductStatus.fromIdOrNull(raw)
        ?: return null
    return StatusGroupFilter.entries.firstOrNull { legacyStatus in it.statuses }
}
