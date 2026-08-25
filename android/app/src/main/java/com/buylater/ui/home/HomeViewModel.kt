package com.buylater.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buylater.domain.repository.FestivalRepository
import com.buylater.domain.repository.ProductRepository
import com.buylater.domain.repository.ShoppingListRepository
import com.buylater.domain.model.Priority
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductAction
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.getHomeSections
import com.buylater.domain.usecase.ExecuteProductActionUseCase
import com.buylater.ui.festival.ReviewStats
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.UUID
import javax.inject.Inject

/**
 * 首页 UI 状态：决策入口与仪表盘
 */
data class HomeUiState(
    val quickInput: String = "",
    val headerTitle: String = "",
    val thisWeekReview: List<Product> = emptyList(),
    val thisWeekDecision: List<Product> = emptyList(),
    val inCooling: List<Product> = emptyList(),
    val upcomingFestivals: List<com.buylater.domain.model.FestivalSummary> = emptyList(),
    val reviewStats: ReviewStats = ReviewStats(),
    val recent: List<Product> = emptyList(),
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val productRepository: ProductRepository,
    private val shoppingListRepository: ShoppingListRepository,
    private val festivalRepository: FestivalRepository,
    private val executeProductActionUseCase: ExecuteProductActionUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                productRepository.getAllProducts(),
                festivalRepository.loadPresetFestivalsFlow(),
            ) { products, festivals ->
                val sections = getHomeSections(products, festivals)
                val bought = products.filter { it.status == ProductStatus.BOUGHT }
                val abandoned = products.filter { it.status == ProductStatus.ABANDONED }

                HomeUiState(
                    isLoading = false,
                    quickInput = _uiState.value.quickInput,
                    headerTitle = sections.headerTitle,
                    thisWeekReview = sections.thisWeekReview,
                    thisWeekDecision = sections.thisWeekDecision,
                    inCooling = sections.inCooling,
                    upcomingFestivals = sections.upcomingFestivals,
                    reviewStats = ReviewStats(
                        purchasedCount = bought.size,
                        purchasedTotal = bought.sumOf { it.purchasedPrice ?: it.currentPrice ?: 0.0 },
                        abandonedCount = abandoned.size,
                        abandonedTotalSaved = abandoned.sumOf { it.currentPrice ?: 0.0 },
                        priceReachedCount = products.count { it.isPriceReached },
                        coolingAbandonedCount = abandoned.count { it.coolingStartAt != null },
                    ),
                    recent = sections.recent,
                    isSaving = _uiState.value.isSaving,
                )
            }.collect { state -> _uiState.value = state }
        }
    }

    /** 更新快速输入框内容 */
    fun onQuickInputChange(value: String) {
        _uiState.update { it.copy(quickInput = value) }
    }

    /**
     * 快速记录一个想法：只填名称，其余使用默认值。
     * 快速创建的商品默认进入"已记录"状态，并关联到默认清单。
     */
    fun quickRecord() {
        if (_uiState.value.isSaving) return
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
                status = ProductStatus.CAPTURED,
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
            // 快速记录默认关联到默认清单
            shoppingListRepository.addProductToList(product.id, "default")
            _uiState.update {
                it.copy(
                    quickInput = "",
                    isSaving = false,
                )
            }
        }
    }

    /** 标记商品为已购买 */
    fun markAsBought(productId: String) {
        viewModelScope.launch {
            val product = productRepository.getProductById(productId).first() ?: return@launch
            productRepository.updateProduct(
                executeProductActionUseCase(product, ProductAction.MarkAsBought),
            )
        }
    }

    /** 标记商品为已放弃 */
    fun markAbandoned(productId: String) {
        viewModelScope.launch {
            val product = productRepository.getProductById(productId).first() ?: return@launch
            productRepository.updateProduct(
                executeProductActionUseCase(product, ProductAction.Abandon),
            )
        }
    }
}
