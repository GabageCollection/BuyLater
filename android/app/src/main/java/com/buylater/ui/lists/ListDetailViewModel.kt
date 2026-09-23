package com.buylater.ui.lists

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buylater.domain.model.Product
import com.buylater.domain.model.ShoppingFestival
import com.buylater.domain.model.ShoppingList
import com.buylater.domain.repository.FestivalRepository
import com.buylater.domain.repository.ShoppingListRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ListDetailUiState(
    val list: ShoppingList? = null,
    val products: List<Product> = emptyList(),
    /** 按清单默认排序规则排序后的商品（在 ViewModel 算一次，避免重组期重复排序） */
    val sortedProducts: List<Product> = emptyList(),
    val productCount: Int = 0,
    val totalCurrentPrice: Double = 0.0,
    val festivals: List<ShoppingFestival> = emptyList(),
    val isLoading: Boolean = true,
    val showEditSheet: Boolean = false,
)

@HiltViewModel
class ListDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val shoppingListRepository: ShoppingListRepository,
    festivalRepository: FestivalRepository,
) : ViewModel() {

    private val listId: String = checkNotNull(savedStateHandle["listId"])

    private val _uiState = MutableStateFlow(ListDetailUiState())
    val uiState: StateFlow<ListDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                shoppingListRepository.getListById(listId),
                shoppingListRepository.getProductsByListId(listId),
                festivalRepository.loadPresetFestivalsFlow(),
            ) { list, products, festivals ->
                // 只更新数据字段，保留 showEditSheet 等瞬态 UI 字段，
                // 否则编辑 sheet 打开期间任何 DB 更新都会把 sheet 悄悄关掉
                val sorted = list?.let { it.sortRule.sort(products) } ?: products
                _uiState.value.copy(
                    list = list,
                    products = products,
                    sortedProducts = sorted,
                    productCount = sorted.size,
                    totalCurrentPrice = sorted.sumOf { it.currentPrice ?: 0.0 },
                    festivals = festivals,
                    isLoading = false,
                )
            }.collect { _uiState.value = it }
        }
    }

    fun showEditSheet() { _uiState.update { it.copy(showEditSheet = true) } }
    fun dismissSheet() { _uiState.update { it.copy(showEditSheet = false) } }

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
