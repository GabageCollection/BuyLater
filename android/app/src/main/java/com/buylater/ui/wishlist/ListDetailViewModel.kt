package com.buylater.ui.wishlist

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buylater.domain.model.ListSortRule
import com.buylater.domain.model.Product
import com.buylater.domain.model.ShoppingList
import com.buylater.domain.usecase.DeleteListUseCase
import com.buylater.domain.usecase.GetListByIdUseCase
import com.buylater.domain.usecase.GetProductsByListUseCase
import com.buylater.domain.usecase.UpdateListUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ListDetailUiState(
    val list: ShoppingList? = null,
    val products: List<Product> = emptyList(),
    val isLoading: Boolean = true,
    val showEditSheet: Boolean = false,
)

@HiltViewModel
class ListDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    getListByIdUseCase: GetListByIdUseCase,
    getProductsByListUseCase: GetProductsByListUseCase,
    private val updateListUseCase: UpdateListUseCase,
    private val deleteListUseCase: DeleteListUseCase,
) : ViewModel() {

    private val listId: String = checkNotNull(savedStateHandle["listId"])

    private val _uiState = MutableStateFlow(ListDetailUiState())
    val uiState: StateFlow<ListDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                getListByIdUseCase(listId),
                getProductsByListUseCase(listId),
            ) { list, products ->
                ListDetailUiState(
                    list = list,
                    products = products,
                    isLoading = false,
                )
            }.collect { _uiState.value = it }
        }
    }

    fun showEditSheet() { _uiState.update { it.copy(showEditSheet = true) } }
    fun dismissSheet() { _uiState.update { it.copy(showEditSheet = false) } }

    fun updateList(list: ShoppingList) {
        viewModelScope.launch {
            updateListUseCase(list)
            dismissSheet()
        }
    }

    fun deleteList(list: ShoppingList) {
        viewModelScope.launch {
            deleteListUseCase(list)
        }
    }

    /** 按清单默认排序规则对商品排序 */
    fun sortedProducts(): List<Product> {
        val list = _uiState.value.list ?: return _uiState.value.products
        return sortProducts(_uiState.value.products, list.sortRule)
    }
}

fun sortProducts(products: List<Product>, sortRule: ListSortRule): List<Product> = when (sortRule) {
    ListSortRule.CREATED_DESC -> products.sortedByDescending { it.createdAt }
    ListSortRule.CREATED_ASC -> products.sortedBy { it.createdAt }
    ListSortRule.UPDATED_DESC -> products.sortedByDescending { it.updatedAt }
    ListSortRule.PRICE_ASC -> products.sortedBy { it.currentPrice ?: 0.0 }
    ListSortRule.PRICE_DESC -> products.sortedByDescending { it.currentPrice ?: 0.0 }
    ListSortRule.PRIORITY_DESC -> products.sortedByDescending { it.priority.stars }
    ListSortRule.TITLE_ASC -> products.sortedBy { it.title }
}
