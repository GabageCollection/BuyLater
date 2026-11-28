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
import com.buylater.domain.model.withEffectiveStatus
import com.buylater.domain.repository.ShoppingListRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import com.buylater.core.util.AppClock
import com.buylater.domain.model.categoryName
import java.time.Instant
import javax.inject.Inject

enum class PriceRangeFilter(val label: String, val min: Double?, val max: Double?) {
    ALL("全部", null, null),
    UNDER_500("500元以下", null, 500.0),
    BETWEEN_500_2000("500-2000元", 500.0, 2000.0),
    OVER_2000("2000元以上", 2000.0, null),
}

/** 状态筛选的三组划分：把 8 个商品状态归并为用户可理解的三组。 */
enum class StatusGroupFilter(val label: String, val statuses: Set<ProductStatus>) {
    RECORDED("记录中", setOf(ProductStatus.CAPTURED)),
    WAITING("等待中", setOf(ProductStatus.COOLING, ProductStatus.WAITING_PRICE, ProductStatus.WAITING_FESTIVAL, ProductStatus.WAITING_DATE)),
    DECIDABLE("该做决定了", setOf(ProductStatus.REVIEW_DUE, ProductStatus.READY_TO_BUY)),
    BOUGHT("已购买", setOf(ProductStatus.BOUGHT)),
    ABANDONED("已放弃", setOf(ProductStatus.ABANDONED)),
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
    val activeCategoryFilter: String? = null,
    val categories: List<Pair<String, String>> = emptyList(),
    val historyProductCount: Int = 0,
    val filterSaveError: String? = null,

    // "本周需决策"分区展开状态（默认展开；瞬态，不落持久化）
    val decisionExpanded: Boolean = true,

    // —— 派生数据：由 ViewModel 在数据/筛选变化时计算一次并存储 ——
    // 不做成 getter，避免 Compose 重组期间反复执行全量过滤与分区（O(n)）
    val filteredProducts: List<Product> = emptyList(),
    val decisionProducts: List<Product> = emptyList(),
    val restProducts: List<Product> = emptyList(),
    val activeProductCount: Int = 0,
    val decisionProductCount: Int = 0,
) {
    /** 是否应用了任何筛选 */
    val hasAdvancedFilters: Boolean
        get() = unlistedOnly ||
            selectedListIds.isNotEmpty() ||
            activeStatusGroup != null ||
            activePriorityFilter != null ||
            activePriceRange != PriceRangeFilter.ALL ||
            activeFestivalFilter != null || activeCategoryFilter != null

    val activeFilterCount: Int
        get() = (if (unlistedOnly) 1 else 0) +
            selectedListIds.size +
            (if (activeStatusGroup != null) 1 else 0) +
            (if (activePriorityFilter != null) 1 else 0) +
            (if (activePriceRange != PriceRangeFilter.ALL) 1 else 0) +
            (if (activeFestivalFilter != null) 1 else 0) + (if (activeCategoryFilter != null) 1 else 0)
}

/** 应用所有筛选，保留商品顺序及各价格区间的边界语义。 */
private fun computeFilteredProducts(state: ProductsUiState): List<Product> {
    val selectedListIds = state.selectedListIds.toSet()
    return state.allProducts.filter { product ->
        val listFilter = state.unlistedOnly || selectedListIds.isNotEmpty()
        if (listFilter && !(state.unlistedOnly && product.listIds.isEmpty()) &&
            product.listIds.none { it in selectedListIds }) return@filter false
        if (state.activeCategoryFilter != null && product.categoryId != state.activeCategoryFilter) return@filter false
        val statusGroup = state.activeStatusGroup
        if (statusGroup != null && product.status !in statusGroup.statuses) return@filter false
        val priority = state.activePriorityFilter
        if (priority != null && product.priority != priority) return@filter false
        if (!state.activePriceRange.matches(product.plannedPrice)) return@filter false
        val festivalId = state.activeFestivalFilter
        festivalId == null || product.festivalId == festivalId
    }
}

private fun PriceRangeFilter.matches(price: Double?): Boolean {
    if (this == PriceRangeFilter.ALL) return true
    price ?: return false
    val minOk = min?.let {
        if (this == PriceRangeFilter.OVER_2000) price > it else price >= it
    } != false
    val maxOk = max?.let {
        if (this == PriceRangeFilter.BETWEEN_500_2000) price <= it else price < it
    } != false
    return minOk && maxOk
}

