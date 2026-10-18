package com.buylater.core.design

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.buylater.core.theme.AppTheme
import com.buylater.domain.model.ProductStatus
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

/**
 * 设计系统核心组件的 UI 测试：验证文本渲染与关键文案展示。
 * 这些组件不依赖 Hilt / ViewModel，可直接 setContent。
 */
@RunWith(AndroidJUnit4::class)
class DesignComponentsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun selectablePillExposesSelectedState() {
        composeTestRule.setContent { AppTheme { SelectablePill("想要", true, {}) } }
        composeTestRule.onNodeWithText("想要").assertIsSelected()
    }

    @Test
    fun backButton_preservesDescriptionAndClick() {
        var clicked = false
        composeTestRule.setContent {
            AppTheme {
                AppBackButton(onClick = { clicked = true })
            }
        }
        composeTestRule.onNodeWithContentDescription("返回").assertIsDisplayed().performClick()
        assertTrue(clicked)
    }

    @Test
    fun statusChip_showsSimplifiedStatusText() {
        composeTestRule.setContent {
            AppTheme {
                StatusChip(status = ProductStatus.COOLING)
            }
        }
        // StatusChip 展示的是 simpleDisplayName（三档简化文案），不是 8 状态的 displayName
        composeTestRule.onNodeWithText("等待中").assertIsDisplayed()
    }

    @Test
    fun statusChip_attentionStatus_showsSimplifiedText() {
        composeTestRule.setContent {
            AppTheme {
                StatusChip(status = ProductStatus.REVIEW_DUE)
            }
        }
        composeTestRule.onNodeWithText("该做决定了").assertIsDisplayed()
    }

    @Test
    fun emptyState_showsMessage() {
        composeTestRule.setContent {
            AppTheme {
                EmptyState(icon = "🔍", message = "没有匹配的商品")
            }
        }
        composeTestRule.onNodeWithText("没有匹配的商品").assertIsDisplayed()
    }

    @Test
    fun emptyState_switchingCardModePreservesContent() {
        val carded = androidx.compose.runtime.mutableStateOf(true)
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            AppTheme {
                EmptyState(icon = "🔍", message = "没有匹配的商品", carded = carded.value)
            }
        }
        composeTestRule.onNodeWithText("🔍").assertDoesNotExist()
        composeTestRule.onNodeWithText("没有匹配的商品").assertIsDisplayed()

        composeTestRule.runOnIdle { carded.value = false }
        composeTestRule.mainClock.advanceTimeByFrame()
        composeTestRule.onNodeWithText("🔍").assertIsDisplayed()
        composeTestRule.onNodeWithText("没有匹配的商品").assertIsDisplayed()

        composeTestRule.runOnIdle { carded.value = true }
        composeTestRule.mainClock.advanceTimeByFrame()
        composeTestRule.onNodeWithText("🔍").assertDoesNotExist()
        composeTestRule.onNodeWithText("没有匹配的商品").assertIsDisplayed()
    }

    @Test
    fun budgetBar_rendersWithoutCrash() {
        composeTestRule.setContent {
            AppTheme {
                BudgetBar(percentage = 65)
            }
        }
        // 纯图形组件：能完成组合与布局即视为通过（无异常）
        composeTestRule.waitForIdle()
    }

    @Test
    fun searchBar_clearActionIsAvailableAndInvoked() {
        var cleared = false
        composeTestRule.setContent {
            AppTheme {
                AppSearchBar(
                    query = "耳机",
                    onQueryChange = {},
                    onClear = { cleared = true },
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("搜索").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("清空输入").performClick()
        assertTrue(cleared)
    }
}
