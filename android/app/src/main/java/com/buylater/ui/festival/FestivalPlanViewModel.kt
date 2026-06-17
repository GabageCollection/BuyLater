package com.buylater.ui.festival

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buylater.data.local.CustomFestivalEntry
import com.buylater.data.local.FestivalDateStore
import com.buylater.data.repository.ProductRepository
import com.buylater.data.repository.toDomain
import com.buylater.domain.model.*
import com.buylater.domain.usecase.FestivalStats
import com.buylater.domain.usecase.FestivalStatsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

enum class FestivalViewMode { FESTIVAL, CATEGORY, STATUS }

data class FestivalPlanUiState(
    val viewMode: FestivalViewMode = FestivalViewMode.FESTIVAL,
    val festivalGroups: List<FestivalGroup> = emptyList(),
    val categoryGroups: List<CategoryGroup> = emptyList(),
    val statusGroups: List<StatusGroup> = emptyList(),
    val reviewStats: ReviewStats = ReviewStats(),
)

data class ReviewStats(
    val purchasedCount: Int = 0,
    val purchasedTotal: Double = 0.0,
    val abandonedCount: Int = 0,
    val abandonedTotalSaved: Double = 0.0,
    val priceReachedCount: Int = 0,
    val coolingAbandonedCount: Int = 0,
)

data class FestivalGroup(
    val festival: ShoppingFestival,
    val stats: FestivalStats,
    val daysUntil: Int,
    val hasEnded: Boolean,
)

data class CategoryGroup(
    val category: ProductCategory,
    val stats: FestivalStats,
)

data class StatusGroup(
    val status: ProductStatus,
    val stats: FestivalStats,
)

@HiltViewModel
class FestivalPlanViewModel @Inject constructor(
    productRepository: ProductRepository,
    private val statsUseCase: FestivalStatsUseCase,
    private val festivalDateStore: FestivalDateStore,
) : ViewModel() {

    private val cachedProducts: List<Product> = emptyList()

    private val productsState = productRepository
        .getAllProducts()
        .map { entities -> entities.map { it.toDomain() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow(FestivalPlanUiState())
    val uiState: StateFlow<FestivalPlanUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            productsState.collect { products ->
                buildState(products)
            }
        }
    }

    private fun buildState(products: List<Product>) {
        val now = LocalDate.now()
        val purchased = products.filter { it.status == ProductStatus.PURCHASED }
        val abandoned = products.filter { it.status == ProductStatus.ABANDONED }

        val reviewStats = ReviewStats(
            purchasedCount = purchased.size,
            purchasedTotal = purchased.sumOf { it.purchasedPrice ?: it.currentPrice ?: 0.0 },
            abandonedCount = abandoned.size,
            abandonedTotalSaved = abandoned.sumOf { it.currentPrice ?: 0.0 },
            priceReachedCount = products.count { it.isPriceReached },
            coolingAbandonedCount = abandoned.count { it.coolingStartAt != null },
        )

        _uiState.update {
            it.copy(
                festivalGroups = loadPresetFestivals(festivalDateStore).map { f ->
                    val days = getDaysUntil(f.date)
                    val d = LocalDate.parse(f.date)
                    FestivalGroup(
                        festival = f,
                        stats = statsUseCase.byFestival(products, f),
                        daysUntil = days,
                        hasEnded = d.plusDays(7) < now,
                    )
                }.filter { it.stats.itemCount > 0 || !it.hasEnded }
                    .sortedBy { it.daysUntil },
                categoryGroups = ProductCategory.entries
                    .map { c -> CategoryGroup(c, statsUseCase.byCategory(products, c)) }
                    .filter { it.stats.itemCount > 0 },
                statusGroups = ProductStatus.entries
                    .map { s -> StatusGroup(s, statsUseCase.byStatus(products, s)) }
                    .filter { it.stats.itemCount > 0 },
                reviewStats = reviewStats,
            )
        }
    }

    fun setViewMode(mode: FestivalViewMode) {
        _uiState.update { it.copy(viewMode = mode) }
    }

    fun addCustomFestival(name: String, date: String, emoji: String, color: Long) {
        val id = "custom_${System.currentTimeMillis()}"
        festivalDateStore.addCustomFestival(
            CustomFestivalEntry(id, name, date, emoji, color)
        )
        buildState(cachedProducts)
    }
}
