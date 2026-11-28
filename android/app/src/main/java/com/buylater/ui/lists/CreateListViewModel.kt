package com.buylater.ui.lists

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buylater.domain.model.ListSortRule
import com.buylater.domain.usecase.CreateListUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 根导航全局 "+" 流程专用的轻量 ViewModel：只负责创建清单，
 * 避免在 MainScaffold 实例化第二份订阅全量商品与购物节流的 [ListsViewModel]。
 */
@HiltViewModel
class CreateListViewModel @Inject constructor(
    private val createListUseCase: CreateListUseCase,
) : ViewModel() {

    private val _listSaveState = MutableStateFlow(ListSaveState())
    val listSaveState: StateFlow<ListSaveState> = _listSaveState.asStateFlow()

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
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "创建清单失败", e)
                ListSaveState(error = ListSaveState.SAVE_ERROR)
            }
        }
    }

    fun resetListSaveState() {
        _listSaveState.value = ListSaveState()
    }

    private companion object {
        const val TAG = "CreateListViewModel"
    }
}
