package com.buylater.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buylater.data.local.FestivalDateStore
import com.buylater.data.repository.ProductRepository
import com.buylater.data.repository.toDomain
import com.buylater.data.repository.toEntity
import com.buylater.domain.model.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject

data class HomeUiState(
    val statusCounts: Map<ProductStatus, Int> = emptyMap(),
    val totalCount: Int = 0,
    val upcomingFestivals: List<FestivalSummary> = emptyList(),
    val recentProducts: List<Product> = emptyList(),
    val todayFocus: List<TodayFocusItem> = emptyList(),
    val overviewStats: OverviewStats = OverviewStats(),
    val priceReachedProducts: List<Product> = emptyList(),
    val coolingEndingProducts: List<Product> = emptyList(),
)

data class OverviewStats(
    val wantCount: Int = 0,
    val mustBuyCount: Int = 0,
    val coolingCount: Int = 0,
    val priceReachedCount: Int = 0,
)

data class FestivalSummary(
    val festival: ShoppingFestival,
    val daysUntil: Int,
    val productCount: Int,
    val targetTotal: Double,
    val hasEnded: Boolean,
)

/**
 * 今日关注项：需要用户关注的商品
 */
data class TodayFocusItem(
    val product: Product,
    val reason: FocusReason,
    val detail: String,
)

enum class FocusReason(val emoji: String, val label: String) {
    FESTIVAL_SOON("🎉", "购物节临近"),
    COOLING_ENDING("🧊", "冷静期即将结束"),
    PRICE_CLOSE("📉", "接近目标价"),
    NEED_DECISION("⏰", "需要重新决策"),
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val productRepository: ProductRepository,
    festivalDateStore: FestivalDateStore,
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = productRepository
        .getAllProducts()
        .map { entities ->
            val products = entities.map { it.toDomain() }
            val statusCounts = ProductStatus.entries.associateWith { status ->
                products.count { it.status == status }
            }

            val now = LocalDate.now()
            val festivals = loadPresetFestivals(festivalDateStore).map { f ->
                val items = products.filter { it.festivalId == f.id }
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

            val recent = products.sortedByDescending { it.createdAt }.take(3)

            // 计算今日关注
            val todayFocus = buildTodayFocus(products, festivals)

            // 计算概览统计
            val overviewStats = OverviewStats(
                wantCount = products.count { it.status == ProductStatus.WANT },
                mustBuyCount = products.count { it.priority == Priority.MUST_BUY && it.status == ProductStatus.WANT },
                coolingCount = products.count { it.status == ProductStatus.COOLING },
                priceReachedCount = products.count { it.isPriceReached && it.status == ProductStatus.WANT },
            )

            // 已达到目标价的商品
            val priceReachedProducts = products
                .filter { it.isPriceReached && it.status == ProductStatus.WANT }
                .take(3)

            // 冷静期即将结束的商品（3天内）
            val nowInstant = Instant.now()
            val coolingEndingProducts = products
                .filter { product ->
                    val coolingEnd = product.coolingEndAt
                    if (coolingEnd == null) return@filter false
                    val remainingSeconds = coolingEnd.epochSecond - nowInstant.epochSecond
                    val remainingDays = remainingSeconds / (24 * 60 * 60)
                    remainingSeconds > 0 && remainingDays <= 3
                }
                .take(3)

            HomeUiState(
                statusCounts = statusCounts,
                totalCount = products.size,
                upcomingFestivals = festivals,
                recentProducts = recent,
                todayFocus = todayFocus,
                overviewStats = overviewStats,
                priceReachedProducts = priceReachedProducts,
                coolingEndingProducts = coolingEndingProducts,
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

    /**
     * 快速决策：从首页直接标记商品状态
     */
    fun quickDecision(productId: String, newStatus: ProductStatus) {
        viewModelScope.launch {
            val product = productRepository.getProductById(productId).first()?.toDomain() ?: return@launch
            val now = Instant.now()
            val updated = when (newStatus) {
                ProductStatus.PURCHASED -> product.copy(
                    status = ProductStatus.PURCHASED,
                    purchasedAt = now,
                    purchasedPrice = product.currentPrice,
                    updatedAt = now,
                )
                ProductStatus.ABANDONED -> product.copy(
                    status = ProductStatus.ABANDONED,
                    updatedAt = now,
                )
                ProductStatus.COOLING -> product.copy(
                    status = ProductStatus.COOLING,
                    coolingStartAt = now,
                    coolingEndAt = now.plusSeconds(7 * 24 * 60 * 60), // 7天
                    updatedAt = now,
                )
                else -> product // 其他状态不处理
            }
            productRepository.updateProduct(updated.toEntity())
        }
    }

    /**
     * 构建今日关注列表
     */
    private fun buildTodayFocus(
        products: List<Product>,
        festivals: List<FestivalSummary>,
    ): List<TodayFocusItem> {
        val items = mutableListOf<TodayFocusItem>()
        val today = LocalDate.now()
        val now = Instant.now()

        for (product in products) {
            // 跳过已购买/已放弃的商品
            if (product.status in listOf(ProductStatus.PURCHASED, ProductStatus.ABANDONED)) continue

            // 1. 购物节临近（7天内）
            val festivalId = product.festivalId
            if (festivalId != null) {
                val festivalSummary = festivals.find { it.festival.id == festivalId }
                if (festivalSummary != null && festivalSummary.daysUntil in 0..7 && festivalSummary.daysUntil > 0) {
                    items.add(
                        TodayFocusItem(
                            product = product,
                            reason = FocusReason.FESTIVAL_SOON,
                            detail = "${festivalSummary.festival.name} 还有 ${festivalSummary.daysUntil} 天",
                        )
                    )
                    continue
                }
            }

            // 2. 冷静期即将结束（3天内）
            val coolingEnd = product.coolingEndAt
            if (coolingEnd != null) {
                val remainingSeconds = coolingEnd.epochSecond - now.epochSecond
                val remainingDays = remainingSeconds / (24 * 60 * 60)
                val remainingHours = (remainingSeconds % (24 * 60 * 60)) / (60 * 60)

                if (remainingSeconds > 0 && remainingDays <= 3) {
                    val detail = if (remainingDays == 0L) {
                        "今天结束"
                    } else {
                        "还剩${remainingDays}天${remainingHours}小时"
                    }
                    items.add(
                        TodayFocusItem(
                            product = product,
                            reason = FocusReason.COOLING_ENDING,
                            detail = detail,
                        )
                    )
                    continue
                }
            }

            // 3. 接近目标价（当前价 <= 目标价 * 1.2）
            if (product.currentPrice != null && product.targetPrice != null && product.currentPrice <= product.targetPrice * 1.2 && product.currentPrice > product.targetPrice) {
                val gap = product.currentPrice - product.targetPrice
                val percent = ((gap / product.currentPrice) * 100).toInt()
                items.add(
                    TodayFocusItem(
                        product = product,
                        reason = FocusReason.PRICE_CLOSE,
                        detail = "还差¥${String.format("%.0f", gap)}（${percent}%）",
                    )
                )
                continue
            }

            // 4. 提醒日期临近（7天内）
            if (product.reminderDate != null) {
                val reminderDate = product.reminderDate.atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                val daysUntil = ChronoUnit.DAYS.between(today, reminderDate)
                if (daysUntil in 0..7) {
                    items.add(
                        TodayFocusItem(
                            product = product,
                            reason = FocusReason.NEED_DECISION,
                            detail = if (daysUntil == 0L) "今天到期" else "还有${daysUntil}天",
                        )
                    )
                }
            }
        }

        return items.take(5)
    }
}
