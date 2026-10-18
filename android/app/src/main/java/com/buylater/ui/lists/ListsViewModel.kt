package com.buylater.ui.lists

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buylater.core.notification.ExactReminderPlanner
import com.buylater.domain.model.DEFAULT_LIST_ID
import com.buylater.domain.model.ListSortRule
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductAction
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.ShoppingFestival
import com.buylater.domain.model.ShoppingList
import com.buylater.domain.model.isActive
import com.buylater.domain.model.partitionDecisionDue
import com.buylater.domain.model.withEffectiveStatus
import com.buylater.domain.repository.FestivalRepository
import com.buylater.domain.repository.ProductRepository
import com.buylater.domain.repository.ShoppingListRepository
import com.buylater.domain.usecase.CreateListUseCase
import com.buylater.domain.usecase.ExecuteProductActionUseCase
import com.buylater.domain.usecase.SaveProductUseCase
import com.buylater.core.util.AppClock
import com.buylater.domain.model.isWaiting
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class UpcomingFestival(
    val festival: ShoppingFestival,
    val daysUntil: Long,
    val waitingCount: Int,
    val plannedAmount: Double,
    val unknownPriceCount: Int = 0,
)

data class ListsUiState(
    val lists: List<ShoppingList> = emptyList(),
    val listProductCounts: Map<String, Int> = emptyMap(),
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
): ListsUiState {
    val today = now.atZone(ZoneId.systemDefault()).toLocalDate()
    // 与详情页、商品页保持同一口径：先把状态换算成"当前有效状态"，再过滤活跃商品，
    // 否则条件刚达成、后台刷新还没跑时首页会显示过期的"等待中"。
    val effective = products.withEffectiveStatus(now, festivals)
    val active = effective.filter { it.isActive() }
    val counts = countProductsByList(lists, active)
    val decision = partitionDecisionDue(active, now, festivals).decision
    val next = festivals.mapNotNull { festival ->
        val date = runCatching { LocalDate.parse(festival.date) }.getOrNull() ?: return@mapNotNull null
        if (date.isBefore(today)) null else festival to ChronoUnit.DAYS.between(today, date)
    }.minByOrNull { it.second }
    val upcoming = next?.let { (festival, days) ->
        val waiting = active.filter { it.festivalId == festival.id }
        UpcomingFestival(
            festival = festival,
            daysUntil = days,
            waitingCount = waiting.size,
            plannedAmount = waiting.sumOf { it.plannedPrice ?: 0.0 },
            unknownPriceCount = waiting.count { it.plannedPrice == null },
        )
    }
    val waiting = active.filter { it.isWaiting() }
    val previewIds = (decision.take(3) + waiting.take(3)).map { it.id }.toSet()
    return ListsUiState(
        lists = lists.filterNot { it.id == DEFAULT_LIST_ID && counts.getValue(it.id) == 0 },
        listProductCounts = counts,
        activeProductCount = active.size,
        decisionCount = decision.size,
        decisionProducts = decision.take(3),
        waitingProducts = waiting.take(3),
        waitingCount = waiting.size,
        historyCount = effective.count { !it.isActive() },
        now = now,
        recentProducts = active.filterNot { it.id in previewIds }.sortedByDescending { it.createdAt }.take(3),
        upcomingFestival = upcoming,
        isLoading = false,
    )
}

private fun countProductsByList(lists: List<ShoppingList>, products: List<Product>): Map<String, Int> {
    val counts = lists.associateTo(linkedMapOf()) { it.id to 0 }
    for (product in products) {
        // 同一商品的重复清单 ID 只计一次，与原来的 contains 计数一致。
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
    private val createListUseCase: CreateListUseCase,
    private val executeProductActionUseCase: ExecuteProductActionUseCase,
    private val saveProductUseCase: SaveProductUseCase,
    private val exactReminderPlanner: ExactReminderPlanner,
    private val clock: AppClock = AppClock(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(ListsUiState())
    val uiState: StateFlow<ListsUiState> = _uiState.asStateFlow()

    private val _listSaveState = MutableStateFlow(ListSaveState())
    val listSaveState: StateFlow<ListSaveState> = _listSaveState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                shoppingListRepository.getAllLists(),
                productRepository.getAllProducts(),
                festivalRepository.loadPresetFestivalsFlow(),
                clock.now,
            ) { lists, products, festivals, now ->
                buildListsUiState(lists, products, festivals, now).copy(
                    busyProductIds = _uiState.value.busyProductIds, actionError = _uiState.value.actionError)
            }.collect { _uiState.value = it }
        }
    }

    fun decide(product: Product, action: ProductAction, actualPrice: Double? = null) {
        if (action !in listOf(ProductAction.CoolAgain, ProductAction.MarkAsBought, ProductAction.Abandon)) return
        if (product.id in _uiState.value.busyProductIds) return
        if (_uiState.value.decisionProducts.none { it.id == product.id }) return
        _uiState.update { it.copy(busyProductIds = it.busyProductIds + product.id, actionError = null) }
        viewModelScope.launch {
            try {
                val updated = executeProductActionUseCase(product, action, actualPrice = actualPrice)
                saveProductUseCase.update(updated)
                exactReminderPlanner.planFor(updated)
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                _uiState.update { it.copy(actionError = "操作未完成，请重试") }
            } finally {
                _uiState.update { it.copy(busyProductIds = it.busyProductIds - product.id) }
            }
        }
    }

    /**
     * 创建清单。写入失败不抛出（否则协程异常会让应用崩溃、或让弹窗静默关闭而清单没建出来），
     * 而是把错误放进 [listSaveState] 由弹窗展示。
     */
    fun createList(name: String, colorHex: String, budgetCap: Double?, sortRuleId: String, description: String?) {
        if (_listSaveState.value.isSaving) return
        _listSaveState.value = ListSaveState(isSaving = true)
        viewModelScope.launch {
            _listSaveState.value = try {
                createListUseCase(
                    name = name,
                    colorHex = colorHex,
                    budgetCap = budgetCap,
                    sortRule = ListSortRule.fromId(sortRuleId),
                    description = description,
                )
                ListSaveState(saved = true)
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                Log.e(TAG, "创建清单失败", e)
                ListSaveState(error = ListSaveState.SAVE_ERROR)
            }
        }
    }

    /** 关闭新增清单弹窗时调用：清掉"保存中/已保存/失败"残留，避免下次打开直接触发关闭或显示旧错误 */
    fun resetListSaveState() {
        _listSaveState.value = ListSaveState()
    }

    private companion object {
        const val TAG = "ListsViewModel"
    }
}
