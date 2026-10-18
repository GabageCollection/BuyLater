package com.buylater.ui.detail

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.buylater.core.theme.AppTheme
import com.buylater.domain.model.ListSortRule
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductAction
import com.buylater.domain.model.ProductActionItem
import com.buylater.domain.model.ShoppingList
import com.buylater.ui.detail.components.DetailActionBar
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class ProductDetailContentTest {
    @get:Rule val rule = createComposeRule()

    private val product = Product(
        id = "p1",
        title = "测试商品",
        categoryId = "custom_模型",
        url = "https://example.com",
        createdAt = Instant.parse("2026-01-01T00:00:00Z"),
        updatedAt = Instant.parse("2026-01-01T00:00:00Z"),
    )

    @Test fun linkOnlyOmitsConditionCardAndShowsCustomCategory() {
        rule.setContent { AppTheme { ProductDetailContent(product, emptyList(), emptyList(), {}) } }
        rule.onNodeWithText("想要 · 模型").assertIsDisplayed()
        assertEquals(0, rule.onAllNodesWithText("什么时候该买？").fetchSemanticsNodes().size)
    }

    @Test fun listChipNavigatesThroughCallback() {
        val list = ShoppingList("list1", "我的清单", "#C65F3A", null, ListSortRule.CREATED_DESC, null)
        var selected: String? = null
        rule.setContent {
            AppTheme {
                ProductDetailContent(product.copy(listIds = listOf(list.id)), emptyList(), listOf(list), { selected = it })
            }
        }
        rule.onNodeWithText("我的清单").performClick()
        assertEquals("list1", selected)
    }

    @Test fun missingProductShowsSubtitleAndBack() {
        var back = false
        rule.setContent { AppTheme { MissingProductContent(onBack = { back = true }) } }
        rule.onNodeWithText("它可能已经被删除").assertIsDisplayed()
        rule.onNodeWithText("返回").performClick()
        assertEquals(true, back)
    }

    @Test fun actionBarOpensSecondaryMenuAndDispatchesAction() {
        var selected: ProductAction? = null
        rule.setContent {
            AppTheme {
                Column {
                    DetailActionBar(
                        listOf(
                            ProductActionItem(ProductAction.MarkAsBought, true),
                            ProductActionItem(ProductAction.CoolAgain),
                            ProductActionItem(ProductAction.Abandon),
                            ProductActionItem(ProductAction.DeleteProduct),
                        ),
                        onAction = { selected = it },
                    )
                }
            }
        }
        rule.onNodeWithText("更多").performClick()
        rule.onNodeWithText("放弃").performClick()
        assertEquals(ProductAction.Abandon, selected)
    }
}
