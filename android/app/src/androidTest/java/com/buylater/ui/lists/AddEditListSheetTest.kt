package com.buylater.ui.lists

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.buylater.core.theme.AppTheme
import com.buylater.domain.model.ListSortRule
import com.buylater.domain.model.ShoppingList
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 新建/编辑清单弹窗的交互契约测试：
 * 1. 名称下方不再有预设名字（愿望单 / 双 11 / 数码好物）；
 * 2. 默认排序与用途描述直接平铺在表单里，不需要展开任何折叠区块；
 * 3. "创建清单"只在名称非空时可点；
 * 4. 点击保存把表单内容（名称 / 排序）回调出去；
 * 5. 编辑模式下标题与按钮文案切换，并出现"删除清单"入口。
 *
 * 弹窗内容由外部 state 驱动（回调改写 state），不依赖 Hilt / ViewModel，可直接 setContent。
 * 注意：只有"创建模式"需要真的敲键盘；涉及点击保存的用例一律用编辑模式（名称已有值），
 * 否则真机软键盘会盖住弹窗底部的保存按钮，点击会落在键盘上。
 *
 * 注意：instrumentation 测试需要连接设备或模拟器才能运行（`connectedDebugAndroidTest`）。
 */
@RunWith(AndroidJUnit4::class)
class AddEditListSheetTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    /** 挂载弹窗；返回最后提交的表单内容（没点保存则为 null） */
    private fun launchSheet(
        list: ShoppingList? = null,
        withDelete: Boolean = false,
    ): () -> AddEditListInput? {
        var saved by mutableStateOf<AddEditListInput?>(null)
        composeTestRule.setContent {
            AppTheme {
                AddEditListSheet(
                    list = list,
                    onDismiss = {},
                    onSave = { saved = it },
                    onDelete = if (withDelete) ({}) else null,
                )
            }
        }
        composeTestRule.waitForIdle()
        return { saved }
    }

    private fun list(
        name: String = "数码好物",
        sortRule: ListSortRule = ListSortRule.CREATED_DESC,
    ) = ShoppingList("l1", name, "0xFFC65F3A", 1000.0, sortRule, null)

    @Test
    fun restoresUnsavedListNameAfterRecreation() {
        val restoration = StateRestorationTester(composeTestRule)
        restoration.setContent { AppTheme { AddEditListSheet(list = list(), onDismiss = {}, onSave = {}) } }
        composeTestRule.onNode(hasSetTextAction() and androidx.compose.ui.test.hasText("数码好物")).performTextReplacement("尚未保存的清单名称")
        restoration.emulateSavedInstanceStateRestore()
        composeTestRule.onNode(hasSetTextAction() and androidx.compose.ui.test.hasText("尚未保存的清单名称")).assertIsDisplayed()
    }

    @Test
    fun nameFieldHasNoQuickNamePills() {
        launchSheet()

        composeTestRule.onNodeWithText("清单名称").assertIsDisplayed()

        // 预设名字 pill 已从表单移除（精确匹配，不会误命中占位文案"输入清单名称，如：双 11 清单"）
        composeTestRule.onNodeWithText("愿望单").assertDoesNotExist()
        composeTestRule.onNodeWithText("双 11").assertDoesNotExist()
        composeTestRule.onNodeWithText("数码好物").assertDoesNotExist()
    }

    @Test
    fun sortAndDescriptionAreShownWithoutExpanding() {
        launchSheet()

        // 两个原本收在"高级设置"里的字段直接可见
        composeTestRule.onNodeWithText("清单内默认排序").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("用途描述（可选）").performScrollTo().assertIsDisplayed()

        // 折叠区块本身已不存在
        composeTestRule.onNodeWithText("高级设置（可选）").assertDoesNotExist()
    }

    @Test
    fun createButton_isEnabledOnlyAfterNameIsTyped() {
        launchSheet()

        composeTestRule.onNodeWithText("创建清单").assertIsNotEnabled()

        // 名称是表单里第一个可输入项
        composeTestRule.onAllNodes(hasSetTextAction())[0].performTextInput("我的清单")

        composeTestRule.onNodeWithText("创建清单").assertIsEnabled()
    }

    @Test
    fun saveClick_forwardsTrimmedName() {
        // 编辑模式：名称已有值（保留首尾空格，验证提交前 trim），无需敲键盘
        val saved = launchSheet(list = list(name = "  我的清单  "))

        // 保存按钮固定在弹窗底部，无需滚动即可点到
        composeTestRule.onNodeWithText("保存修改").assertIsDisplayed().performClick()

        composeTestRule.runOnIdle { assertEquals("我的清单", saved()?.name) }
    }

    @Test
    fun sortPillSelection_isForwardedAsSortRuleId() {
        val saved = launchSheet(list = list())

        composeTestRule.onNodeWithText("最新添加 ▾").performScrollTo().performClick()
        composeTestRule.onNodeWithText("计划价从低到高").performClick()
        // 保存按钮固定在弹窗底部，无需滚动即可点到
        composeTestRule.onNodeWithText("保存修改").assertIsDisplayed().performClick()

        composeTestRule.runOnIdle { assertEquals(ListSortRule.PRICE_ASC.id, saved()?.sortRuleId) }
    }

    @Test
    fun editMode_showsEditCopyAndDeleteEntry() {
        launchSheet(list = list(), withDelete = true)

        composeTestRule.onNodeWithText("编辑清单").assertIsDisplayed()
        // 保存 / 删除固定在弹窗底部，不随表单滚动
        composeTestRule.onNodeWithText("保存修改").assertIsDisplayed()
        composeTestRule.onNodeWithText("删除清单").assertIsDisplayed()
    }
}
