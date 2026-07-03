package com.buylater.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buylater.data.repository.FestivalRepository
import com.buylater.data.repository.ProductRepository
import com.buylater.domain.model.Priority
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.ShoppingFestival
import com.buylater.domain.model.UpcomingFestival
import com.buylater.domain.model.getDaysUntil
import com.buylater.domain.model.urgencyScore
import com.buylater.ui.festival.ReviewStats
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID
import javax.inject.Inject

private const val DAYS_IN_WEEK = 7

/**
 * 首页 UI 状态：决策入口与仪表盘
 */
data class HomeUiState(
    val quickInput: String = "",
    val recentUndecidedProducts: List<Product> = emptyList(),
    val thisWeekDecisions: List<Product> = emptyList(),
    val coolingProducts: List<Product> = emptyList(),
    val upcomingFestivals: List<UpcomingFestival> = emptyList(),
    val reviewStats: ReviewStats = ReviewStats(),
    val totalCount: Int = 0,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val productRepository: ProductRepository,
    private val festivalRepository: FestivalRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            productRepository.getAllProducts()
                .collect { products ->
                    val undecided = products
                        .filter { it.status != ProductStatus.PURCHASED && it.status != ProductStatus.ABANDONED }

                    _uiState.update {
                        it.copy(
                            recentUndecidedProducts = undecided.sortedByDescending { p -> p.updatedAt }.take(3),
                            thisWeekDecisions = buildThisWeekDecisions(undecided),
                            coolingProducts = buildCoolingProducts(undecided),
                            upcomingFestivals = buildUpcomingFestivals(undecided),
                            reviewStats = buildReviewStats(products),
                            totalCount = products.size,
                        )
                    }
                }
        }
    }

    /** 本周需要做出决策的商品：冷静期结束、提醒日期在 7 天内、或已达成目标价 */
    private fun buildThisWeekDecisions(products: List<Product>): List<Product> {
        val now = Instant.now()
        val weekRange = 0L..DAYS_IN_WEEK.toLong()
        return products
            .filter { product ->
                val coolingEndsThisWeek = product.coolingEndAt?.let {
                    ChronoUnit.DAYS.between(now, it) in weekRange
                } == true
                val reminderThisWeek = product.reminderDate?.let {
                    ChronoUnit.DAYS.between(now, it) in weekRange
                } == true
                coolingEndsThisWeek || reminderThisWeek || product.isPriceReached
            }
            .sortedByDescending { it.urgencyScore() }
    }

    /** 冷静期中的商品 */
    private fun buildCoolingProducts(products: List<Product>): List<Product> {
        val now = Instant.now()
        return products
            .filter { it.status == ProductStatus.COOLING || (it.coolingEndAt != null && it.coolingEndAt.isAfter(now)) }
            .sortedBy { it.coolingEndAt ?: Instant.MAX }
    }

    /** 7 天内有商品的购物节 */
    private fun buildUpcomingFestivals(products: List<Product>): List<UpcomingFestival> {
        return festivalRepository.loadPresetFestivals()
            .map { festival ->
                val daysUntil = getDaysUntil(festival.date)
                val festivalProducts = products.filter { it.festivalId == festival.id }
                UpcomingFestival(
                    festival = festival,
                    daysUntil = daysUntil,
                    productCount = festivalProducts.size,
                    currentTotal = festivalProducts.sumOf { it.currentPrice ?: 0.0 },
                    targetTotal = festivalProducts.sumOf { it.targetPrice ?: it.currentPrice ?: 0.0 },
                )
            }
            .filter { it.daysUntil <= DAYS_IN_WEEK && it.productCount > 0 }
            .sortedBy { it.daysUntil }
    }

    /** 决策复盘统计 */
    private fun buildReviewStats(products: List<Product>): ReviewStats {
        val purchased = products.filter { it.status == ProductStatus.PURCHASED }
        val abandoned = products.filter { it.status == ProductStatus.ABANDONED }
        return ReviewStats(
            purchasedCount = purchased.size,
            purchasedTotal = purchased.sumOf { it.purchasedPrice ?: it.currentPrice ?: 0.0 },
            abandonedCount = abandoned.size,
            abandonedTotalSaved = abandoned.sumOf { it.currentPrice ?: 0.0 },
            priceReachedCount = products.count { it.isPriceReached },
            coolingAbandonedCount = abandoned.count { it.coolingStartAt != null },
        )
    }

    /** 更新快速输入框内容 */
    fun onQuickInputChange(value: String) {
        _uiState.update { it.copy(quickInput = value, saved = false) }
    }

    /**
     * 快速记录一个想法：只填名称和 reason，其余使用默认值。
     * 快速创建的商品默认进入"想买"状态，并关联到默认清单。
     */
    fun quickRecord() {
        val title = _uiState.value.quickInput.trim()
        if (title.isBlank()) return

        _uiState.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            val now = Instant.now()
            val product = Product(
                id = UUID.randomUUID().toString(),
                title = title,
                reason = null,
                categoryId = "other",
                status = ProductStatus.WANT,
                priority = Priority.OPTIONAL,
                purchaseStrategy = emptyList(),
                tags = emptyList(),
                currentPrice = null,
                targetPrice = null,
                platform = null,
                url = null,
                festivalId = null,
                reminderDate = null,
                coolingStartAt = null,
                coolingEndAt = null,
                seriesName = null,
                budgetGroupId = null,
                listIds = listOf("default"),
                note = null,
                createdAt = now,
                updatedAt = now,
                purchasedAt = null,
                purchasedPrice = null,
                abandonedReason = null,
            )
            productRepository.insertProduct(product)
            _uiState.update {
                it.copy(
                    quickInput = "",
                    isSaving = false,
                    saved = true,
                )
            }
        }
    }

    /** 标记商品为已购买 */
    fun markPurchased(productId: String) {
        viewModelScope.launch {
            val product = productRepository.getProductById(productId).first() ?: return@launch
            val updated = product.copy(
                status = ProductStatus.PURCHASED,
                purchasedAt = Instant.now(),
                purchasedPrice = product.currentPrice,
                updatedAt = Instant.now(),
            )
            productRepository.updateProduct(updated)
        }
    }

    /** 标记商品为已放弃 */
    fun markAbandoned(productId: String) {
        viewModelScope.launch {
            val product = productRepository.getProductById(productId).first() ?: return@launch
            val updated = product.copy(
                status = ProductStatus.ABANDONED,
                updatedAt = Instant.now(),
            )
            productRepository.updateProduct(updated)
        }
    }
}
