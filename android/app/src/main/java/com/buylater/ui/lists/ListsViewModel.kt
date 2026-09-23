package com.buylater.ui.lists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buylater.domain.model.ListSortRule
import com.buylater.domain.model.ShoppingList
import com.buylater.domain.repository.ProductRepository
import com.buylater.domain.repository.ShoppingListRepository
import com.buylater.domain.usecase.CreateListUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ListsUiState(
    val lists: List<ShoppingList> = emptyList(),
    val listProductCounts: Map<String, Int> = emptyMap(),
    val isLoading: Boolean = true,

    // 清单管理 sheet（瞬态 UI）
    val showAddSheet: Boolean = false,
    val editingList: ShoppingList? = null,
)

@HiltViewModel
class ListsViewModel @Inject constructor(
    private val shoppingListRepository: ShoppingListRepository,
    private val productRepository: ProductRepository,
    private val createListUseCase: CreateListUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ListsUiState())
    val uiState: StateFlow<ListsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                shoppingListRepository.getAllLists(),
                productRepository.getAllProducts(),
            ) { lists, products ->
                val counts = lists.associate { list ->
                    list.id to products.count { list.id in it.listIds }
                }
                // 只更新数据字段，保留 showAddSheet 等瞬态 UI 字段，
                // 否则编辑 sheet 打开期间任何 DB 更新都会把 sheet 悄悄关掉
                _uiState.value.copy(
                    lists = lists,
                    listProductCounts = counts,
                    isLoading = false,
                )
            }.collect { _uiState.value = it }
        }
    }

    fun showAddSheet() { _uiState.update { it.copy(showAddSheet = true, editingList = null) } }
    fun showEditSheet(list: ShoppingList) { _uiState.update { it.copy(showAddSheet = true, editingList = list) } }
    fun dismissSheet() { _uiState.update { it.copy(showAddSheet = false, editingList = null) } }

    fun createList(name: String, colorHex: String, budgetCap: Double?, sortRuleId: String, description: String?) {
        viewModelScope.launch {
            createListUseCase(
                name = name,
                colorHex = colorHex,
                budgetCap = budgetCap,
                sortRule = ListSortRule.fromId(sortRuleId),
                description = description,
            )
            dismissSheet()
        }
    }

    fun updateList(list: ShoppingList) {
        viewModelScope.launch {
            shoppingListRepository.updateList(list)
            dismissSheet()
        }
    }

    fun deleteList(list: ShoppingList) {
        viewModelScope.launch {
            shoppingListRepository.deleteList(list)
        }
    }
}
