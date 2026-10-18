package com.buylater.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buylater.data.local.SearchHistoryStore
import com.buylater.data.local.updateSearchHistory
import com.buylater.core.util.AppClock
import com.buylater.domain.repository.FestivalRepository
import com.buylater.domain.model.withEffectiveStatus
import com.buylater.domain.model.isActive
import com.buylater.domain.model.categoryName
import com.buylater.domain.model.Product
import com.buylater.domain.model.ShoppingList
import com.buylater.domain.repository.ProductRepository
import com.buylater.domain.repository.ShoppingListRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SearchUiState(
    val query: String = "",
    val isLoading: Boolean = true,
    val matchedProducts: List<Product> = emptyList(),
    val matchedLists: List<ShoppingList> = emptyList(),
    val listProductCounts: Map<String, Int> = emptyMap(),
    val history: List<String> = emptyList(),
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    productRepository: ProductRepository,
    shoppingListRepository: ShoppingListRepository,
    private val searchHistoryStore: SearchHistoryStore,
    festivalRepository: FestivalRepository,
    clock: AppClock = AppClock(),
) : ViewModel() {

    private val query = MutableStateFlow("")

    /** 最近搜索历史单独成流，避免 combine 重建 SearchUiState 时丢失 */
    private val history = MutableStateFlow(searchHistoryStore.load())

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                combine(query, history) { q, h -> q to h },
                productRepository.getAllProducts(),
                shoppingListRepository.getAllLists(),
                festivalRepository.loadPresetFestivalsFlow(),
                clock.now,
            ) { search, rawProducts, lists, festivals, now ->
                val (q, history) = search
                val products = rawProducts.withEffectiveStatus(now, festivals)
                val counts = lists.associate { list ->
                    list.id to products.count { it.isActive() && list.id in it.listIds }
                }
                val trimmed = q.trim().lowercase()
                if (trimmed.isEmpty()) {
                    SearchUiState(
                        query = q,
                        isLoading = false,
                        listProductCounts = counts,
                        history = history,
                    )
                } else {
                    SearchUiState(
                        query = q,
                        isLoading = false,
                        // 搜索覆盖全部状态（含已购/已放弃），与商品概览页的"排除已完成"口径不同
                        matchedProducts = products.filter { p ->
                            p.title.lowercase().contains(trimmed) ||
                                p.note?.lowercase()?.contains(trimmed) == true ||
                                p.reason?.lowercase()?.contains(trimmed) == true ||
                                p.categoryName().lowercase().contains(trimmed) ||
                                p.platform?.lowercase()?.contains(trimmed) == true ||
                                p.tags.any { it.lowercase().contains(trimmed) } ||
                                p.seriesName?.lowercase()?.contains(trimmed) == true
                        },
                        matchedLists = lists.filter { l ->
                            l.name.lowercase().contains(trimmed) ||
                                l.description?.lowercase()?.contains(trimmed) == true
                        },
                        listProductCounts = counts,
                        history = history,
                    )
                }
            }.collect { _uiState.value = it }
        }
    }

    /** 搜索词本身不持久化（沿用原想买清单页的约定），但搜索历史会持久化 */
    fun onQueryChange(value: String) {
        query.value = value
    }

    /** 把当前搜索词写入最近搜索历史（空白词忽略） */
    fun saveCurrentQuery() {
        val trimmed = query.value.trim()
        if (trimmed.isEmpty()) return
        val updated = updateSearchHistory(history.value, trimmed)
        history.value = updated
        searchHistoryStore.save(updated)
    }

    fun clearHistory() {
        history.value = emptyList()
        searchHistoryStore.save(emptyList())
    }
}
