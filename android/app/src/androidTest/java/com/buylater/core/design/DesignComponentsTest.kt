package com.buylater.core.design

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.buylater.core.theme.AppTheme
import com.buylater.domain.model.ProductStatus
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
    fun statusChip_showsStatusDisplayName() {
        composeTestRule.setContent {
            AppTheme {
                StatusChip(status = ProductStatus.COOLING)
            }
        }
        composeTestRule.onNodeWithText("冷静中").assertIsDisplayed()
    }

    @Test
    fun statusChip_attentionStatus_showsDisplayName() {
        composeTestRule.setContent {
            AppTheme {
                StatusChip(status = ProductStatus.REVIEW_DUE)
            }
        }
        composeTestRule.onNodeWithText("待复盘").assertIsDisplayed()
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
    fun budgetBar_rendersWithoutCrash() {
        composeTestRule.setContent {
            AppTheme {
                BudgetBar(percentage = 65)
            }
        }
        // 纯图形组件：能完成组合与布局即视为通过（无异常）
        composeTestRule.waitForIdle()
    }
}