/** 重新计算派生数据。任何影响 filteredProducts 的字段变化后都必须调用。 */
private fun ProductsUiState.withDerived(now: Instant = Instant.now()): ProductsUiState {
    // 列表页原本直接渲染数据库里的持久化状态，而详情页会动态重算，
    // 二者在条件刚达成、后台刷新还没跑时会不一致。这里统一换算成有效状态。
    val effectiveProducts = allProducts.withEffectiveStatus(now, festivals)
    val categories = effectiveProducts.map { it.categoryId to it.categoryName() }.distinct().sortedBy { it.second }
    val base = copy(allProducts = effectiveProducts, categories = categories,
        selectedListIds = if (isLoading) selectedListIds else selectedListIds.filter { id -> lists.any { it.id == id } },
        activeCategoryFilter = activeCategoryFilter?.takeIf { id -> isLoading || categories.any { it.first == id } },
        activeFestivalFilter = activeFestivalFilter?.takeIf { id -> isLoading || festivals.any { it.id == id } },
        historyProductCount = effectiveProducts.count { it.status == ProductStatus.BOUGHT || it.status == ProductStatus.ABANDONED })
    val filtered = computeFilteredProducts(base)
    val (activeFiltered, terminalFiltered) = filtered.partition {
        it.status != ProductStatus.BOUGHT && it.status != ProductStatus.ABANDONED
    }
    val partition = partitionDecisionDue(activeFiltered, now = now, festivals = festivals)
    val activeProducts = if (base.hasAdvancedFilters) {
        effectiveProducts.filterNot { it.status == ProductStatus.BOUGHT || it.status == ProductStatus.ABANDONED }
    } else {
        activeFiltered
    }
    val allPartition = if (base.hasAdvancedFilters) {
        partitionDecisionDue(activeProducts, now = now, festivals = festivals)
    } else {
        partition
    }
    return base.copy(
        filteredProducts = filtered,
        decisionProducts = partition.decision,
        restProducts = (partition.rest + terminalFiltered).sortedByDescending { it.updatedAt },
        activeProductCount = activeProducts.size,
        decisionProductCount = allPartition.decision.size,
    )
}

