@file:OptIn(ExperimentalMaterial3Api::class)

package com.buylater.core.design

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.buylater.core.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 弹窗下拉关闭的距离门槛：
 * - `dragScale = FormSheetDragScale`（整页表单用的阻力）时，短距离下拉只回弹、不关闭；
 *   拉够距离才关闭。
 * - `dragScale = 1f`（M3 默认）时，同样的短距离下拉就会关闭——两者对比才说明阻尼真的生效。
 *
 * 需要连接设备/模拟器（`connectedDebugAndroidTest`）。
 */
@RunWith(AndroidJUnit4::class)
class AppBottomSheetDragTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    /** 挂一个内容超过一屏的弹窗：手势落在可滚动内容上，才会走嵌套滚动那条（被阻尼的）路径 */
    private fun launchSheet(dragScale: Float, onDismiss: () -> Unit): () -> SheetState {
        val holder = arrayOfNulls<SheetState>(1)
        composeTestRule.setContent {
            AppTheme {
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                holder[0] = sheetState
                AppBottomSheet(
                    onDismiss = onDismiss,
                    sheetState = sheetState,
                    dragScale = dragScale,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(420.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        repeat(20) { index ->
                            Text("行 $index", modifier = Modifier.fillMaxWidth().height(40.dp))
                        }
                    }
                }
            }
        }
        return { holder[0]!! }
    }

    /** 从列表第二行内部起手下拉 [travel]，全程都在可滚动内容里 */
    private fun swipeDownBy(travel: Dp) {
        composeTestRule.onNodeWithText("行 1").performTouchInput {
            val startY = top + 10.dp.toPx()
            swipe(
                start = Offset(centerX, startY),
                end = Offset(centerX, startY + travel.toPx()),
                durationMillis = 300,
            )
        }
    }

    /** 挂一个带"防误关"守卫的弹窗：dirty 为 true 时任何下拉都不该关掉它 */
    private fun launchGuardedSheet(
        dirty: MutableState<Boolean>,
        onBlocked: () -> Unit,
        onDismiss: () -> Unit,
    ): () -> GuardedFormSheetState {
        val holder = arrayOfNulls<GuardedFormSheetState>(1)
        composeTestRule.setContent {
            AppTheme {
                val guarded = rememberGuardedFormSheetState(
                    guardDismiss = { dirty.value },
                    onDismissBlocked = onBlocked,
                    onDismiss = onDismiss,
                )
                holder[0] = guarded
                AppBottomSheet(
                    onDismiss = onDismiss,
                    sheetState = guarded.sheetState,
                    dragScale = FormSheetDragScale,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(420.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        repeat(20) { index ->
                            Text("行 $index", modifier = Modifier.fillMaxWidth().height(40.dp))
                        }
                    }
                }
            }
        }
        return { holder[0]!! }
    }

    @Test
    fun shortSwipe_keepsSheetOpen_whenDragIsDamped() {
        var dismissed = false
        val sheetState = launchSheet(dragScale = FormSheetDragScale) { dismissed = true }

        // 约 64dp 手指位移 → 约 32dp 弹窗位移，不到 M3 的 56dp 阈值，应回弹
        swipeDownBy(64.dp)

        val state = sheetState()
        assertFalse("短距离下拉不该关闭弹窗", dismissed)
        assertEquals("短距离下拉后弹窗应回到展开态", SheetValue.Expanded, state.currentValue)
        composeTestRule.onNodeWithText("行 0").assertIsDisplayed()
    }

    @Test
    fun longSwipe_dismisses_whenDragIsDamped() {
        var dismissed = false
        launchSheet(dragScale = FormSheetDragScale) { dismissed = true }

        // 约 240dp 手指位移 → 约 120dp 弹窗位移，越过阈值，应关闭
        swipeDownBy(240.dp)

        composeTestRule.waitUntil(timeoutMillis = 3_000) { dismissed }
        assertTrue("拉够距离后应该关闭弹窗", dismissed)
    }

    @Test
    fun shortSwipe_dismisses_withDefaultSensitivity() {
        var dismissed = false
        launchSheet(dragScale = 1f) { dismissed = true }

        swipeDownBy(64.dp)

        composeTestRule.waitUntil(timeoutMillis = 3_000) { dismissed }
        assertTrue("默认灵敏度下同样的短距离下拉就会关闭（阻尼改的就是这个）", dismissed)
    }

    @Test
    fun longSwipe_bouncesBack_andBlocks_whenGuarded() {
        var dismissed = false
        var blocked = false
        val dirty = mutableStateOf(true)
        val guarded = launchGuardedSheet(dirty, onBlocked = { blocked = true }) { dismissed = true }

        // 足以关掉无阻尼弹窗的距离：守卫生效时应回弹并触发拦截回调
        swipeDownBy(240.dp)

        composeTestRule.waitUntil(timeoutMillis = 3_000) { blocked }
        composeTestRule.waitForIdle()
        assertTrue("守卫拦截时应回调 onDismissBlocked（弹放弃确认框）", blocked)
        assertFalse("守卫生效时下拉不该关闭弹窗", dismissed)
        assertEquals("被否决后弹窗应回到展开态", SheetValue.Expanded, guarded().sheetState.currentValue)
        composeTestRule.onNodeWithText("行 0").assertIsDisplayed()
    }

    @Test
    fun dismissBypassingGuard_closesGuardedSheet() {
        var dismissed = false
        val dirty = mutableStateOf(true)
        val guarded = launchGuardedSheet(dirty, onBlocked = {}) { dismissed = true }

        // 用户在确认框里点了"放弃"：绕过守卫动画滑出，完成后由守卫状态显式回调关闭
        val guardedState = guarded()
        composeTestRule.runOnIdle { guardedState.dismissBypassingGuard() }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            guardedState.sheetState.currentValue == SheetValue.Hidden && dismissed
        }
        assertTrue("绕过守卫后应隐藏弹窗并通知调用方关闭", dismissed)
    }

    @Test
    fun longSwipe_dismisses_whenGuardIsInactive() {
        var dismissed = false
        val dirty = mutableStateOf(false)
        launchGuardedSheet(dirty, onBlocked = {}) { dismissed = true }

        // 无输入（守卫未生效）时手感与改造前一致：拉够距离就关
        swipeDownBy(240.dp)

        composeTestRule.waitUntil(timeoutMillis = 3_000) { dismissed }
        assertTrue("守卫未生效时不该拦截关闭", dismissed)
    }
}
