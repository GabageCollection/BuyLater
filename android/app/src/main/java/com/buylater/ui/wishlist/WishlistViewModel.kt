package com.buylater.ui.wishlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buylater.data.local.FilterPreferences
import com.buylater.domain.repository.ProductRepository
import com.buylater.domain.model.ListSortRule
import com.buylater.domain.model.Priority
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.ShoppingList
import com.buylater.domain.model.SmartGroup
import com.buylater.domain.model.getSmartGroups
import com.buylater.domain.usecase.CreateListUseCase
import com.buylater.domain.usecase.DeleteListUseCase
import com.buylater.domain.usecase.GetListsUseCase
import com.buylater.domain.usecase.UpdateListUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.inject.Inject

enum class WishlistTab(val label: String) {
    LISTS("清单"),
    ALL_PRODUCTS("全部商品"),
}

enum class QuickTag(val label: String) {
    ALL("全部"),
    UNLISTED("未分类"),
    RECENTLY_EDITED("最近编辑"),
}

enum class PriceRangeFilter(val label: String, val min: Double?, val max: Double?) {
    ALL("全部", null, null),
    UNDER_100("100元以下", null, 100.0),
    BETWEEN_100_500("100-500元", 100.0, 500.0),
    BETWEEN_500_1000("500-1000元", 500.0, 1000.0),
    OVER_1000("1000元以上", 1000.0, null),
}

data class WishlistUiState(
    // 基础数据
    val lists: List<ShoppingList> = emptyList(),
    val allProducts: List<Product> = emptyList(),
    val listProductCounts: Map<String, Int> = emptyMap(),
    val isLoading: Boolean = true,

    // 视图切换
    val selectedTab: WishlistTab = WishlistTab.LISTS,

    // 清单管理 sheet
    val showAddSheet: Boolean = false,
    val editingList: ShoppingList? = null,

    // 搜索
    val searchQuery: String = "",

    // 快速标签
    val quickTag: QuickTag = QuickTag.ALL,

    // 底部筛选面板
    val showFilterPanel: Boolean = false,
    val selectedListIds: List<String> = emptyList(),
    val activeStatusFilter: ProductStatus? = null,
    val activePriorityFilter: Priority? = null,
    val activePriceRange: PriceRangeFilter = PriceRangeFilter.ALL,
    val activeFestivalFilter: String? = null,

    // 分组展开状态（默认只展开"本周需决策"）
    val expandedGroups: Set<SmartGroup> = setOf(SmartGroup.THIS_WEEK_DECISION),

    // —— 派生数据：由 ViewModel 在数据/筛选变化时计算一次并存储 ——
    // 不做成 getter，避免 Compose 重组期间反复执行全量过滤与分组（O(n)）
    val filteredProducts: List<Product> = emptyList(),
    val groupedProducts: Map<SmartGroup, List<Product>> = emptyMap(),
) {
    /** 是否应用了除搜索和快速标签外的筛选 */
    val hasAdvancedFilters: Boolean
        get() = selectedListIds.isNotEmpty() ||
            activeStatusFilter != null ||
            activePriorityFilter != null ||
            activePriceRange != PriceRangeFilter.ALL ||
            activeFestivalFilter != null

    val activeFilterCount: Int
        get() = selectedListIds.size +
            (if (activeStatusFilter != null) 1 else 0) +
            (if (activePriorityFilter != null) 1 else 0) +
            (if (activePriceRange != PriceRangeFilter.ALL) 1 else 0) +
            (if (activeFestivalFilter != null) 1 else 0)
}

