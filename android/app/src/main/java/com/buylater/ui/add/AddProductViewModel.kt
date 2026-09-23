package com.buylater.ui.add

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buylater.domain.repository.FestivalRepository
import com.buylater.domain.repository.ProductRepository
import com.buylater.domain.repository.ShoppingListRepository
import com.buylater.domain.model.PRESET_FESTIVALS
import com.buylater.domain.model.Priority
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.ShoppingFestival
import com.buylater.domain.model.ShoppingList
import com.buylater.domain.model.computePersistentStatus
import com.buylater.core.notification.ExactReminderPlanner
import com.buylater.core.util.parseReminderDate
import com.buylater.core.util.validatePriceInput
import com.buylater.domain.usecase.SaveProductUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.UUID
import javax.inject.Inject

/**
 * 添加商品步骤
 */
enum class AddProductStep {
    NAME,       // 步骤 1：名称 + 动机（默认一步完成，可保存）
    CONDITION,  // 步骤 2：什么时候该买
    OPTIONS,    // 步骤 3（可选）：整理归类
}

data class AddProductUiState(
    // 步骤状态
    val currentStep: AddProductStep = AddProductStep.NAME,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    /** 保存失败提示（写入异常时兜底，不为 null 时在最后一步展示） */
    val saveError: String? = null,

    // 步骤 1：名称 + 动机
    val name: String = "",
    val reason: String = "",

    // 步骤 2：购买条件
    val currentPrice: String = "",
    val targetPrice: String = "",
    val targetFestivalId: String? = null,
    val reminderDate: String = "",

    // 价格输入错误提示
    val currentPriceError: String? = null,
    val targetPriceError: String? = null,

    // 步骤 3：整理归类
    val category: ProductCategory = ProductCategory.OTHER,
    val customCategory: String = "",
    val priority: Priority = Priority.OPTIONAL,
    val coolingDays: Int? = null,
    val tags: String = "",
    val seriesName: String = "",
    val platform: String = "",
    val url: String = "",
    val note: String = "",
    val selectedListIds: List<String> = listOf("default"),
    // 进入 sheet 时的清单选择基线（默认清单或来源清单），用于 hasInput 判断，
    // 避免从清单详情页带进 defaultListId 时被误判为用户输入
    val initialSelectedListIds: List<String> = listOf("default"),
    val availableLists: List<ShoppingList> = emptyList(),

    // 购物节选择器数据（内置 + 自定义合并列表）
    val availableFestivals: List<ShoppingFestival> = PRESET_FESTIVALS,
) {
    /** 当前是否填写了任何内容（用于丢弃确认） */
    fun hasInput(): Boolean = name.isNotBlank() ||
        reason.isNotBlank() ||
        currentPrice.isNotBlank() ||
        targetPrice.isNotBlank() ||
        targetFestivalId != null ||
        reminderDate.isNotBlank() ||
        category != ProductCategory.OTHER ||
        customCategory.isNotBlank() ||
        priority != Priority.OPTIONAL ||
        coolingDays != null ||
        tags.isNotBlank() ||
        seriesName.isNotBlank() ||
        platform.isNotBlank() ||
        url.isNotBlank() ||
        note.isNotBlank() ||
        selectedListIds != initialSelectedListIds
}

