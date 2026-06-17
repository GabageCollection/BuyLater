package com.buylater.ui.wishlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buylater.data.repository.ProductRepository
import com.buylater.data.repository.toDomain
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.ProductStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class SortOption(val displayName: String) {
    NEWEST("最新添加"),
    OLDEST("最早添加"),
    PRICE_HIGH("价格从高到低"),
    PRICE_LOW("价格从低到高"),
    PRIORITY("优先级"),
}

data class WishlistUiState(
    val allProducts: List<Product> = emptyList(),
    val searchQuery: String = "",
    val activeStatusFilter: ProductStatus? = null,
    val activeCategoryFilter: ProductCategory? = null,
    val activeFestivalFilter: String? = null,
    val activeSeriesFilter: String? = null,
    val priceReachedOnly: Boolean = false,
    val sortOption: SortOption = SortOption.NEWEST,
) {
    val filteredProducts: List<Product>
        get() {
            var result = allProducts
            if (searchQuery.isNotBlank()) {
                val q = searchQuery.trim().lowercase()
                result = result.filter { p ->
                    p.title.lowercase().contains(q) || (p.note?.lowercase()?.contains(q) == true)
                }
            }
            activeStatusFilter?.let { status -> result = result.filter { it.status == status } }
            activeCategoryFilter?.let { cat -> result = result.filter { it.categoryId == cat.id } }
            activeFestivalFilter?.let { fid -> result = result.filter { it.festivalId == fid } }
            activeSeriesFilter?.let { series -> result = result.filter { it.seriesName == series } }
            if (priceReachedOnly) {
                result = result.filter { it.isPriceReached }
            }
            return when (sortOption) {
                SortOption.NEWEST -> result.sortedByDescending { it.createdAt }
                SortOption.OLDEST -> result.sortedBy { it.createdAt }
                SortOption.PRICE_HIGH -> result.sortedByDescending { it.currentPrice ?: 0.0 }
                SortOption.PRICE_LOW -> result.sortedBy { it.currentPrice ?: 0.0 }
                SortOption.PRIORITY -> result.sortedByDescending { it.priority.stars }
            }
        }
}

@HiltViewModel
class WishlistViewModel @Inject constructor(
    productRepository: ProductRepository,
) : ViewModel() {

    private val allProducts: StateFlow<List<Product>> = productRepository
        .getAllProducts()
        .map { entities -> entities.map { it.toDomain() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow(WishlistUiState())
    val uiState: StateFlow<WishlistUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            allProducts.collect { products ->
                _uiState.update { it.copy(allProducts = products) }
            }
        }
    }

    fun onSearch(query: String) { _uiState.update { it.copy(searchQuery = query) } }
    fun onStatusFilter(status: ProductStatus?) { _uiState.update { it.copy(activeStatusFilter = status) } }
    fun onCategoryFilter(cat: ProductCategory?) { _uiState.update { it.copy(activeCategoryFilter = cat) } }
    fun onFestivalFilter(fid: String?) { _uiState.update { it.copy(activeFestivalFilter = fid) } }
    fun onSeriesFilter(series: String?) { _uiState.update { it.copy(activeSeriesFilter = series) } }
    fun onPriceReachedFilter(enabled: Boolean) { _uiState.update { it.copy(priceReachedOnly = enabled) } }
    fun onSortChange(sort: SortOption) { _uiState.update { it.copy(sortOption = sort) } }
}
