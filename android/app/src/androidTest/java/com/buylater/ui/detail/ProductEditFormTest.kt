package com.buylater.ui.detail

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.buylater.core.theme.AppTheme
import com.buylater.domain.model.Product
import com.buylater.domain.model.ShoppingFestival
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class ProductEditFormTest {
    @get:Rule val rule = createComposeRule()

    private val product = Product(
        id = "p1",
        title = "随身相机",
        categoryId = "custom_摄影",
        createdAt = Instant.parse("2026-01-01T00:00:00Z"),
        updatedAt = Instant.parse("2026-01-01T00:00:00Z"),
    )

    private fun launchForm(
        initial: ProductEditFormState = ProductEditFormState.from(product),
        isSaving: Boolean = false,
        saveError: String? = null,
        onSave: () -> Unit = {},
        onClose: () -> Unit = {},
    ): () -> ProductEditFormState {
        var state by mutableStateOf(initial)
        rule.setContent {
            AppTheme {
                ProductEditForm(
                    state = state,
                    originalCategoryId = product.categoryId,
                    festivals = listOf(ShoppingFestival("f1", "双11", "2026-11-11", 0xFFC65F3A)),
                    onStateChange = { state = it },
                    onSave = onSave,
                    onClose = onClose,
                    isSaving = isSaving,
                    saveError = saveError,
                )
            }
        }
        return { state }
    }

    @Test fun sectionsAreFlatAndHeaderAndSaveRemainVisibleAfterScroll() {
        launchForm()
        rule.onNodeWithText("商品信息").assertIsDisplayed()
        rule.onNodeWithText("为什么想买").assertIsDisplayed()
        rule.onNodeWithText("决策条件").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("补充记录").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("编辑商品").assertIsDisplayed()
        rule.onNodeWithContentDescription("关闭编辑").assertIsDisplayed()
        rule.onNodeWithText("保存修改").assertIsDisplayed().assertIsEnabled()
    }

    @Test fun reasonCanBeEditedAndCustomCategoryCanBeReselected() {
        val state = launchForm()
        rule.onNodeWithText("现在的你，还和当初一样想要吗？").performTextInput("出门旅行用")
        rule.onNodeWithText("其他").performScrollTo().performClick()
        rule.onNodeWithText("+ 自定义类型").performScrollTo().performClick()
        rule.onNodeWithText("自定义类型").performTextInput("摄影")
        rule.runOnIdle {
            assertEquals("出门旅行用", state().reason)
            assertEquals("custom_摄影", state().categoryId)
        }
    }

    @Test fun priceLabelsRemainVisibleWithValuesAndErrorsBlockSave() {
        launchForm(ProductEditFormState.from(product).copy(currentPrice = "299.99", targetPrice = "12.345"))
        rule.onNodeWithText("当前价格").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("目标价格").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("只能输入数字，最多两位小数").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("保存修改").assertIsNotEnabled()
    }

    @Test fun emptyNameBlocksSave() {
        launchForm(ProductEditFormState.from(product).copy(title = " "))
        rule.onNodeWithText("保存修改").assertIsNotEnabled()
    }

    @Test fun savingBlocksDuplicateSubmitAndClose() {
        launchForm(isSaving = true)
        rule.onNodeWithText("保存中...").assertIsNotEnabled()
        rule.onNodeWithContentDescription("关闭编辑").assertIsNotEnabled()
    }

    @Test fun failureKeepsFormAndAllowsRetry() {
        var saved = false
        launchForm(saveError = "保存未完成，请重试。", onSave = { saved = true })
        rule.onNodeWithText("保存未完成，请重试。").assertIsDisplayed()
        rule.onNodeWithText(product.title).assertIsDisplayed()
        rule.onNodeWithText("保存修改").performClick()
        rule.runOnIdle { assertTrue(saved) }
    }

    @Test fun closeDispatchesCallback() {
        var closed = false
        launchForm(onClose = { closed = true })
        rule.onNodeWithContentDescription("关闭编辑").performClick()
        rule.runOnIdle { assertTrue(closed) }
    }

    @Test fun changedSheetRequiresDiscardConfirmationAndCanContinueEditing() {
        var visible by mutableStateOf(true)
        rule.setContent {
            AppTheme {
                if (visible) {
                    EditConditionsSheet(product, emptyList(), {}, onDismiss = { visible = false })
                }
            }
        }
        rule.onNodeWithText(product.title).performTextReplacement("旅行相机")
        rule.onNodeWithContentDescription("关闭编辑").performClick()
        rule.onNodeWithText("放弃编辑？").assertIsDisplayed()
        rule.onNodeWithText("继续编辑").performClick()
        rule.onNodeWithText("旅行相机").assertIsDisplayed()
        rule.onNodeWithContentDescription("关闭编辑").performClick()
        rule.onNodeWithText("放弃").performClick()
        rule.waitUntil { !visible }
        rule.onNodeWithText("编辑商品").assertDoesNotExist()
    }

    @Test fun sheetRestoresUnsavedDraft() {
        val restoration = StateRestorationTester(rule)
        restoration.setContent {
            AppTheme { EditConditionsSheet(product, emptyList(), {}, onDismiss = {}) }
        }
        rule.onNodeWithText(product.title).performTextReplacement("尚未保存的名称")
        restoration.emulateSavedInstanceStateRestore()
        rule.onNodeWithText("尚未保存的名称").assertIsDisplayed()
        rule.onNodeWithContentDescription("关闭编辑").performClick()
        rule.onNodeWithText("放弃编辑？").assertIsDisplayed()
    }
}