@HiltViewModel
class AddProductViewModel @Inject constructor(
    private val productRepository: ProductRepository,
    private val shoppingListRepository: ShoppingListRepository,
    private val festivalRepository: FestivalRepository,
    private val saveProductUseCase: SaveProductUseCase,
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

    // ---- 步骤 1：名称 + 动机 ----
    fun onNameChange(name: String) { _uiState.update { it.copy(name = name) } }
    fun onReasonChange(reason: String) { _uiState.update { it.copy(reason = reason) } }

    // ---- 步骤 2：购买条件 ----
    fun onCurrentPriceChange(price: String) {
        val validated = validatePriceInput(price)
        _uiState.update {
            it.copy(
                currentPrice = validated ?: price,
                currentPriceError = if (validated == null && price.isNotBlank()) "只能输入数字，最多两位小数" else null,
            )
        }
    }

    fun onTargetPriceChange(price: String) {
        val validated = validatePriceInput(price)
        _uiState.update {
            it.copy(
                targetPrice = validated ?: price,
                targetPriceError = if (validated == null && price.isNotBlank()) "只能输入数字，最多两位小数" else null,
            )
        }
    }

    fun onTargetFestivalChange(festivalId: String?) { _uiState.update { it.copy(targetFestivalId = festivalId) } }
    fun onReminderDateChange(reminderDate: String) { _uiState.update { it.copy(reminderDate = reminderDate) } }

    // ---- 步骤 3：整理归类 ----
    fun onCategoryChange(category: ProductCategory) { _uiState.update { it.copy(category = category, customCategory = "") } }
    fun onCustomCategory(name: String) { _uiState.update { it.copy(customCategory = name) } }
    fun onPriorityChange(priority: Priority) { _uiState.update { it.copy(priority = priority) } }
    fun onCoolingDaysChange(days: Int?) { _uiState.update { it.copy(coolingDays = days) } }
    fun onTagsChange(tags: String) { _uiState.update { it.copy(tags = tags) } }
    fun onSeriesNameChange(seriesName: String) { _uiState.update { it.copy(seriesName = seriesName) } }
    fun onPlatformChange(platform: String) { _uiState.update { it.copy(platform = platform) } }
    fun onUrlChange(url: String) { _uiState.update { it.copy(url = url) } }
    fun onNoteChange(note: String) { _uiState.update { it.copy(note = note) } }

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
            state.copy(
                selectedListIds = listOf(listId),
                initialSelectedListIds = listOf(listId),
            )
        }
    }

    /**
     * 当前步骤是否允许前进。
     */
    fun canGoForward(): Boolean {
        val state = _uiState.value
        return when (state.currentStep) {
            AddProductStep.NAME -> state.name.isNotBlank()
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
                AddProductStep.NAME -> AddProductStep.CONDITION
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
                AddProductStep.CONDITION -> AddProductStep.NAME
                AddProductStep.OPTIONS -> AddProductStep.CONDITION
            }
            state.copy(currentStep = prev)
        }
    }

    /**
     * 直接跳到某一步（导航点使用）。
     * 只允许回退到已走过的步骤，防止绕过名称必填校验直接跳到最后一步。
     */
    fun jumpToStep(step: AddProductStep) {
        if (step.ordinal > _uiState.value.currentStep.ordinal) return
        _uiState.update { it.copy(currentStep = step) }
    }

    /**
     * 保存当前内容。NAME 步直接保存时只有名称/动机，价格错误只可能在后续步骤产生，
     * 此时 priceError 恒为 null，校验不会误伤。
     */
    fun save() {
        val state = _uiState.value
        if (state.name.isBlank()) return
        if (state.currentPriceError != null || state.targetPriceError != null) return
        saveProduct(state)
    }

    private fun saveProduct(state: AddProductUiState) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                saveProductInternal(state)
                _uiState.update { it.copy(isSaving = false, saved = true) }
            } catch (e: Exception) {
                // 写入失败（如数据库约束异常）不应直接崩溃，保留 sheet 让用户可以重试
                Log.e("AddProductViewModel", "保存商品失败", e)
                _uiState.update { it.copy(isSaving = false, saveError = "保存失败，请重试") }
            }
        }
    }

    private suspend fun saveProductInternal(state: AddProductUiState) {
        val now = Instant.now()

        // 解析标签
        val tagsList = state.tags.split(",").map { it.trim() }.filter { it.isNotBlank() }

        // 解析提醒日期
        val reminderDateInstant = state.reminderDate.takeIf { it.isNotBlank() }?.let { parseReminderDate(it) }

        val currentPrice = state.currentPrice.toDoubleOrNull()
        val targetPrice = state.targetPrice.toDoubleOrNull()

        val coolingStartAt = if (state.coolingDays != null && state.coolingDays > 0) now else null
        val coolingEndAt = if (state.coolingDays != null && state.coolingDays > 0) {
            now.plusSeconds(state.coolingDays * 24L * 60L * 60L)
        } else null

        val categoryId = state.customCategory.takeIf { it.isNotBlank() }?.let { "custom_${it.trim()}" }
            ?: state.category.id

        val product = Product(
            id = UUID.randomUUID().toString(),
            title = state.name.trim(),
            reason = state.reason.takeIf { it.isNotBlank() },
            categoryId = categoryId,
            priority = state.priority,
            tags = tagsList,
            currentPrice = currentPrice,
            targetPrice = targetPrice,
            platform = state.platform.takeIf { it.isNotBlank() },
            url = state.url.takeIf { it.isNotBlank() },
            festivalId = state.targetFestivalId,
            reminderDate = reminderDateInstant,
            coolingStartAt = coolingStartAt,
            coolingEndAt = coolingEndAt,
            seriesName = state.seriesName.takeIf { it.isNotBlank() },
            listIds = state.selectedListIds,
            note = state.note.takeIf { it.isNotBlank() },
            createdAt = now,
            updatedAt = now,
        )

        // 计算最终应持久化的状态（购物节用内置 + 自定义合并列表，
        // 否则绑定自定义节日或改过日期的商品初始状态会被算错）
        val finalStatus = computePersistentStatus(product, now, festivalRepository.loadPresetFestivals())
        val finalProduct = if (finalStatus != product.status) {
            product.copy(status = finalStatus)
        } else {
            product
        }

        saveProductUseCase.insert(finalProduct)
        // 安排冷静期/提醒日期的精确一次性提醒（周期任务仅作兜底）
        exactReminderPlanner.planFor(finalProduct)
    }

    fun reset() { _uiState.value = AddProductUiState() }
}
