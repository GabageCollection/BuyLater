package com.buylater.ui.festival

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buylater.domain.model.CustomFestivalEntry
import com.buylater.domain.repository.FestivalRepository
import com.buylater.domain.repository.ProductRepository
import com.buylater.domain.model.*
import com.buylater.domain.usecase.FestivalStats
import com.buylater.domain.usecase.FestivalStatsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

private const val DAYS_IN_WEEK = 7

data class FestivalPlanUiState(
    val festivalGroups: List<FestivalGroup> = emptyList(),
    val reviewStats: ReviewStats = ReviewStats(),
    val monthlyReview: MonthlyDecisionReview = MonthlyDecisionReview(),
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

@HiltViewModel
class FestivalPlanViewModel @Inject constructor(
    private val productRepository: ProductRepository,
    private val statsUseCase: FestivalStatsUseCase,
    private val festivalRepository: FestivalRepository,
) : ViewModel() {

    private val productsState = productRepository
        .getAllProducts()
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
        val purchased = products.filter { it.status == ProductStatus.BOUGHT }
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
                festivalGroups = festivalRepository.loadPresetFestivals().map { f ->
                    val days = getDaysUntil(f.date)
                    val d = LocalDate.parse(f.date)
                    FestivalGroup(
                        festival = f,
                        stats = statsUseCase.byFestival(products, f),
                        daysUntil = days,
                        hasEnded = d.plusDays(DAYS_IN_WEEK.toLong()) < now,
                    )
                }.filter { it.stats.itemCount > 0 || !it.hasEnded }
                    .sortedBy { it.daysUntil },
                reviewStats = reviewStats,
                monthlyReview = getMonthlyDecisionReview(products),
            )
        }
    }

    fun addCustomFestival(name: String, date: String, color: Long) {
        val id = "custom_${System.currentTimeMillis()}"
        festivalRepository.addCustomFestival(
            CustomFestivalEntry(id, name, date, color)
        )
        buildState(productsState.value)
    }

    fun updateFestivalDate(festivalId: String, date: String) {
        festivalRepository.updateFestivalDate(festivalId, date)
        buildState(productsState.value)
    }

    fun deleteFestival(festivalId: String) {
        festivalRepository.deleteFestival(festivalId)
        buildState(productsState.value)
    }
}
