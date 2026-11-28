package com.buylater.ui.add

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buylater.domain.repository.ShoppingListRepository
import com.buylater.domain.model.DEFAULT_LIST_ID
import com.buylater.domain.model.Priority
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.ShoppingList
import com.buylater.domain.model.computePersistentStatus
import com.buylater.core.notification.ExactReminderPlanner
import com.buylater.core.util.parseReminderDate
import com.buylater.core.util.validatePriceInput
import com.buylater.domain.usecase.CreateListUseCase
import com.buylater.domain.usecase.SaveProductUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.UUID
import javax.inject.Inject

data class AddProductUiState(
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    /** 保存失败提示（写入异常时兜底，不为 null 时在表单底部展示） */
    val saveError: String? = null,

    // 名称 + 动机
    val name: String = "",
    val reason: String = "",

    // 购买条件与归类
    val currentPrice: String = "",
    val targetPrice: String = "",
    val reminderDate: String = "",

    // 价格输入错误提示
    val targetPriceError: String? = null,

    val category: ProductCategory = ProductCategory.OTHER,
    val customCategory: String = "",
    val priority: Priority = Priority.OPTIONAL,
    // 以下字段添加流程不提供入口（保留在详情页编辑），仅作保存逻辑的完整状态
    val coolingDays: Int? = null,
    val tags: String = "",
    val seriesName: String = "",
    val platform: String = "",
    val url: String = "",
    val note: String = "",
    val selectedListIds: List<String> = listOf(DEFAULT_LIST_ID),
    // 进入 sheet 时的清单选择基线（默认清单或来源清单），用于 hasInput 判断，
    // 避免从清单详情页带进 defaultListId 时被误判为用户输入
    val initialSelectedListIds: List<String> = listOf(DEFAULT_LIST_ID),
    val availableLists: List<ShoppingList> = emptyList(),
    val isCreatingList: Boolean = false,
    val createListError: String? = null,
    val newListCreated: Boolean = false,
) {
    /** 当前是否填写了任何内容（用于丢弃确认） */
    fun hasInput(): Boolean = name.isNotBlank() ||
        reason.isNotBlank() ||
        currentPrice.isNotBlank() ||
        targetPrice.isNotBlank() ||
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
    private val shoppingListRepository: ShoppingListRepository,
    private val createListUseCase: CreateListUseCase,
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
    }

    // ---- 名称 + 动机 ----
    fun onNameChange(name: String) { if (_uiState.value.isSaving) return; _uiState.update { it.copy(name = name) } }
    fun onReasonChange(reason: String) { if (_uiState.value.isSaving) return; _uiState.update { it.copy(reason = reason) } }

    // ---- 购买条件 ----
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
                if (e is kotlinx.coroutines.CancellationException) throw e
                Log.e("AddProductViewModel", "创建清单失败", e)
                _uiState.update { it.copy(isCreatingList = false, createListError = "创建失败，请重试") }
            }
        }
    }

    // ---- 归类与补充字段 ----
    fun onCategoryChange(category: ProductCategory) { if (_uiState.value.isSaving) return; _uiState.update { it.copy(category = category, customCategory = "") } }
    fun onCustomCategory(name: String) { if (_uiState.value.isSaving) return; _uiState.update { it.copy(customCategory = name) } }
    fun onPriorityChange(priority: Priority) { if (_uiState.value.isSaving) return; _uiState.update { it.copy(priority = priority) } }
    fun onCoolingDaysChange(days: Int?) { if (_uiState.value.isSaving) return; _uiState.update { it.copy(coolingDays = days) } }
    fun onTagsChange(tags: String) { if (_uiState.value.isSaving) return; _uiState.update { it.copy(tags = tags) } }
    fun onSeriesNameChange(seriesName: String) { if (_uiState.value.isSaving) return; _uiState.update { it.copy(seriesName = seriesName) } }
    fun onPlatformChange(platform: String) { if (_uiState.value.isSaving) return; _uiState.update { it.copy(platform = platform) } }
    fun onUrlChange(url: String) { if (_uiState.value.isSaving) return; _uiState.update { it.copy(url = url) } }
    fun onNoteChange(note: String) { if (_uiState.value.isSaving) return; _uiState.update { it.copy(note = note) } }

    /** 加入清单为单选：选中新清单即替换当前选择，且至少保留一个清单 */
    fun selectList(listId: String) {
        if (_uiState.value.isSaving) return
        _uiState.update { it.copy(selectedListIds = listOf(listId)) }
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
     * 保存当前内容。名称为空或价格输入非法时不保存。
     */
    fun clearCreateListResult() { _uiState.update { it.copy(newListCreated = false, createListError = null) } }

    fun save() {
        if (_uiState.value.isSaving || _uiState.value.isCreatingList) return
        val state = _uiState.value
        if (state.name.isBlank()) return
        if (state.targetPriceError != null) return
        saveProduct(state)
    }

    private fun saveProduct(state: AddProductUiState) {
        _uiState.update { it.copy(isSaving = true, saveError = null) }
        viewModelScope.launch {
            try {
                saveProductInternal(state)
                _uiState.update { it.copy(isSaving = false, saved = true) }
            } catch (e: Exception) {
                // 写入失败（如数据库约束异常）不应直接崩溃，保留 sheet 让用户可以重试
                if (e is kotlinx.coroutines.CancellationException) throw e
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
            currentPrice = null,
            targetPrice = targetPrice,
            platform = state.platform.takeIf { it.isNotBlank() },
            url = state.url.takeIf { it.isNotBlank() },
            festivalId = null,
            reminderDate = reminderDateInstant,
            coolingStartAt = coolingStartAt,
            coolingEndAt = coolingEndAt,
            seriesName = state.seriesName.takeIf { it.isNotBlank() },
            listIds = state.selectedListIds,
            note = state.note.takeIf { it.isNotBlank() },
            createdAt = now,
            updatedAt = now,
        )

        val finalStatus = computePersistentStatus(product, now, emptyList())
        val finalProduct = if (finalStatus != product.status) {
            product.copy(status = finalStatus)
        } else {
            product
        }

        saveProductUseCase.insert(finalProduct)
        // 安排冷静期/提醒日期的精确一次性提醒（周期任务仅作兜底）
        exactReminderPlanner.planFor(finalProduct)
    }

    /**
     * 回到初始态：清单选择重新落回默认清单（[DEFAULT_LIST_ID]），名称/条件等清空。
     *
     * 必须保留 [AddProductUiState.availableLists]：它来自仓库 Flow，只有清单表变化时才会再发射，
     * 重置时一并清空的话，下一次打开添加页「加入清单」区块会整块消失、默认清单也不再显示为选中。
     */
    fun reset() {
        _uiState.update { state -> AddProductUiState(availableLists = state.availableLists) }
    }
}
