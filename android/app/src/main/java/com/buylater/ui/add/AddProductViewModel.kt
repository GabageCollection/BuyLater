package com.buylater.ui.add

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buylater.core.notification.ExactReminderPlanner
import com.buylater.core.util.ParsedShareProduct
import com.buylater.core.util.isValidProductLink
import com.buylater.core.util.parseReminderDate
import com.buylater.core.util.validatePriceInput
import com.buylater.domain.model.DEFAULT_LIST_ID
import com.buylater.domain.model.Priority
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.PurchaseIntent
import com.buylater.domain.model.ShoppingFestival
import com.buylater.domain.model.ShoppingList
import com.buylater.domain.model.computePersistentStatus
import com.buylater.domain.repository.FestivalRepository
import com.buylater.domain.repository.ProductRepository
import com.buylater.domain.repository.ShoppingListRepository
import com.buylater.domain.usecase.CreateListUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.UUID
import javax.inject.Inject

data class AddProductUiState(
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val saveError: String? = null,

    val intent: PurchaseIntent = PurchaseIntent.NEED,
    val initialIntent: PurchaseIntent = PurchaseIntent.NEED,

    val name: String = "",
    val reason: String = "",

    val targetPrice: String = "",
    val reminderDate: String = "",
    val targetPriceError: String? = null,

    val category: ProductCategory = ProductCategory.OTHER,
    val customCategory: String = "",
    val priority: Priority = Priority.OPTIONAL,
    val coolingDays: Int? = null,
    val initialCoolingDays: Int? = null,

    val platform: String = "",
    val url: String = "",
    val fromShare: Boolean = false,
    val selectedFestivalId: String? = null,
    val availableFestivals: List<ShoppingFestival> = emptyList(),

    val selectedListIds: List<String> = listOf(DEFAULT_LIST_ID),
    val initialSelectedListIds: List<String> = listOf(DEFAULT_LIST_ID),
    val availableLists: List<ShoppingList> = emptyList(),
    val isCreatingList: Boolean = false,
    val createListError: String? = null,
    val newListCreated: Boolean = false,
) {
    val urlError: String?
        get() = if (url.isBlank() || isValidProductLink(url)) null else "请填写完整的 http 或 https 商品链接"

    fun hasInput(): Boolean = name.isNotBlank() ||
        reason.isNotBlank() ||
        targetPrice.isNotBlank() ||
        reminderDate.isNotBlank() ||
        selectedFestivalId != null ||
        category != ProductCategory.OTHER ||
        customCategory.isNotBlank() ||
        priority != Priority.OPTIONAL ||
        intent != initialIntent ||
        coolingDays != initialCoolingDays ||
        platform.isNotBlank() ||
        url.isNotBlank() ||
        selectedListIds != initialSelectedListIds
}

