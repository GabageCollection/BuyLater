package com.buylater.ui.lists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buylater.core.notification.ExactReminderPlanner
import com.buylater.core.util.AppClock
import com.buylater.core.util.formatEventPrice
import com.buylater.domain.model.DEFAULT_LIST_ID
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductAction
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.PurchaseIntent
import com.buylater.domain.model.ShoppingFestival
import com.buylater.domain.model.ShoppingList
import com.buylater.domain.model.TrackSummary
import com.buylater.domain.model.isActive
import com.buylater.domain.model.partitionDecisionDue
import com.buylater.domain.model.partitionDecisionDueWith
import com.buylater.domain.model.summarizeTrack
import com.buylater.domain.model.withEffectiveStatus
import com.buylater.domain.repository.FestivalRepository
import com.buylater.domain.repository.ProductRepository
import com.buylater.domain.repository.ShoppingListRepository
import com.buylater.domain.usecase.ExecuteProductActionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject

data class UpcomingFestival(
    val festival: ShoppingFestival,
    val daysUntil: Long,
    val waitingCount: Int,
    val plannedAmount: Double,
    val unknownPriceCount: Int = 0,
)

/** 一键勾选刚需买下后的一次性轻提示事件（支持撤销） */
data class QuickBoughtEvent(
    val originalProduct: Product,
    val message: String,
)

data class ListsUiState(
    val selectedIntent: PurchaseIntent = PurchaseIntent.NEED,
    val selectedListId: String? = null,
    val activeFestivalFilterId: String? = null,
    val isSearchOpen: Boolean = false,
    val searchQuery: String = "",

    val lists: List<ShoppingList> = emptyList(),
    val listNameById: Map<String, String> = emptyMap(),
    val listProductCounts: Map<String, Int> = emptyMap(),
    val festivals: List<ShoppingFestival> = emptyList(),

    val needSummary: TrackSummary = TrackSummary(),
    val wantSummary: TrackSummary = TrackSummary(),
    val needProducts: List<Product> = emptyList(),
    val wantDecisionProducts: List<Product> = emptyList(),
    val wantWaitingProducts: List<Product> = emptyList(),

    // 兼容字段（便于单测与概览计数）
    val activeProductCount: Int = 0,
    val decisionCount: Int = 0,
    val decisionProducts: List<Product> = emptyList(),
    val waitingProducts: List<Product> = emptyList(),
    val recentProducts: List<Product> = emptyList(),
    val upcomingFestival: UpcomingFestival? = null,
    val isLoading: Boolean = true,
    val waitingCount: Int = 0,
    val historyCount: Int = 0,
    val now: Instant = Instant.now(),
    val busyProductIds: Set<String> = emptySet(),
    val actionError: String? = null,
)