/** 应用搜索、快速标签与高级筛选。价格上限为开区间，避免边界值同时命中两个区间（如 100 元）。 */
private fun computeFilteredProducts(state: WishlistUiState): List<Product> {
    var result = state.allProducts.filter { it.status != ProductStatus.BOUGHT && it.status != ProductStatus.ABANDONED }

    // 搜索
    if (state.searchQuery.isNotBlank()) {
        val q = state.searchQuery.trim().lowercase()
        result = result.filter { p ->
            p.title.lowercase().contains(q) || (p.note?.lowercase()?.contains(q) == true) || (p.reason?.lowercase()?.contains(q) == true)
        }
    }

    // 快速标签
    result = when (state.quickTag) {
        QuickTag.ALL -> result
        QuickTag.UNLISTED -> result.filter { it.listIds.isEmpty() }
        QuickTag.RECENTLY_EDITED -> {
            val sevenDaysAgo = Instant.now().minus(7, ChronoUnit.DAYS)
            result.filter { it.updatedAt.isAfter(sevenDaysAgo) }
        }
    }

    // 多清单筛选：有交集即匹配
    if (state.selectedListIds.isNotEmpty()) {
        result = result.filter { product -> product.listIds.any { it in state.selectedListIds } }
    }

    // 状态
    state.activeStatusFilter?.let { status -> result = result.filter { it.status == status } }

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

/** 按智能分组分组后的商品（组内按更新时间倒序） */
private fun computeGroupedProducts(filtered: List<Product>): Map<SmartGroup, List<Product>> {
    val groups = mutableMapOf<SmartGroup, MutableList<Product>>()
    SmartGroup.entries.forEach { groups[it] = mutableListOf() }
    filtered.forEach { product ->
        getSmartGroups(product).forEach { group ->
            groups[group]?.add(product)
        }
    }
    return SmartGroup.entries.associateWith { group ->
        (groups[group] ?: emptyList()).sortedByDescending { it.updatedAt }
    }
}

/** 重新计算派生数据。任何影响 filteredProducts 的字段变化后都必须调用。 */
private fun WishlistUiState.withDerived(): WishlistUiState {
    val filtered = computeFilteredProducts(this)
    return copy(
        filteredProducts = filtered,
        groupedProducts = computeGroupedProducts(filtered),
    )
}

@HiltViewModel
class WishlistViewModel @Inject constructor(
    getListsUseCase: GetListsUseCase,
    productRepository: ProductRepository,
    private val filterPreferences: FilterPreferences,
    private val createListUseCase: CreateListUseCase,
    private val updateListUseCase: UpdateListUseCase,
    private val deleteListUseCase: DeleteListUseCase,
) : ViewModel() {

    private val _uiState: MutableStateFlow<WishlistUiState>
    val uiState: StateFlow<WishlistUiState>

    init {
        _uiState = MutableStateFlow(WishlistUiState().withDerived())
        uiState = _uiState.asStateFlow()

        // 从持久化中恢复筛选状态（DataStore 为异步读取），读取失败时回退默认值（防止枚举重命名后崩溃）
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    selectedTab = runCatching { WishlistTab.valueOf(filterPreferences.getSelectedTab()) }.getOrDefault(WishlistTab.LISTS),
                    quickTag = runCatching { QuickTag.valueOf(filterPreferences.getQuickTag()) }.getOrDefault(QuickTag.ALL),
                    selectedListIds = filterPreferences.getSelectedListIds().toList(),
                    activeStatusFilter = filterPreferences.getActiveStatus()?.let { id -> runCatching { ProductStatus.valueOf(id) }.getOrNull() },
                    activePriorityFilter = filterPreferences.getActivePriority()?.let { id -> runCatching { Priority.valueOf(id) }.getOrNull() },
                    activePriceRange = runCatching { PriceRangeFilter.valueOf(filterPreferences.getActivePriceRange()) }.getOrDefault(PriceRangeFilter.ALL),
                    activeFestivalFilter = filterPreferences.getActiveFestival(),
                ).withDerived()
            }
        }

        viewModelScope.launch {
            combine(
                getListsUseCase(),
                productRepository.getAllProducts(),
            ) { lists, products ->
                val counts = lists.associate { list ->
                    list.id to products.count { list.id in it.listIds }
                }
                _uiState.value.copy(
                    lists = lists,
                    allProducts = products,
                    listProductCounts = counts,
                    isLoading = false,
                )
            }.collect { _uiState.value = it.withDerived() }
        }
    }

    private fun updateState(transform: (WishlistUiState) -> WishlistUiState) {
        val newState = transform(_uiState.value).withDerived()
        _uiState.value = newState
        persistFilters(newState)
    }

    /** DataStore 写入为挂起操作：fire-and-forget，写入失败不影响界面状态 */
    private fun persistFilters(state: WishlistUiState) {
        viewModelScope.launch {
            filterPreferences.saveSelectedTab(state.selectedTab.name)
            filterPreferences.saveQuickTag(state.quickTag.name)
            filterPreferences.saveSelectedListIds(state.selectedListIds.toSet())
            filterPreferences.saveActiveStatus(state.activeStatusFilter?.name)
            filterPreferences.saveActivePriority(state.activePriorityFilter?.name)
            filterPreferences.saveActivePriceRange(state.activePriceRange.name)
            filterPreferences.saveActiveFestival(state.activeFestivalFilter)
        }
    }

    // Tab 切换
    fun onTabSelected(tab: WishlistTab) { updateState { it.copy(selectedTab = tab) } }

    // 清单管理
    fun showAddSheet() { updateState { it.copy(showAddSheet = true, editingList = null) } }
    fun showEditSheet(list: ShoppingList) { updateState { it.copy(showAddSheet = true, editingList = list) } }
    fun dismissSheet() { updateState { it.copy(showAddSheet = false, editingList = null) } }

    fun createList(name: String, colorHex: String, budgetCap: Double?, sortRuleId: String, description: String?) {
        viewModelScope.launch {
            createListUseCase(
                name = name,
                colorHex = colorHex,
                budgetCap = budgetCap,
                sortRule = ListSortRule.fromId(sortRuleId),
                description = description,
            )
            dismissSheet()
        }
    }

    fun updateList(list: ShoppingList) {
        viewModelScope.launch {
            updateListUseCase(list)
            dismissSheet()
        }
    }

    fun deleteList(list: ShoppingList) {
        viewModelScope.launch {
            deleteListUseCase(list)
        }
    }

    // 搜索（不持久化）
    fun onSearch(query: String) { _uiState.update { it.copy(searchQuery = query).withDerived() } }

    // 快速标签
    fun onQuickTagSelected(tag: QuickTag) { updateState { it.copy(quickTag = tag) } }

    // 底部筛选面板
    fun showFilterPanel() { _uiState.update { it.copy(showFilterPanel = true) } }
    fun dismissFilterPanel() { _uiState.update { it.copy(showFilterPanel = false) } }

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

    fun onStatusFilter(status: ProductStatus?) { updateState { it.copy(activeStatusFilter = status) } }
    fun onPriorityFilter(priority: Priority?) { updateState { it.copy(activePriorityFilter = priority) } }
    fun onPriceRangeFilter(range: PriceRangeFilter) { updateState { it.copy(activePriceRange = range) } }
    fun onFestivalFilter(festivalId: String?) { updateState { it.copy(activeFestivalFilter = festivalId) } }

    fun clearAdvancedFilters() {
        updateState {
            it.copy(
                selectedListIds = emptyList(),
                activeStatusFilter = null,
                activePriorityFilter = null,
                activePriceRange = PriceRangeFilter.ALL,
                activeFestivalFilter = null,
            )
        }
    }

    /** 切换分组展开/折叠（不影响派生数据，无需重算） */
    fun toggleGroupExpansion(group: SmartGroup) {
        _uiState.update { state ->
            val updated = if (group in state.expandedGroups) {
                state.expandedGroups - group
            } else {
                state.expandedGroups + group
            }
            state.copy(expandedGroups = updated)
        }
    }
}