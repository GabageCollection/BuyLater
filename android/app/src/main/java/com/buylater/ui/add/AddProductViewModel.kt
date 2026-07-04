package com.buylater.ui.add

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buylater.data.repository.ProductRepository
import com.buylater.domain.model.Priority
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.PurchaseStrategy
import com.buylater.domain.model.ShoppingList
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeParseException
import java.util.UUID
import javax.inject.Inject

/**
 * 添加商品步骤
 */
enum class AddProductStep {
    NAME,       // 步骤 1：商品名称
    REASON,     // 步骤 2：为什么想买
    CONDITION,  // 步骤 3：什么时候该买
    OPTIONS,    // 步骤 4（可选）：整理归类
}

/**
 * 步骤内可前进的最小有效内容
 */
private fun AddProductStep.minimumInput(state: AddProductUiState): String = when (this) {
    AddProductStep.NAME -> state.name.trim()
    AddProductStep.REASON -> state.reason.trim()
    AddProductStep.CONDITION -> "valid" // 条件步骤可选
    AddProductStep.OPTIONS -> "valid"   // 高级选项步骤全部可选
}

data class AddProductUiState(
    // 步骤状态
    val currentStep: AddProductStep = AddProductStep.NAME,
    val isSaving: Boolean = false,
    val saved: Boolean = false,

    // 步骤 1：名称
    val name: String = "",

    // 步骤 2：为什么想买
    val reason: String = "",

    // 步骤 3：购买条件
    val currentPrice: String = "",
    val targetPrice: String = "",
    val targetFestivalId: String? = null,
    val reminderDate: String = "",

    // 步骤 4：整理归类
    val category: ProductCategory = ProductCategory.OTHER,
    val customCategory: String = "",
    val priority: Priority = Priority.OPTIONAL,
    val coolingDays: Int? = 7,
    val tags: String = "",
    val seriesName: String = "",
    val selectedListIds: List<String> = listOf("default"),
    val availableLists: List<ShoppingList> = emptyList(),
)