internal fun buildListsUiState(
    lists: List<ShoppingList>,
    products: List<Product>,
    festivals: List<ShoppingFestival>,
    now: Instant = Instant.now(),
    selectedIntent: PurchaseIntent = PurchaseIntent.NEED,
    selectedListId: String? = null,
    activeFestivalFilterId: String? = null,
    isSearchOpen: Boolean = false,
    searchQuery: String = "",
): ListsUiState {
    val today = now.atZone(ZoneId.systemDefault()).toLocalDate()
    val effective = products.withEffectiveStatus(now, festivals)
    val active = effective.filter { it.isActive() }
    val counts = countProductsByList(lists, active)
    val listNames = lists.associate { it.id to it.name }

    val validListId = selectedListId?.takeIf { id -> lists.any { it.id == id } }
    val validFestivalId = activeFestivalFilterId?.takeIf { id -> festivals.any { it.id == id } }

    val query = searchQuery.trim().lowercase()
    fun matchesFilters(p: Product): Boolean {
        if (validListId != null && validListId !in p.listIds) return false
        if (query.isNotEmpty()) {
            val hay = listOfNotNull(p.title, p.reason, p.note, p.platform, p.seriesName).joinToString(" ").lowercase()
            if (query !in hay) return false
        }
        return true
    }

    val allNeedActive = active.filter { it.intent == PurchaseIntent.NEED }
    val allWantActive = active.filter { it.intent == PurchaseIntent.WANT }
    val selectedList = validListId?.let { id -> lists.find { it.id == id } }

    val filteredNeedBase = allNeedActive.filter(::matchesFilters)
    val filteredNeed = if (selectedList != null) {
        selectedList.sortRule.sort(filteredNeedBase)
    } else {
        filteredNeedBase.sortedWith(
            compareByDescending<Product> { it.priority.stars }
                .thenByDescending { it.createdAt }
        )
    }
    val filteredWantBase = allWantActive.filter(::matchesFilters).let { list ->
        if (validFestivalId != null) list.filter { it.festivalId == validFestivalId } else list
    }
    val wantPartition = if (selectedList != null) {
        partitionDecisionDueWith(
            products = filteredWantBase,
            order = { selectedList.sortRule.sort(it) },
            now = now,
            festivals = festivals,
        )
    } else {
        partitionDecisionDue(filteredWantBase, now, festivals)
    }

    val next = festivals.mapNotNull { festival ->
        val date = runCatching { LocalDate.parse(festival.date) }.getOrNull() ?: return@mapNotNull null
        if (date.isBefore(today)) null else festival to ChronoUnit.DAYS.between(today, date)
    }.minByOrNull { it.second }
    val upcoming = next?.let { (festival, days) ->
        val waiting = allWantActive.filter { it.festivalId == festival.id }
        UpcomingFestival(
            festival = festival,
            daysUntil = days,
            waitingCount = waiting.size,
            plannedAmount = waiting.sumOf { it.plannedPrice ?: 0.0 },
            unknownPriceCount = waiting.count { it.plannedPrice == null },
        )
    }

    val visibleLists = lists.filterNot { it.id == DEFAULT_LIST_ID && counts.getValue(it.id) == 0 }
    return ListsUiState(
        selectedIntent = selectedIntent,
        selectedListId = validListId,
        activeFestivalFilterId = validFestivalId,
        isSearchOpen = isSearchOpen,
        searchQuery = searchQuery,
        lists = visibleLists,
        listNameById = listNames,
        listProductCounts = counts,
        festivals = festivals,
        needSummary = summarizeTrack(allNeedActive),
        wantSummary = summarizeTrack(allWantActive),
        needProducts = filteredNeed,
        wantDecisionProducts = wantPartition.decision,
        wantWaitingProducts = wantPartition.rest,
        activeProductCount = active.size,
        decisionCount = wantPartition.decision.size,
        decisionProducts = wantPartition.decision,
        waitingProducts = wantPartition.rest,
        waitingCount = wantPartition.rest.size,
        historyCount = effective.count { !it.isActive() },
        now = now,
        upcomingFestival = upcoming,
        isLoading = false,
    )
}

private fun countProductsByList(lists: List<ShoppingList>, products: List<Product>): Map<String, Int> {
    val counts = lists.associateTo(linkedMapOf()) { it.id to 0 }
    for (product in products) {
        for (listId in product.listIds.toSet()) {
            val count = counts[listId] ?: continue
            counts[listId] = count + 1
        }
    }
    return counts
}