@HiltViewModel
class AddProductViewModel @Inject constructor(
    private val productRepository: ProductRepository,
    private val shoppingListRepository: ShoppingListRepository,
    private val festivalRepository: FestivalRepository,
    private val createListUseCase: CreateListUseCase,
    private val exactReminderPlanner: ExactReminderPlanner,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddProductUiState())
    val uiState: StateFlow<AddProductUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            shoppingListRepository.getAllLists()
                .collect { lists -> _uiState.update { it.copy(availableLists = lists) } }
        }
        viewModelScope.launch {
            festivalRepository.loadPresetFestivalsFlow()
                .collect { festivals -> _uiState.update { it.copy(availableFestivals = festivals) } }
        }
    }

    fun onIntentChange(intent: PurchaseIntent) {
        if (_uiState.value.isSaving) return
        _uiState.update { state ->
            val nextCooling = when (intent) {
                PurchaseIntent.NEED -> null
                PurchaseIntent.WANT -> state.coolingDays ?: DEFAULT_WANT_COOLING_DAYS
            }
            state.copy(
                intent = intent,
                coolingDays = nextCooling,
                selectedFestivalId = if (intent == PurchaseIntent.NEED) null else state.selectedFestivalId,
            )
        }
    }

    fun setInitialIntent(intent: PurchaseIntent) {
        _uiState.update { state ->
            if (state.fromShare || state.hasInput()) return@update state
            val defaultCooling = if (intent == PurchaseIntent.WANT) DEFAULT_WANT_COOLING_DAYS else null
            state.copy(
                intent = intent,
                initialIntent = intent,
                coolingDays = defaultCooling,
                initialCoolingDays = defaultCooling,
            )
        }
    }

    fun onNameChange(name: String) { if (_uiState.value.isSaving) return; _uiState.update { it.copy(name = name) } }
    fun onReasonChange(reason: String) { if (_uiState.value.isSaving) return; _uiState.update { it.copy(reason = reason) } }

    fun onTargetPriceChange(price: String) {
        if (_uiState.value.isSaving) return
        val validated = validatePriceInput(price)
        _uiState.update {
            it.copy(
                targetPrice = validated ?: price,
                targetPriceError = if (validated == null && price.isNotBlank()) "只能输入数字，最多两位小数" else null,
            )
        }
    }

    fun onReminderDateChange(reminderDate: String) { if (_uiState.value.isSaving) return; _uiState.update { it.copy(reminderDate = reminderDate) } }

    fun createList(name: String) {
        if (name.isBlank() || _uiState.value.isCreatingList) return
        viewModelScope.launch {
            _uiState.update { it.copy(isCreatingList = true, createListError = null, newListCreated = false) }
            try {
                val list = createListUseCase(name)
                _uiState.update {
                    it.copy(
                        isCreatingList = false,
                        newListCreated = true,
                        selectedListIds = listOf(list.id),
                    )
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e("AddProductViewModel", "创建清单失败", e)
                _uiState.update { it.copy(isCreatingList = false, createListError = "创建失败，请重试") }
            }
        }
    }

    fun onCategoryChange(category: ProductCategory) { if (_uiState.value.isSaving) return; _uiState.update { it.copy(category = category, customCategory = "") } }
    fun onCustomCategory(name: String) { if (_uiState.value.isSaving) return; _uiState.update { it.copy(customCategory = name) } }
    fun onPriorityChange(priority: Priority) { if (_uiState.value.isSaving) return; _uiState.update { it.copy(priority = priority) } }
    fun onCoolingDaysChange(days: Int?) { if (_uiState.value.isSaving) return; _uiState.update { it.copy(coolingDays = days) } }
    fun onFestivalChange(festivalId: String?) { if (_uiState.value.isSaving) return; _uiState.update { it.copy(selectedFestivalId = festivalId) } }
    fun onPlatformChange(platform: String) { if (_uiState.value.isSaving) return; _uiState.update { it.copy(platform = platform) } }
    fun onUrlChange(url: String) { if (_uiState.value.isSaving) return; _uiState.update { it.copy(url = url) } }

    /** 从系统分享预填商品草稿，默认归入「再想想」并开启 7 天冷静期。 */
    fun prefillFromShare(parsed: ParsedShareProduct) {
        if (_uiState.value.isSaving) return
        _uiState.update { state ->
            AddProductUiState(
                intent = PurchaseIntent.WANT,
                initialIntent = PurchaseIntent.WANT,
                name = parsed.title,
                platform = parsed.platform.orEmpty(),
                url = parsed.url.orEmpty(),
                coolingDays = DEFAULT_WANT_COOLING_DAYS,
                initialCoolingDays = DEFAULT_WANT_COOLING_DAYS,
                fromShare = true,
                availableLists = state.availableLists,
                availableFestivals = state.availableFestivals,
                selectedListIds = state.selectedListIds,
                initialSelectedListIds = state.initialSelectedListIds,
            )
        }
    }

    fun selectList(listId: String) {
        if (_uiState.value.isSaving) return
        _uiState.update { it.copy(selectedListIds = listOf(listId)) }
    }

    fun setDefaultListId(listId: String) {
        _uiState.update { state ->
            state.copy(
                selectedListIds = listOf(listId),
                initialSelectedListIds = listOf(listId),
            )
        }
    }

    fun clearCreateListResult() { _uiState.update { it.copy(newListCreated = false, createListError = null) } }

    fun save() {
        if (_uiState.value.isSaving || _uiState.value.isCreatingList) return
        val state = _uiState.value
        if (state.name.isBlank()) return
        if (state.targetPriceError != null || state.urlError != null) return
        saveProduct(state)
    }

    private fun saveProduct(state: AddProductUiState) {
        _uiState.update { it.copy(isSaving = true, saveError = null) }
        viewModelScope.launch {
            try {
                saveProductInternal(state)
                _uiState.update { it.copy(isSaving = false, saved = true) }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e("AddProductViewModel", "保存商品失败", e)
                _uiState.update { it.copy(isSaving = false, saveError = "保存失败，请重试") }
            }
        }
    }

    private suspend fun saveProductInternal(state: AddProductUiState) {
        val now = Instant.now()
        val reminderDateInstant = state.reminderDate.takeIf { it.isNotBlank() }?.let { parseReminderDate(it) }
        val priceValue = state.targetPrice.toDoubleOrNull()
        val isNeed = state.intent == PurchaseIntent.NEED

        val effectiveCooling = if (isNeed) null else state.coolingDays?.takeIf { it > 0 }
        val coolingStartAt = effectiveCooling?.let { now }
        val coolingEndAt = effectiveCooling?.let { now.plusSeconds(it * 24L * 60L * 60L) }

        val categoryId = state.customCategory.takeIf { it.isNotBlank() }?.let { "custom_${it.trim()}" }
            ?: state.category.id

        val effectiveFestivalId = if (isNeed) null else state.selectedFestivalId
        val effectiveFestivalDate = effectiveFestivalId?.let { id ->
            state.availableFestivals.find { it.id == id }?.date
        }

        val product = Product(
            id = UUID.randomUUID().toString(),
            title = state.name.trim(),
            intent = state.intent,
            reason = state.reason.trim().ifEmpty { null },
            categoryId = categoryId,
            priority = state.priority,
            // 「需要买」填的价格是预估售价（currentPrice）；「再想想」填的是心理目标价（targetPrice）
            currentPrice = if (isNeed) priceValue else null,
            targetPrice = if (isNeed) null else priceValue,
            platform = state.platform.trim().ifEmpty { null },
            url = state.url.trim().ifEmpty { null },
            festivalId = effectiveFestivalId,
            festivalDate = effectiveFestivalDate,
            reminderDate = reminderDateInstant,
            coolingStartAt = coolingStartAt,
            coolingEndAt = coolingEndAt,
            listIds = state.selectedListIds,
            createdAt = now,
            updatedAt = now,
        )

        val finalStatus = computePersistentStatus(product, now, state.availableFestivals)
        val finalProduct = if (finalStatus != product.status) product.copy(status = finalStatus) else product

        productRepository.saveProductWithLists(finalProduct)
        exactReminderPlanner.planFor(finalProduct)
    }

    fun reset() {
        _uiState.update { state ->
            AddProductUiState(
                availableLists = state.availableLists,
                availableFestivals = state.availableFestivals,
            )
        }
    }

    private companion object {
        const val DEFAULT_WANT_COOLING_DAYS = 7
    }
}
