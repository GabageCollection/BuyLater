package com.buylater.ui.add

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.buylater.core.theme.AppTheme
import com.buylater.domain.model.ListSortRule
import com.buylater.domain.model.PurchaseIntent
import com.buylater.domain.model.ShoppingList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AddProductFormTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun launchForm(
        initial: AddProductUiState = AddProductUiState(),
        onSave: () -> Unit = {},
    ): () -> AddProductUiState {
        var state by mutableStateOf(initial)
        composeTestRule.setContent {
            AppTheme {
                AddProductForm(
                    state = state,
                    onIntentChange = { state = state.copy(intent = it) },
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
    fun form_showsIntentSegmentAndProgressiveFields() {
        val state = launchForm()

        composeTestRule.onNodeWithText("需要买").assertIsDisplayed()
        composeTestRule.onNodeWithText("再想想").assertIsDisplayed()
        composeTestRule.onNodeWithText("记入需要买").assertIsNotEnabled()

        composeTestRule.onNodeWithText("再想想").performClick()
        composeTestRule.runOnIdle { assertEquals(PurchaseIntent.WANT, state().intent) }
        composeTestRule.onNodeWithText("记入再想想").assertIsDisplayed()
    }

    @Test
    fun saveButton_isEnabledOnlyAfterNameIsTyped() {
        var saved = false
        launchForm(onSave = { saved = true })

        composeTestRule.onNodeWithText("记入需要买").assertIsNotEnabled()
        composeTestRule.onAllNodes(hasSetTextAction())[0].performTextInput("电动牙刷头")
        composeTestRule.onNodeWithText("记入需要买").assertIsEnabled().performClick()

        composeTestRule.runOnIdle { assertTrue(saved) }
    }

    @Test
    fun listStrip_showsAvailableListsAndCreateEntry() {
        launchForm(
            AddProductUiState(
                availableLists = listOf(
                    ShoppingList("l1", "日用补货", "0xFF2E6F5E", null, ListSortRule.CREATED_DESC, null)
                ),
            )
        )

        composeTestRule.onNodeWithText("日用补货").assertIsDisplayed()
        composeTestRule.onNodeWithText("+ 新建清单").assertIsDisplayed()
    }
}
