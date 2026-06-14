package com.buylater.ui.festival

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
) : ViewModel() {

    private val _uiState = MutableStateFlow(FestivalPlanUiState())
    val uiState: StateFlow<FestivalPlanUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            productRepository.getAllProducts().map { entities ->
                entities.map { it.toDomain() }
            }.collect { products ->
                buildState(products)
            }
        }
    }

    private fun buildState(products: List<Product>) {
        val now = LocalDate.now()
        _uiState.update {
            it.copy(
                festivalGroups = PRESET_FESTIVALS.map { f ->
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
            )
        }
    }

    fun setViewMode(mode: FestivalViewMode) {
        _uiState.update { it.copy(viewMode = mode) }
    }
}