@HiltViewModel
class ProductsViewModel @Inject constructor(
    private val shoppingListRepository: ShoppingListRepository,
    private val productRepository: ProductRepository,
    private val festivalRepository: FestivalRepository,
    private val filterPreferences: FilterPreferences,
    private val clock: AppClock = AppClock(),
) : ViewModel() {

    private val _uiState: MutableStateFlow<ProductsUiState>
    val uiState: StateFlow<ProductsUiState>

    /** 在初始化 load() 完成前若已有用户手动筛选或概览跳转请求，禁止异步 load() 回覆盖 */
    private var hasFilterMutation = false
    private val persistChannel = Channel<FilterSnapshot>(Channel.CONFLATED)

    init {
        _uiState = MutableStateFlow(ProductsUiState().withDerived(clock.now.value))
        uiState = _uiState.asStateFlow()

        // 串行持久化最新筛选快照：避免并发协程乱序写 DataStore 导致旧快照覆盖新快照
        viewModelScope.launch {
            for (snapshot in persistChannel) {
                try {
                    filterPreferences.save(snapshot)
                    _uiState.update { it.copy(filterSaveError = null) }
                } catch (e: Exception) {
                    if (e is kotlinx.coroutines.CancellationException) throw e
                    _uiState.update { it.copy(filterSaveError = "筛选已生效，但暂未保存到设备") }
                }
            }
        }

        // 从持久化中恢复筛选状态（单次 DataStore 读取）；
        // 枚举名解析失败时回退默认值（防止枚举重命名后崩溃），状态分组兼容旧版状态 id（已在 parseStatusGroup 处理）
        viewModelScope.launch {
            val snapshot = try { filterPreferences.load() } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                _uiState.update { it.copy(filterSaveError = "无法读取筛选偏好，已使用默认条件") }
                FilterSnapshot()
            }
            if (hasFilterMutation) return@launch
            _uiState.update {
                it.copy(
                    unlistedOnly = snapshot.unlistedOnly,
                    selectedListIds = snapshot.selectedListIds.toList(),
                    activeStatusGroup = parseStatusGroup(snapshot.activeStatus),
                    activePriorityFilter = snapshot.activePriority,
                    activePriceRange = parsePriceRange(snapshot.activePriceRange),
                    activeFestivalFilter = snapshot.activeFestival,
                    activeCategoryFilter = snapshot.activeCategory,
                ).withDerived(clock.now.value)
            }
        }

        viewModelScope.launch {
            combine(
                shoppingListRepository.getAllLists(),
                productRepository.getAllProducts(),
                festivalRepository.loadPresetFestivalsFlow(),
                clock.now,
            ) { lists, products, festivals, now ->
                _uiState.value.copy(
                    lists = lists,
                    allProducts = products,
                    festivals = festivals,
                    isLoading = false,
                    selectedListIds = _uiState.value.selectedListIds.filter { id -> lists.any { it.id == id } },
                    activeCategoryFilter = _uiState.value.activeCategoryFilter?.takeIf { id -> products.any { it.categoryId == id } },
                    activeFestivalFilter = _uiState.value.activeFestivalFilter?.takeIf { id -> festivals.any { it.id == id } },
                ).withDerived(now)
            }.collect { _uiState.value = it }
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
        if (persist) hasFilterMutation = true
        val newState = transform(_uiState.value).let { if (recompute) it.withDerived(clock.now.value) else it }
        _uiState.value = newState
        if (persist) persistFilters(newState)
    }

    /** DataStore 写入为挂起操作：经 CONFLATED Channel 串行写入最新快照，失败不影响界面状态 */
    private fun persistFilters(state: ProductsUiState) {
        persistChannel.trySend(state.toSnapshot())
    }

    private fun ProductsUiState.toSnapshot() = FilterSnapshot(
        unlistedOnly = unlistedOnly,
        selectedListIds = selectedListIds.toSet(),
        activeStatus = activeStatusGroup?.name,
        activePriority = activePriorityFilter,
        activePriceRange = activePriceRange.name,
        activeFestival = activeFestivalFilter,
        activeCategory = activeCategoryFilter,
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
    fun onCategoryFilter(categoryId: String?) { updateState { it.copy(activeCategoryFilter = categoryId) } }

    fun onFestivalFilter(festivalId: String?) { updateState { it.copy(activeFestivalFilter = festivalId) } }

    fun showOverviewGroup(group: StatusGroupFilter?) {
        hasFilterMutation = true
        updateState { it.copy(unlistedOnly = false, selectedListIds = emptyList(),
            activeStatusGroup = group, activePriorityFilter = null, activePriceRange = PriceRangeFilter.ALL,
            activeFestivalFilter = null, activeCategoryFilter = null, decisionExpanded = true) }
    }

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
                activeCategoryFilter = null,            )
        }
    }

    /** 切换"本周需决策"分区展开/折叠（瞬态 UI：不影响派生数据，展开状态也不落持久化） */
    fun toggleDecisionExpansion() {
        updateState(recompute = false, persist = false) { it.copy(decisionExpanded = !it.decisionExpanded) }
    }
}

/** 恢复价格区间，兼容旧版区间名；无法识别时回退全部。 */
private fun parsePriceRange(raw: String): PriceRangeFilter = when (raw) {
    "UNDER_100", "BETWEEN_100_500" -> PriceRangeFilter.UNDER_500
    "BETWEEN_500_1000", "OVER_1000" -> PriceRangeFilter.BETWEEN_500_2000
    "ALL", "UNDER_500", "BETWEEN_500_2000", "OVER_2000" ->
        runCatching { PriceRangeFilter.valueOf(raw) }.getOrDefault(PriceRangeFilter.ALL)
    else -> PriceRangeFilter.ALL
}

/** 优先恢复组枚举名，兼容旧版状态枚举名与状态 id；无法识别时回退 null。 */
private fun parseStatusGroup(raw: String?): StatusGroupFilter? {
    raw ?: return null
    runCatching { StatusGroupFilter.valueOf(raw) }.getOrNull()?.let { return it }
    val legacyStatus = runCatching { ProductStatus.valueOf(raw) }.getOrNull()
        ?: ProductStatus.fromIdOrNull(raw)
        ?: return null
    return StatusGroupFilter.entries.firstOrNull { legacyStatus in it.statuses }
}