@HiltViewModel
class ListsViewModel @Inject constructor(
    private val shoppingListRepository: ShoppingListRepository,
    private val productRepository: ProductRepository,
    private val festivalRepository: FestivalRepository,
    private val executeProductActionUseCase: ExecuteProductActionUseCase,
    private val exactReminderPlanner: ExactReminderPlanner,
    private val clock: AppClock = AppClock(),
) : ViewModel() {

    private data class FilterControls(
        val intent: PurchaseIntent = PurchaseIntent.NEED,
        val listId: String? = null,
        val festivalId: String? = null,
        val isSearchOpen: Boolean = false,
        val searchQuery: String = "",
    )

    private val controls = MutableStateFlow(FilterControls())
    private val _uiState = MutableStateFlow(ListsUiState())
    val uiState: StateFlow<ListsUiState> = _uiState.asStateFlow()

    private val _quickBoughtEvents = MutableSharedFlow<QuickBoughtEvent>(extraBufferCapacity = 1)
    val quickBoughtEvents: SharedFlow<QuickBoughtEvent> = _quickBoughtEvents.asSharedFlow()

    /** 决策卡操作后的轻量正向反馈（如放弃冲动后的省钱提示） */
    private val _decisionFeedbackEvents = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val decisionFeedbackEvents: SharedFlow<String> = _decisionFeedbackEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            combine(
                shoppingListRepository.getAllLists(),
                productRepository.getAllProducts(),
                festivalRepository.loadPresetFestivalsFlow(),
                clock.now,
                controls,
            ) { lists, products, festivals, now, ctrl ->
                buildListsUiState(
                    lists = lists,
                    products = products,
                    festivals = festivals,
                    now = now,
                    selectedIntent = ctrl.intent,
                    selectedListId = ctrl.listId,
                    activeFestivalFilterId = ctrl.festivalId,
                    isSearchOpen = ctrl.isSearchOpen,
                    searchQuery = ctrl.searchQuery,
                ).copy(
                    busyProductIds = _uiState.value.busyProductIds,
                    actionError = _uiState.value.actionError,
                )
            }.collect { _uiState.value = it }
        }
    }

    fun selectIntent(intent: PurchaseIntent) {
        controls.update { it.copy(intent = intent, festivalId = if (intent == PurchaseIntent.NEED) null else it.festivalId) }
    }

    fun selectListFilter(listId: String?) {
        controls.update { current ->
            current.copy(listId = if (current.listId == listId) null else listId)
        }
    }

    fun toggleFestivalFilter(festivalId: String) {
        controls.update { current ->
            current.copy(
                intent = PurchaseIntent.WANT,
                festivalId = if (current.festivalId == festivalId) null else festivalId,
            )
        }
    }

    fun toggleSearch() {
        controls.update { current ->
            val nextOpen = !current.isSearchOpen
            current.copy(isSearchOpen = nextOpen, searchQuery = if (nextOpen) current.searchQuery else "")
        }
    }

    fun onSearchQueryChange(query: String) {
        controls.update { it.copy(searchQuery = query) }
    }

    /** 「需要买」轨道一键勾选买下，支持通过 Snackbar 撤销。 */
    fun quickMarkBought(product: Product) {
        if (product.id in _uiState.value.busyProductIds) return
        _uiState.update { it.copy(busyProductIds = it.busyProductIds + product.id, actionError = null) }
        viewModelScope.launch {
            try {
                val updated = executeProductActionUseCase(
                    product = product,
                    action = ProductAction.MarkAsBought,
                    actualPrice = product.plannedPrice,
                )
                productRepository.saveProductWithLists(updated)
                exactReminderPlanner.planFor(updated)
                _quickBoughtEvents.tryEmit(
                    QuickBoughtEvent(originalProduct = product, message = "已买下「${product.title}」")
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(actionError = "操作未完成，请重试") }
            } finally {
                _uiState.update { it.copy(busyProductIds = it.busyProductIds - product.id) }
            }
        }
    }

    /** 撤销刚刚的一键买下，还原商品原状。 */
    fun undoQuickBought(originalProduct: Product) {
        if (originalProduct.id in _uiState.value.busyProductIds) return
        _uiState.update { it.copy(busyProductIds = it.busyProductIds + originalProduct.id, actionError = null) }
        viewModelScope.launch {
            try {
                productRepository.saveProductWithLists(originalProduct.copy(updatedAt = Instant.now()))
                exactReminderPlanner.planFor(originalProduct)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(actionError = "撤销失败，可在记录页重新加入") }
            } finally {
                _uiState.update { it.copy(busyProductIds = it.busyProductIds - originalProduct.id) }
            }
        }
    }

    fun decide(
        product: Product,
        action: ProductAction,
        actualPrice: Double? = null,
        abandonReason: String? = null,
    ) {
        if (action !in listOf(ProductAction.CoolAgain, ProductAction.MarkAsBought, ProductAction.Abandon)) return
        if (product.id in _uiState.value.busyProductIds) return
        val allowed = _uiState.value.wantDecisionProducts.any { it.id == product.id } ||
            _uiState.value.needProducts.any { it.id == product.id }
        if (!allowed) return
        _uiState.update { it.copy(busyProductIds = it.busyProductIds + product.id, actionError = null) }
        viewModelScope.launch {
            try {
                val updated = executeProductActionUseCase(
                    product = product,
                    action = action,
                    actualPrice = actualPrice,
                    abandonReason = abandonReason,
                )
                productRepository.saveProductWithLists(updated)
                exactReminderPlanner.planFor(updated)
                val feedback = when (action) {
                    ProductAction.Abandon -> {
                        val saved = product.plannedPrice
                        if (saved != null) {
                            "已放弃「${product.title}」，理性省下 ¥${formatEventPrice(saved)}"
                        } else {
                            "已放弃「${product.title}」，已记入理性复盘"
                        }
                    }
                    ProductAction.CoolAgain -> "「${product.title}」已再冷静 7 天"
                    ProductAction.MarkAsBought -> {
                        val paid = actualPrice ?: product.plannedPrice
                        if (paid != null) {
                            "已买下「${product.title}」，实付 ¥${formatEventPrice(paid)}"
                        } else {
                            "已买下「${product.title}」"
                        }
                    }
                    else -> null
                }
                feedback?.let { _decisionFeedbackEvents.tryEmit(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(actionError = "操作未完成，请重试") }
            } finally {
                _uiState.update { it.copy(busyProductIds = it.busyProductIds - product.id) }
            }
        }
    }
}
