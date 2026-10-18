@file:OptIn(ExperimentalMaterial3Api::class)

package com.buylater.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.buylater.core.theme.AppBorderSubtle
import com.buylater.core.theme.AppCardBg
import com.buylater.core.theme.AppFg
import com.buylater.core.theme.SheetCorner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * 整页表单弹窗（添加商品 / 新建清单）的下拉阻力：手指下拉的位移只有一半传给弹窗，
 * 于是要把它拉掉需要约两倍距离（M3 默认 56dp 阈值 → 实际约 112dp），随手甩一下不再能关掉。
 * 放在这里是为了让两个表单口径一致，要调手感只改这一个数。
 */
const val FormSheetDragScale = 0.5f

/**
 * 整页表单弹窗（添加商品 / 新建清单）的"防误关"守卫。
 *
 * 为什么需要它：ModalBottomSheet 的关闭手势是**先把弹窗滑走、再回调 onDismissRequest**，
 * 在回调里才判断"有输入、弹个确认框"已经太晚——弹窗没了，用户选"继续编辑"也回不来。
 * 守卫改挂在 SheetState 的 confirmValueChange 上：[guardDismiss] 为 true 时，
 * 任何关闭手势（下拉 / 甩动 / 点遮罩 / 系统返回）在落定前就被否决，弹窗原地回弹，
 * 同时回调 [onDismissBlocked] 让调用方弹"放弃编辑？"确认框；用户确认放弃后调
 * [GuardedFormSheetState.dismissBypassingGuard] 绕过守卫、动画滑出，并在动画完成后调用 [onDismiss]。
 * Material3 不会因程序化调用 `SheetState.hide()` 自动触发 `onDismissRequest`。
 *
 * [guardDismiss] 为 false（无输入）时守卫不生效，关闭手势与阻尼手感（[FormSheetDragScale]）保持原样。
 * 调用方不要再在 onDismissRequest 里做 hasInput 拦截——守卫已经是唯一关口。
 *
 * @param guardDismiss 返回 true 表示当前有未保存内容、不允许手势关闭；每次关闭尝试实时读取
 */
@Composable
fun rememberGuardedFormSheetState(
    guardDismiss: () -> Boolean,
    onDismissBlocked: () -> Unit,
    onDismiss: () -> Unit,
): GuardedFormSheetState {
    val scope = rememberCoroutineScope()
    val bypassGuard = remember { mutableStateOf(false) }
    // SheetState 会记住首次组合时的 lambda，经 rememberUpdatedState 保持回调最新。
    val currentGuard by rememberUpdatedState(guardDismiss)
    val currentOnBlocked by rememberUpdatedState(onDismissBlocked)
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { target ->
            if (target == SheetValue.Hidden && !bypassGuard.value && currentGuard()) {
                currentOnBlocked()
                false
            } else {
                true
            }
        },
    )
    return remember(sheetState) {
        GuardedFormSheetState(sheetState, scope, bypassGuard) { currentOnDismiss() }
    }
}

/** 见 [rememberGuardedFormSheetState] */
class GuardedFormSheetState internal constructor(
    val sheetState: SheetState,
    private val scope: CoroutineScope,
    private val bypassGuard: MutableState<Boolean>,
    private val onDismiss: () -> Unit,
) {
    private var dismissRequested = false

    /** 用户确认放弃后绕过守卫关闭弹窗；程序化 hide 完成后主动移除弹窗组合。 */
    fun dismissBypassingGuard() {
        if (dismissRequested) return
        dismissRequested = true
        bypassGuard.value = true
        scope.launch {
            sheetState.hide()
            if (!sheetState.isVisible) onDismiss()
        }
    }
}

/**
 * App 统一的底部弹窗外壳：28dp 顶部圆角、居中拖拽条、卡片背景、无 tonal 投影。
 * 内容（padding/滚动）由调用方决定。
 *
 * @param dragScale 下拉位移传递给弹窗的比例（1f = M3 默认灵敏度）。小于 1f 时，
 *   内容区（滚动区）的下拉会按比例衰减，关闭弹窗需要拉更远；
 *   手感参数 [FormSheetDragScale] 是给整页表单用的取值。
 */
@Composable
fun AppBottomSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    dragScale: Float = 1f,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = SheetCorner, topEnd = SheetCorner),
        dragHandle = { SheetDragHandle() },
        containerColor = AppCardBg,
        contentColor = AppFg,
        tonalElevation = 0.dp,
        scrimColor = AppFg.copy(alpha = 0.28f),
        modifier = modifier,
    ) {
        if (dragScale >= 1f) {
            content()
        } else {
            // 阻尼挂在内容外层：它是滚动内容的祖先、`ModalBottomSheet` 的 Surface 的后代，
            // 于是下拉位移先经过这里再轮到 M3 的弹窗拖拽（详见 DragResistanceConnection）。
            Column(modifier = Modifier.nestedScroll(rememberDragResistance(dragScale))) {
                content()
            }
        }
    }
}

@Composable
private fun rememberDragResistance(scale: Float): NestedScrollConnection =
    remember(scale) { DragResistanceConnection(scale) }

/**
 * 下拉阻尼连接：按 [scale] 保留手指下滑的位移，剩下的吞掉。
 *
 * 为什么挂在这里能生效：M3 的弹窗拖拽在嵌套滚动里是**外层**节点，它只在 `onPostScroll`
 * 里消费往下拉的位移（`SheetDefaults.kt` 的 `ConsumeSwipeWithinBottomSheetBoundsNestedScrollConnection`），
 * 而 post-scroll 是自内向外分发的——本节点（更内层）先拿到，吞掉多少，外层就少拿多少。
 * 往上的位移不做处理，展开手势保持 1:1。
 *
 * 顺带把下滑的甩动速度一起吃掉，让"关不关"只看拉的距离而不是甩的速度
 * （否则轻轻一甩、位移没多少也能靠速度越过 M3 的 125dp/s 阈值直接关掉）。
 */
private class DragResistanceConnection(private val scale: Float) : NestedScrollConnection {

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        if (available.y <= 0f) return Offset.Zero
        return Offset(0f, available.y * (1f - scale))
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        if (available.y <= 0f) return Velocity.Zero
        return Velocity(0f, available.y)
    }
}

@Composable
private fun SheetDragHandle() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .padding(top = 12.dp)
                .width(40.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(AppBorderSubtle),
        )
    }
}