@HiltViewModel
class AddProductViewModel @Inject constructor(
    private val productRepository: ProductRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddProductUiState())
    val uiState: StateFlow<AddProductUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            productRepository.getAllLists()
                .collect { lists -> _uiState.update { it.copy(availableLists = lists) } }
        }
    }

    // ---- 步骤 1：名称 ----
    fun onNameChange(name: String) { _uiState.update { it.copy(name = name) } }

    // ---- 步骤 2：为什么想买 ----
    fun onReasonChange(reason: String) { _uiState.update { it.copy(reason = reason) } }

    // ---- 步骤 3：购买条件 ----
    fun onCurrentPriceChange(price: String) { _uiState.update { it.copy(currentPrice = price) } }
    fun onTargetPriceChange(price: String) { _uiState.update { it.copy(targetPrice = price) } }
    fun onTargetFestivalChange(festivalId: String?) { _uiState.update { it.copy(targetFestivalId = festivalId) } }
    fun onReminderDateChange(reminderDate: String) { _uiState.update { it.copy(reminderDate = reminderDate) } }

    // ---- 步骤 4：整理归类 ----
    fun onCategoryChange(category: ProductCategory) { _uiState.update { it.copy(category = category, customCategory = "") } }
    fun onCustomCategory(name: String) { _uiState.update { it.copy(customCategory = name) } }
    fun onPriorityChange(priority: Priority) { _uiState.update { it.copy(priority = priority) } }
    fun onCoolingDaysChange(days: Int?) { _uiState.update { it.copy(coolingDays = days) } }
    fun onTagsChange(tags: String) { _uiState.update { it.copy(tags = tags) } }
    fun onSeriesNameChange(seriesName: String) { _uiState.update { it.copy(seriesName = seriesName) } }

    fun toggleListSelection(listId: String) {
        _uiState.update { state ->
            val current = state.selectedListIds
            val updated = if (listId in current) {
                // 至少保留一个清单
                if (current.size > 1) current - listId else current
            } else {
                current + listId
            }
            state.copy(selectedListIds = updated)
        }
    }

    /**
     * 设置默认清单ID（用于从清单详情页进入时）。
     */
    fun setDefaultListId(listId: String) {
        _uiState.update { state ->
            state.copy(selectedListIds = listOf(listId))
        }
    }

    /**
     * 当前步骤是否允许前进。
     */
    fun canGoForward(): Boolean {
        val state = _uiState.value
        return when (state.currentStep) {
            AddProductStep.NAME -> state.name.isNotBlank()
            AddProductStep.REASON -> state.reason.isNotBlank()
            AddProductStep.CONDITION -> true
            AddProductStep.OPTIONS -> true
        }
    }

    /**
     * 前进到下一步。
     */
    fun goForward() {
        if (!canGoForward()) return
        _uiState.update { state ->
            val next = when (state.currentStep) {
                AddProductStep.NAME -> AddProductStep.REASON
                AddProductStep.REASON -> AddProductStep.CONDITION
                AddProductStep.CONDITION -> AddProductStep.OPTIONS
                AddProductStep.OPTIONS -> AddProductStep.OPTIONS
            }
            state.copy(currentStep = next)
        }
    }

    /**
     * 返回上一步。
     */
    fun goBack() {
        _uiState.update { state ->
            val prev = when (state.currentStep) {
                AddProductStep.NAME -> AddProductStep.NAME
                AddProductStep.REASON -> AddProductStep.NAME
                AddProductStep.CONDITION -> AddProductStep.REASON
                AddProductStep.OPTIONS -> AddProductStep.CONDITION
            }
            state.copy(currentStep = prev)
        }
    }

    /**
     * 直接跳到某一步（导航点使用）。
     */
    fun jumpToStep(step: AddProductStep) {
        _uiState.update { it.copy(currentStep = step) }
    }

    fun save() {
        val state = _uiState.value
        if (state.name.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val now = Instant.now()

            // 解析标签
            val tagsList = state.tags.split(",").map { it.trim() }.filter { it.isNotBlank() }

            // 解析提醒日期
            val reminderDateInstant = state.reminderDate.takeIf { it.isNotBlank() }?.let {
                try {
                    LocalDate.parse(it).atStartOfDay(ZoneId.systemDefault()).toInstant()
                } catch (e: DateTimeParseException) {
                    null
                }
            }

            val purchaseStrategy = buildList {
                if (state.targetFestivalId != null) add(PurchaseStrategy.WAIT_FESTIVAL)
                if (state.targetPrice.toDoubleOrNull() != null) add(PurchaseStrategy.WAIT_PRICE_DROP)
                if (reminderDateInstant != null) add(PurchaseStrategy.REMINDER_DATE)
                if (state.seriesName.isNotBlank()) add(PurchaseStrategy.SERIES_COMPLETE)
            }

            val coolingStartAt = if (state.coolingDays != null && state.coolingDays > 0) now else null
            val coolingEndAt = if (state.coolingDays != null && state.coolingDays > 0) {
                now.plusSeconds(state.coolingDays * 24L * 60L * 60L)
            } else null

            val actualStatus = when {
                state.targetPrice.toDoubleOrNull() != null &&
                    (state.currentPrice.toDoubleOrNull() == null ||
                        state.currentPrice.toDoubleOrNull()!! > state.targetPrice.toDoubleOrNull()!!) -> {
                    ProductStatus.WAITING_PRICE
                }

                state.targetFestivalId != null -> {
                    ProductStatus.WAITING_FESTIVAL
                }

                state.coolingDays != null && state.coolingDays > 0 -> {
                    ProductStatus.COOLING
                }

                reminderDateInstant != null -> {
                    ProductStatus.CAPTURED
                }

                else -> {
                    ProductStatus.CAPTURED
                }
            }

            val categoryId = state.customCategory.takeIf { it.isNotBlank() }?.let { "custom_${it.trim()}" }
                ?: state.category.id

            val product = Product(
                id = UUID.randomUUID().toString(),
                title = state.name.trim(),
                reason = state.reason.takeIf { it.isNotBlank() },
                categoryId = categoryId,
                status = actualStatus,
                priority = state.priority,
                purchaseStrategy = purchaseStrategy,
                tags = tagsList,
                currentPrice = state.currentPrice.toDoubleOrNull(),
                targetPrice = state.targetPrice.toDoubleOrNull(),
                platform = null,
                url = null,
                festivalId = state.targetFestivalId,
                reminderDate = reminderDateInstant,
                coolingStartAt = coolingStartAt,
                coolingEndAt = coolingEndAt,
                seriesName = state.seriesName.takeIf { it.isNotBlank() },
                budgetGroupId = null,
                listIds = state.selectedListIds,
                note = null,
                createdAt = now,
                updatedAt = now,
                purchasedAt = null,
                purchasedPrice = null,
                abandonedReason = null,
            )
            productRepository.insertProduct(product)
            _uiState.update { it.copy(isSaving = false, saved = true) }
        }
    }

    fun reset() { _uiState.value = AddProductUiState() }
}
