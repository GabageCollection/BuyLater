package com.buylater.ui.lists

import com.buylater.domain.model.ListSortRule
import com.buylater.domain.usecase.CreateListUseCase
import com.buylater.testing.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CreateListViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var createListUseCase: CreateListUseCase
    private lateinit var viewModel: CreateListViewModel

    @Before
    fun setup() {
        createListUseCase = mockk(relaxed = true)
        viewModel = CreateListViewModel(createListUseCase)
    }

    @Test
    fun `创建清单调用 UseCase`() = runTest {
        viewModel.createList("新清单", "0xFF34C759", null, "created_desc", null)
        advanceUntilIdle()

        coVerify { createListUseCase.invoke("新清单", "0xFF34C759", null, ListSortRule.CREATED_DESC, null) }
    }

    @Test
    fun `创建清单成功后置为已保存`() = runTest {
        viewModel.createList("新清单", "0xFF34C759", 500.0, "created_desc", null)
        advanceUntilIdle()

        assertTrue(viewModel.listSaveState.value.saved)
        assertFalse(viewModel.listSaveState.value.isSaving)
        assertNull(viewModel.listSaveState.value.error)
    }

    @Test
    fun `创建清单失败时给出错误而不是抛出`() = runTest {
        coEvery {
            createListUseCase.invoke(any(), any(), any(), any(), any())
        } throws IllegalStateException("db error")

        viewModel.createList("新清单", "0xFF34C759", null, "created_desc", null)
        advanceUntilIdle()

        assertFalse(viewModel.listSaveState.value.saved)
        assertFalse(viewModel.listSaveState.value.isSaving)
        assertEquals(ListSaveState.SAVE_ERROR, viewModel.listSaveState.value.error)
    }

    @Test
    fun `重置保存状态回到初始值`() = runTest {
        viewModel.createList("新清单", "0xFF34C759", null, "created_desc", null)
        advanceUntilIdle()

        viewModel.resetListSaveState()

        assertEquals(ListSaveState(), viewModel.listSaveState.value)
    }
}
