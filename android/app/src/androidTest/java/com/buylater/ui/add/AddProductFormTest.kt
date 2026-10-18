package com.buylater.ui.add

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.buylater.core.theme.AppTheme
import com.buylater.domain.model.ListSortRule
import com.buylater.domain.model.Priority
import com.buylater.domain.model.ShoppingList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 添加商品表单的交互契约测试：
 * 1. 单页表单：所有字段直接平铺，没有折叠区块（不需要先展开才看到）；
 * 2. 底部固定的"保存"只在名称非空时可点，点击后回调出去；
 * 3. 校验提示由 state 驱动，直接渲染在对应字段下方；
 * 4. 没有可选清单时不渲染"加入清单"区块，有清单时列出清单与"+ 新建清单"入口。
 *
 * 表单是纯状态组件（state 由外部传入、回调改写 state），不依赖 Hilt / ViewModel，可直接 setContent。
 * 注意：instrumentation 测试需要连接设备或模拟器才能运行（`connectedDebugAndroidTest`）。
 */
@RunWith(AndroidJUnit4::class)
class AddProductFormTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    /**
     * 按 ViewModel 的接线方式挂载表单（回调直接改写 state），
     * 返回读取当前 state 的函数，便于断言"用户改动真的写回去了"。
     */
    private fun launchForm(
        initial: AddProductUiState = AddProductUiState(),
        onSave: () -> Unit = {},
    ): () -> AddProductUiState {
        var state by mutableStateOf(initial)
        composeTestRule.setContent {
            AppTheme {
                AddProductForm(
                    state = state,
                    onNameChange = { state = state.copy(name = it) },
                    onReasonChange = { state = state.copy(reason = it) },
                    onTargetPriceChange = { state = state.copy(targetPrice = it) },
                    onReminderDateChange = { state = state.copy(reminderDate = it) },
                    onCategoryChange = { state = state.copy(category = it) },
                    onCustomCategoryChange = { state = state.copy(customCategory = it) },
                    onPriorityChange = { state = state.copy(priority = it) },
                    onSelectList = {},
                    onCreateList = {},
                    isCreatingList = false,
                    createListError = null,
                    onSave = onSave,
                    isSaving = false,
                )
            }
        }
        return { state }
    }

    @Test
    fun form_opensFlatWithoutAnyCollapsibleSection() {
        launchForm()

        // 首屏：标题 + 名称 + 目标价格（标签与输入框占位同名，取首个节点）+ 动机
        composeTestRule.onNodeWithText("记下一个想法").assertIsDisplayed()
        composeTestRule.onNodeWithText("想买什么").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("目标价格").onFirst().assertIsDisplayed()
        composeTestRule.onNodeWithText("为什么想买").performScrollTo().assertIsDisplayed()

        // 其余字段同样直接平铺，滚动即可看到，不需要先展开某个区块
        composeTestRule.onNodeWithText("提醒日期").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("商品类型").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("优先级").performScrollTo().assertIsDisplayed()

        // 折叠区块已从添加流程移除
        composeTestRule.onNodeWithText("购买条件（可选）").assertDoesNotExist()
        composeTestRule.onNodeWithText("分类与清单（可选）").assertDoesNotExist()
    }

    @Test
    fun saveButton_isEnabledOnlyAfterNameIsTyped() {
        launchForm()

        composeTestRule.onNodeWithText("保存").assertIsNotEnabled()

        // 名称是表单里第一个可输入项
        composeTestRule.onAllNodes(hasSetTextAction())[0].performTextInput("Switch 2")

        composeTestRule.onNodeWithText("保存").assertIsEnabled()
    }

    @Test
    fun saveClick_isForwardedToCaller() {
        var saved = false
        launchForm(onSave = { saved = true })

        composeTestRule.onAllNodes(hasSetTextAction())[0].performTextInput("Switch 2")
        composeTestRule.onNodeWithText("保存").performClick()

        composeTestRule.runOnIdle { assertTrue(saved) }
    }

    @Test
    fun targetPriceError_isShownUnderThePriceField() {
        launchForm(
            AddProductUiState(
                name = "测试商品",
                targetPrice = "12.345",
                targetPriceError = "只能输入数字，最多两位小数",
            )
        )

        composeTestRule.onNodeWithText("只能输入数字，最多两位小数")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("保存").assertIsNotEnabled()
    }

    @Test
    fun priorityPill_writesSelectionBackToState() {
        val state = launchForm()

        composeTestRule.onNodeWithText("高优先级").performScrollTo().performClick()

        composeTestRule.runOnIdle { assertEquals(Priority.MUST_BUY, state().priority) }
    }

    @Test
    fun listBlock_allowsCreatingAListEvenWhenNoneExists() {
        launchForm()

        composeTestRule.onNodeWithText("加入清单").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("+ 新建清单").assertIsDisplayed()
    }

    @Test
    fun listBlock_listsAvailableListsAndCreateEntry() {
        launchForm(
            AddProductUiState(
                availableLists = listOf(
                    ShoppingList("l1", "数码好物", "0xFFC65F3A", null, ListSortRule.CREATED_DESC, null)
                ),
            )
        )

        composeTestRule.onNodeWithText("加入清单").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("数码好物").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("+ 新建清单").performScrollTo().assertIsDisplayed()
    }
}
