package com.buylater.ui.products

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buylater.core.util.AppClock
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.RationalReviewSummary
import com.buylater.domain.model.ShoppingFestival
import com.buylater.domain.model.ShoppingList
import com.buylater.domain.model.isActive
import com.buylater.domain.model.summarizeRationalReview
import com.buylater.domain.model.withEffectiveStatus
import com.buylater.domain.repository.FestivalRepository
import com.buylater.domain.repository.ProductRepository
import com.buylater.domain.repository.ShoppingListRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject

/** 「记录」页历史筛选 */
enum class RecordFilter(val label: String) {
    ALL("全部"),
    BOUGHT("已买下"),
    ABANDONED("已放弃"),
}

/** 「记录」页复盘时间范围 */
enum class ReviewPeriod(val label: String) {
    THIS_MONTH("本月"),
    THIS_YEAR("今年"),
    ALL("全部"),
}

data class HistoryMonthGroup(
    val yearMonth: YearMonth,
    val label: String,
    val products: List<Product>,
)

data class ProductsUiState(
    val lists: List<ShoppingList> = emptyList(),
    val allProducts: List<Product> = emptyList(),
    val festivals: List<ShoppingFestival> = emptyList(),
    val isLoading: Boolean = true,

    val recordFilter: RecordFilter = RecordFilter.ALL,
    val reviewPeriod: ReviewPeriod = ReviewPeriod.ALL,
    val isSearchOpen: Boolean = false,
    val searchQuery: String = "",

    val historyProducts: List<Product> = emptyList(),
    val historyMonthGroups: List<HistoryMonthGroup> = emptyList(),
    val activeProductCount: Int = 0,
    val historyProductCount: Int = 0,
    val totalHistoryCount: Int = 0,
    val reviewSummary: RationalReviewSummary = RationalReviewSummary(),
) {
    val hasAnyHistory: Boolean get() = totalHistoryCount > 0
}

private fun buildRecordsUiState(
    lists: List<ShoppingList>,
    products: List<Product>,
    festivals: List<ShoppingFestival>,
    now: Instant,
    filter: RecordFilter,
    period: ReviewPeriod,
    isSearchOpen: Boolean,
    searchQuery: String,
): ProductsUiState {
    val zone = ZoneId.systemDefault()
    val nowDate = now.atZone(zone).toLocalDate()
    val currentMonth = YearMonth.from(nowDate)
    val effective = products.withEffectiveStatus(now, festivals)
    val allTerminal = effective.filterNot { it.isActive() }
    val periodTerminal = when (period) {
        ReviewPeriod.ALL -> allTerminal
        ReviewPeriod.THIS_MONTH -> allTerminal.filter { product ->
            val ts = product.purchasedAt ?: product.updatedAt
            YearMonth.from(ts.atZone(zone).toLocalDate()) == currentMonth
        }
        ReviewPeriod.THIS_YEAR -> allTerminal.filter { product ->
            val ts = product.purchasedAt ?: product.updatedAt
            ts.atZone(zone).toLocalDate().year == nowDate.year
        }
    }
    val query = searchQuery.trim().lowercase()

    val filtered = periodTerminal.filter { product ->
        val statusOk = when (filter) {
            RecordFilter.ALL -> true
            RecordFilter.BOUGHT -> product.status == ProductStatus.BOUGHT
            RecordFilter.ABANDONED -> product.status == ProductStatus.ABANDONED
        }
        if (!statusOk) return@filter false
        if (query.isEmpty()) return@filter true
        val hay = listOfNotNull(
            product.title,
            product.reason,
            product.abandonedReason,
            product.note,
            product.platform,
        ).joinToString(" ").lowercase()
        query in hay
    }.sortedByDescending { it.purchasedAt ?: it.updatedAt }

    val monthGroups = filtered
        .groupBy { product ->
            val ts = product.purchasedAt ?: product.updatedAt
            YearMonth.from(ts.atZone(zone).toLocalDate())
        }
        .entries
        .sortedByDescending { it.key }
        .map { (ym, items) ->
            HistoryMonthGroup(
                yearMonth = ym,
                label = "${ym.year}年${ym.monthValue}月",
                products = items,
            )
        }

    return ProductsUiState(
        lists = lists,
        allProducts = effective,
        festivals = festivals,
        isLoading = false,
        recordFilter = filter,
        reviewPeriod = period,
        isSearchOpen = isSearchOpen,
        searchQuery = searchQuery,
        historyProducts = filtered,
        historyMonthGroups = monthGroups,
        activeProductCount = effective.size - allTerminal.size,
        historyProductCount = periodTerminal.size,
        totalHistoryCount = allTerminal.size,
        reviewSummary = summarizeRationalReview(periodTerminal),
    )
}

@HiltViewModel
class ProductsViewModel @Inject constructor(
    private val shoppingListRepository: ShoppingListRepository,
    private val productRepository: ProductRepository,
    private val festivalRepository: FestivalRepository,
    private val clock: AppClock = AppClock(),
) : ViewModel() {

    private data class Controls(
        val filter: RecordFilter = RecordFilter.ALL,
        val period: ReviewPeriod = ReviewPeriod.ALL,
        val isSearchOpen: Boolean = false,
        val searchQuery: String = "",
    )

    private val controls = MutableStateFlow(Controls())
    private val _uiState = MutableStateFlow(ProductsUiState())
    val uiState: StateFlow<ProductsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                shoppingListRepository.getAllLists(),
                productRepository.getAllProducts(),
                festivalRepository.loadPresetFestivalsFlow(),
                clock.now,
                controls,
            ) { lists, products, festivals, now, ctrl ->
                buildRecordsUiState(
                    lists = lists,
                    products = products,
                    festivals = festivals,
                    now = now,
                    filter = ctrl.filter,
                    period = ctrl.period,
                    isSearchOpen = ctrl.isSearchOpen,
                    searchQuery = ctrl.searchQuery,
                )
            }.collect { _uiState.value = it }
        }
    }

    fun selectFilter(filter: RecordFilter) {
        controls.update { it.copy(filter = filter) }
    }

    fun selectPeriod(period: ReviewPeriod) {
        controls.update { it.copy(period = period) }
    }

    fun toggleSearch() {
        controls.update { current ->
            val next = !current.isSearchOpen
            current.copy(isSearchOpen = next, searchQuery = if (next) current.searchQuery else "")
        }
    }

    fun onSearchQueryChange(query: String) {
        controls.update { it.copy(searchQuery = query) }
    }
}
