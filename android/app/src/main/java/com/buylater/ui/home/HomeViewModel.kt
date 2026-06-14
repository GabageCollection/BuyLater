package com.buylater.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buylater.data.repository.ProductRepository
import com.buylater.data.repository.toDomain
import com.buylater.domain.model.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import java.time.LocalDate
import javax.inject.Inject

data class HomeUiState(
    val statusCounts: Map<ProductStatus, Int> = emptyMap(),
    val totalCount: Int = 0,
    val upcomingFestivals: List<FestivalSummary> = emptyList(),
    val recentProducts: List<Product> = emptyList(),
)

data class FestivalSummary(
    val festival: ShoppingFestival,
    val daysUntil: Int,
    val productCount: Int,
    val targetTotal: Double,
    val hasEnded: Boolean,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    productRepository: ProductRepository,
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = productRepository
        .getAllProducts()
        .map { entities ->
            val products = entities.map { it.toDomain() }
            val statusCounts = ProductStatus.entries.associateWith { status ->
                products.count { it.status == status }
            }

            val now = LocalDate.now()
            val festivals = PRESET_FESTIVALS.map { f ->
                val items = products.filter { f.id in it.festivalTags }
                val days = getDaysUntil(f.date)
                val d = LocalDate.parse(f.date)
                val ended = d.plusDays(7) < now
                FestivalSummary(
                    festival = f,
                    daysUntil = days,
                    productCount = items.size,
                    targetTotal = items.sumOf { it.targetPrice ?: it.currentPrice ?: 0.0 },
                    hasEnded = ended,
                )
            }.filter { !it.hasEnded || it.productCount > 0 }
                .sortedBy { it.daysUntil }
                .take(3)

            val recent = products.sortedByDescending { it.createdAt }.take(5)

            HomeUiState(
                statusCounts = statusCounts,
                totalCount = products.size,
                upcomingFestivals = festivals,
                recentProducts = recent,
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())
}
