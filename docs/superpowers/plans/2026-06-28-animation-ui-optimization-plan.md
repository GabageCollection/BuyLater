# BuyLater 动画与 UI 交互优化实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在现有 BuyLater Android App 上统一并增强动画与 UI 交互体验，包括页面过渡、底部导航反馈、列表动画、暗色模式、按钮反馈、卡片展开、空状态、加载状态、数字动画和可访问性。

**Architecture:** 在现有 Compose UI 基础上增量改造，复用 Material3 动画 API 和自定义动画修饰符；新增 `core/design/animation` 包集中定义动画令牌和可复用修饰符；所有改动保持向后兼容，不引入新的架构层。

**Tech Stack:** Jetpack Compose (BOM 2024.06.00), Material3, Hilt, Navigation Compose, Kotlin 1.9.24

---

## 新增文件

1. `app/src/main/java/com/buylater/core/design/animation/AnimationTokens.kt`
   - 集中定义动画时长、缓动、缩放常量。
2. `app/src/main/java/com/buylater/core/design/animation/PressableScale.kt`
   - 可复用的按压缩放修饰符。
3. `app/src/main/java/com/buylater/core/design/animation/StaggeredVisibility.kt`
   - 错开进入动画工具函数。
4. `app/src/main/java/com/buylater/core/design/animation/AnimatedCount.kt`
   - 数字滚动动画组件。
5. `app/src/main/java/com/buylater/core/design/Placeholder.kt`
   - 骨架屏占位组件。

## 修改文件

- `app/src/main/java/com/buylater/core/theme/Theme.kt` — 扩展 DarkColorScheme
- `app/src/main/java/com/buylater/ui/shared/navigation/MainScaffold.kt` — 页面过渡 + 底部导航
- `app/src/main/java/com/buylater/ui/home/HomeScreen.kt` — 列表 section 进入动画
- `app/src/main/java/com/buylater/ui/wishlist/WishlistScreen.kt` — 列表项动画
- `app/src/main/java/com/buylater/ui/festival/FestivalPlanScreen.kt` — 卡片展开动画
- `app/src/main/java/com/buylater/ui/detail/ProductDetailScreen.kt` — 顶部栏滚动反馈 + 骨架屏
- `app/src/main/java/com/buylater/ui/add/AddProductSheet.kt` — 按钮反馈 + 选中动画
- `app/src/main/java/com/buylater/core/design/EmptyState.kt` — 空状态动画
- `app/src/main/java/com/buylater/core/design/FilterChipRow.kt` — Chip 选中动画
- `app/src/main/java/com/buylater/ui/home/components/OverviewCard.kt` — 数字动画
- `app/src/main/java/com/buylater/ui/home/components/StatusSummaryGrid.kt` — 数字动画

---

## Task 1: 创建动画令牌和可复用动画工具

**Files:**
- Create: `app/src/main/java/com/buylater/core/design/animation/AnimationTokens.kt`
- Create: `app/src/main/java/com/buylater/core/design/animation/PressableScale.kt`

### Step 1: 创建 AnimationTokens.kt

```kotlin
package com.buylater.core.design.animation

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.TweenSpec

object AnimationTokens {
    const val DurationFast = 150
    const val DurationNormal = 250
    const val DurationSlow = 350

    val EasingStandard: Easing = FastOutSlowInEasing
    val EasingEmphasized: Easing = LinearOutSlowInEasing

    const val PressScale = 0.97f
    const val NavIconScale = 1.15f

    fun <T> tweenStandard(durationMillis: Int = DurationNormal): TweenSpec<T> =
        tween(durationMillis, easing = EasingStandard)

    fun <T> tweenEmphasized(durationMillis: Int = DurationSlow): TweenSpec<T> =
        tween(durationMillis, easing = EasingEmphasized)
}
```

### Step 2: 创建 PressableScale.kt

```kotlin
package com.buylater.core.design.animation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role

fun Modifier.pressableScale(
    scale: Float = AnimationTokens.PressScale,
    enabled: Boolean = true,
    onClick: () -> Unit,
): Modifier = composed {
    var isPressed by remember { mutableStateOf(false) }
    val scaleState by animateFloatAsState(
        targetValue = if (isPressed && enabled) scale else 1f,
        animationSpec = AnimationTokens.tweenFast(),
        label = "pressScale",
    )

    this
        .graphicsLayer {
            scaleX = scaleState
            scaleY = scaleState
        }
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            awaitPointerEventScope {
                while (true) {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    val up = waitForUpOrCancellation()
                    isPressed = false
                    if (up != null) onClick()
                }
            }
        }
}
```

> 注：`AnimationTokens.tweenFast()` 需要在 AnimationTokens.kt 中补充：
> ```kotlin
> fun <T> tweenFast(durationMillis: Int = DurationFast): TweenSpec<T> =
>     tween(durationMillis, easing = EasingStandard)
> ```

### Step 3: 编译验证

Run:
```bash
cd "D:/cc project/buy later/android"
java -jar gradle/wrapper/gradle-wrapper.jar compileDebugKotlin
```

Expected: BUILD SUCCESSFUL

---

## Task 2: 扩展暗色模式颜色系统

**Files:**
- Modify: `app/src/main/java/com/buylater/core/theme/Theme.kt`

### Step 1: 扩展 DarkColorScheme

将第 23-33 行替换为：

```kotlin
private val DarkColorScheme = darkColorScheme(
    primary = BuyLaterAccent,
    onPrimary = BuyLaterAccentOn,
    background = Color(0xFF1D1D1F),
    surface = Color(0xFF2A2A2C),
    surfaceVariant = Color(0xFF2C2C2E),
    onBackground = Color(0xFFF5F5F7),
    onSurface = Color(0xFFF5F5F7),
    onSurfaceVariant = Color(0xFFA1A1A6),
    outline = Color(0xFF48484A),
    outlineVariant = Color(0xFF38383A),
    primaryContainer = BuyLaterAccent.copy(alpha = 0.2f),
    onPrimaryContainer = BuyLaterAccent,
    error = BuyLaterDestructive,
    errorContainer = BuyLaterDestructive.copy(alpha = 0.2f),
    onError = Color.White,
)
```

### Step 2: 编译验证

Run:
```bash
java -jar gradle/wrapper/gradle-wrapper.jar compileDebugKotlin
```

Expected: BUILD SUCCESSFUL

---

## Task 3: 优化页面过渡动画

**Files:**
- Modify: `app/src/main/java/com/buylater/ui/shared/navigation/MainScaffold.kt`

### Step 1: 添加必要 import

在第 1-46 行 import 区域添加：

```kotlin
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import com.buylater.core.design.animation.AnimationTokens
```

### Step 2: 为 NavHost 配置差异化过渡

将第 75-113 行的 `composable(...)` 块按以下方式修改：

```kotlin
composable(
    Screen.Home.route,
    enterTransition = { fadeIn(tween(AnimationTokens.DurationNormal)) },
    exitTransition = { fadeOut(tween(AnimationTokens.DurationNormal)) },
    popEnterTransition = { fadeIn(tween(AnimationTokens.DurationNormal)) },
    popExitTransition = { fadeOut(tween(AnimationTokens.DurationNormal)) },
) { /* ... */ }

composable(
    Screen.Wishlist.route,
    enterTransition = { fadeIn(tween(AnimationTokens.DurationNormal)) },
    exitTransition = { fadeOut(tween(AnimationTokens.DurationNormal)) },
    popEnterTransition = { fadeIn(tween(AnimationTokens.DurationNormal)) },
    popExitTransition = { fadeOut(tween(AnimationTokens.DurationNormal)) },
) { /* ... */ }

composable(
    Screen.FestivalPlan.route,
    enterTransition = { fadeIn(tween(AnimationTokens.DurationNormal)) },
    exitTransition = { fadeOut(tween(AnimationTokens.DurationNormal)) },
    popEnterTransition = { fadeIn(tween(AnimationTokens.DurationNormal)) },
    popExitTransition = { fadeOut(tween(AnimationTokens.DurationNormal)) },
) { /* ... */ }

composable(
    route = Screen.ProductDetail.route,
    arguments = listOf(navArgument("productId") { type = NavType.StringType }),
    enterTransition = {
        slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(AnimationTokens.DurationNormal))
            .plus(fadeIn(tween(AnimationTokens.DurationNormal)))
    },
    exitTransition = {
        slideOutHorizontally(targetOffsetX = { -it }, animationSpec = tween(AnimationTokens.DurationNormal))
            .plus(fadeOut(tween(AnimationTokens.DurationNormal)))
    },
    popEnterTransition = {
        slideInHorizontally(initialOffsetX = { -it }, animationSpec = tween(AnimationTokens.DurationNormal))
            .plus(fadeIn(tween(AnimationTokens.DurationNormal)))
    },
    popExitTransition = {
        slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(AnimationTokens.DurationNormal))
            .plus(fadeOut(tween(AnimationTokens.DurationNormal)))
    },
) { /* ... */ }
```

### Step 3: 编译验证

Run:
```bash
java -jar gradle/wrapper/gradle-wrapper.jar compileDebugKotlin
```

Expected: BUILD SUCCESSFUL

---

## Task 4: 优化底部导航交互

**Files:**
- Modify: `app/src/main/java/com/buylater/ui/shared/navigation/MainScaffold.kt`

### Step 1: 添加必要 import

```kotlin
import androidx.compose.foundation.indication
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.haptic.HapticFeedbackType
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.animation.core.animateDpAsState
```

### Step 2: 修改 BuyLaterBottomBar

在第 150-206 行 `BuyLaterBottomBar` 内部：

1. 获取 haptic：
```kotlin
val haptic = LocalHapticFeedback.current
```

2. 对每个 tab 添加选中指示器动画：
```kotlin
tabs.forEachIndexed { index, tab ->
    val isSelected = index == selectedIndex
    val indicatorWidth by animateDpAsState(
        targetValue = if (isSelected) 18.dp else 0.dp,
        animationSpec = AnimationTokens.tweenFast(),
        label = "indicatorWidth",
    )

    Column(
        modifier = Modifier
            .weight(1f)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = LocalIndication.current,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    navController.navigate(tab.route) { /* ... */ }
                },
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // 图标和文字保持不变
        // ...

        // 选中指示器
        Box(
            modifier = Modifier
                .padding(top = 2.dp)
                .height(3.dp)
                .width(indicatorWidth)
                .clip(RoundedCornerShape(50))
                .background(if (isSelected) BuyLaterAccent else Color.Transparent),
        )
    }
}
```

> 注：需要确保图标和文字容器高度允许指示器显示；当前底部栏高度 72dp 足够。

### Step 3: 编译验证

Run:
```bash
java -jar gradle/wrapper/gradle-wrapper.jar compileDebugKotlin
```

Expected: BUILD SUCCESSFUL

---

## Task 5: 优化列表项动画

**Files:**
- Modify: `app/src/main/java/com/buylater/ui/wishlist/WishlistScreen.kt`
- Modify: `app/src/main/java/com/buylater/core/design/ProductRow.kt`

### Step 5.1: WishlistScreen 列表项动画

将第 121-130 行的 `items(products, key = { it.id }) { product -> ... }` 修改为：

```kotlin
items(
    items = products,
    key = { it.id },
) { product ->
    ProductRow(
        product = product,
        onClick = { onProductClick(product.id) },
        modifier = Modifier.animateItemPlacement(
            animationSpec = AnimationTokens.tweenEmphasized(),
        ),
    )
}
```

### Step 5.2: 为 ProductRow 添加进入动画包装

保持 `ProductRow` 内部不变，在 `WishlistScreen` 中为整个列表添加整体进入动画（可选）：

```kotlin
val listState = rememberLazyListState()

LazyColumn(
    state = listState,
    // ...
) {
    // ...
}
```

### Step 5.3: 编译验证

Run:
```bash
java -jar gradle/wrapper/gradle-wrapper.jar compileDebugKotlin
```

Expected: BUILD SUCCESSFUL

---

## Task 6: 首页 Section 错开进入动画

**Files:**
- Modify: `app/src/main/java/com/buylater/ui/home/HomeScreen.kt`
- Create: `app/src/main/java/com/buylater/core/design/animation/StaggeredVisibility.kt`

### Step 6.1: 创建 StaggeredVisibility.kt

```kotlin
package com.buylater.core.design.animation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun StaggeredVisibility(
    visible: Boolean,
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(AnimationTokens.tweenEmphasized()) +
            slideInVertically(
                initialOffsetY = { it / 4 },
                animationSpec = AnimationTokens.tweenEmphasized(),
            ),
    ) {
        content()
    }
}
```

### Step 6.2: 修改 HomeScreen

将每个 `item {}` 用 `StaggeredVisibility` 包装，例如：

```kotlin
item(key = "overview") {
    StaggeredVisibility(visible = true, index = 1) {
        OverviewCard(stats = uiState.overviewStats)
    }
}
```

对所有固定 section 都做类似包装。条件 section 使用 `visible = uiState.xxx.isNotEmpty()`：

```kotlin
if (uiState.priceReachedProducts.isNotEmpty()) {
    item(key = "price_reached") {
        StaggeredVisibility(visible = true, index = 2) {
            PriceReachedSection(...)
        }
    }
}
```

### Step 6.3: 编译验证

Run:
```bash
java -jar gradle/wrapper/gradle-wrapper.jar compileDebugKotlin
```

Expected: BUILD SUCCESSFUL

---

## Task 7: 优化卡片展开/折叠动画

**Files:**
- Modify: `app/src/main/java/com/buylater/ui/festival/FestivalPlanScreen.kt`

### Step 1: 添加 import

```kotlin
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.FastOutLinearInEasing
import com.buylater.core.design.animation.AnimationTokens
```

### Step 2: 修改 FestivalGroupList/CategoryGroupList/StatusGroupList

对每个展开指示器添加旋转动画：

```kotlin
val rotation by animateFloatAsState(
    targetValue = if (expanded) 180f else 0f,
    animationSpec = AnimationTokens.tweenEmphasized(),
    label = "expandRotation",
)
```

将 `Text(if (expanded) "▾" else "▸", ...)` 改为使用旋转的 `▸`：

```kotlin
Text(
    "▸",
    fontSize = 14.sp,
    color = BuyLaterMuted,
    modifier = Modifier.graphicsLayer { rotationZ = rotation },
)
```

修改 `AnimatedVisibility`：

```kotlin
AnimatedVisibility(
    visible = expanded,
    enter = expandVertically(
        animationSpec = tween(AnimationTokens.DurationSlow, easing = AnimationTokens.EasingEmphasized),
    ) + fadeIn(tween(AnimationTokens.DurationNormal)),
    exit = shrinkVertically(
        animationSpec = tween(AnimationTokens.DurationNormal, easing = FastOutLinearInEasing),
    ) + fadeOut(tween(AnimationTokens.DurationFast)),
) {
    // 内容
}
```

### Step 3: 编译验证

Run:
```bash
java -jar gradle/wrapper/gradle-wrapper.jar compileDebugKotlin
```

Expected: BUILD SUCCESSFUL

---

## Task 8: 优化空状态过渡

**Files:**
- Modify: `app/src/main/java/com/buylater/core/design/EmptyState.kt`

### Step 1: 添加 import

```kotlin
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.buylater.core.design.animation.AnimationTokens
```

### Step 2: 修改 EmptyState 组件

```kotlin
@Composable
fun EmptyState(
    icon: String,
    message: String,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = true,
        modifier = modifier,
        enter = fadeIn(AnimationTokens.tweenEmphasized()) + scaleIn(
            initialScale = 0.95f,
            animationSpec = AnimationTokens.tweenEmphasized(),
        ),
        exit = fadeOut(AnimationTokens.tweenStandard()),
    ) {
        val infiniteTransition = rememberInfiniteTransition(label = "float")
        val offsetY by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = -4f,
            animationSpec = infiniteRepeatable(
                animation = keyframes {
                    durationMillis = 2000
                    0f at 0
                    -4f at 1000
                    0f at 2000
                },
            ),
            label = "floatY",
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = icon,
                    fontSize = 48.sp,
                    modifier = Modifier.graphicsLayer { translationY = offsetY },
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 32.dp),
                )
            }
        }
    }
}
```

### Step 3: 编译验证

Run:
```bash
java -jar gradle/wrapper/gradle-wrapper.jar compileDebugKotlin
```

Expected: BUILD SUCCESSFUL

---

## Task 9: 详情页顶部栏滚动反馈

**Files:**
- Modify: `app/src/main/java/com/buylater/ui/detail/ProductDetailScreen.kt`

### Step 1: 添加 import

```kotlin
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import com.buylater.core.design.animation.AnimationTokens
```

### Step 2: 修改顶部栏

1. 将 `rememberScrollState()` 提升为一个变量：
```kotlin
val scrollState = rememberScrollState()
```

2. 在 `Column` 中使用该 scrollState：
```kotlin
Column(
    modifier = Modifier
        .weight(1f)
        .verticalScroll(scrollState),
) { /* ... */ }
```

3. 计算滚动进度：
```kotlin
val scrollProgress by remember {
    derivedStateOf {
        (scrollState.value / 20f).coerceIn(0f, 1f)
    }
}
val topBarElevation by animateDpAsState(
    targetValue = if (scrollProgress > 0f) 4.dp else 0.dp,
    animationSpec = AnimationTokens.tweenFast(),
    label = "topBarElevation",
)
val topBarAlpha by animateFloatAsState(
    targetValue = scrollProgress,
    animationSpec = AnimationTokens.tweenFast(),
    label = "topBarAlpha",
)
```

4. 顶部栏背景使用动态 Surface 颜色：
```kotlin
Box(
    modifier = Modifier
        .fillMaxWidth()
        .height(52.dp)
        .background(
            MaterialTheme.colorScheme.surface.copy(alpha = 0.95f * topBarAlpha + 0f)
                .takeIf { topBarAlpha > 0f } ?: BuyLaterCard,
        )
        // 如果需要阴影，用 Surface 包装：
        // .shadow(topBarElevation)
        .padding(horizontal = 8.dp),
) { /* ... */ }
```

> 更简洁做法：用 `Surface` 包裹顶部栏，设置 `shadowElevation = topBarElevation`，背景色为 `MaterialTheme.colorScheme.surface`。

### Step 3: 编译验证

Run:
```bash
java -jar gradle/wrapper/gradle-wrapper.jar compileDebugKotlin
```

Expected: BUILD SUCCESSFUL

---

## Task 10: 按钮点击反馈与选中动画

**Files:**
- Modify: `app/src/main/java/com/buylater/ui/add/AddProductSheet.kt`
- Modify: `app/src/main/java/com/buylater/core/design/FilterChipRow.kt`
- Modify: `app/src/main/java/com/buylater/ui/home/components/TodayFocusSection.kt`

### Step 10.1: AddProductSheet 类别/优先级选中动画

将类别选择 Column 的 `background` 和 `border` 改为使用 `animateColorAsState`：

```kotlin
val animatedBg by animateColorAsState(
    targetValue = if (selected) BuyLaterAccentBg else BuyLaterSurface,
    animationSpec = AnimationTokens.tweenFast(),
    label = "categoryBg",
)
val animatedBorder by animateColorAsState(
    targetValue = if (selected) BuyLaterAccent else Color.Transparent,
    animationSpec = AnimationTokens.tweenFast(),
    label = "categoryBorder",
)
val scale by animateFloatAsState(
    targetValue = if (selected) 1.02f else 1f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
    label = "categoryScale",
)

Column(
    modifier = Modifier
        .weight(1f)
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .border(BorderStroke(1.dp, animatedBorder), RoundedCornerShape(12.dp))
        .background(animatedBg, RoundedCornerShape(12.dp))
        .clickable { viewModel.onCategoryChange(cat) }
        .padding(...),
)
```

对优先级选项、冷静期选项、目标购物节选项做同样处理。

### Step 10.2: FilterChipRow 选中动画

```kotlin
val animatedBg by animateColorAsState(
    targetValue = if (selected) BuyLaterAccent else BuyLaterCard,
    animationSpec = AnimationTokens.tweenFast(),
    label = "chipBg",
)
val animatedBorder by animateColorAsState(
    targetValue = if (selected) BuyLaterAccent else BuyLaterInputBorder,
    animationSpec = AnimationTokens.tweenFast(),
    label = "chipBorder",
)
val scale by animateFloatAsState(
    targetValue = if (selected) 1.03f else 1f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
    label = "chipScale",
)
```

### Step 10.3: TodayFocusSection 决策按钮反馈

将 `DecisionButton` 的 `clickable` 替换为 `pressableScale`（Task 1 创建）：

```kotlin
Text(
    text = text,
    ...,
    modifier = modifier
        .clip(RoundedCornerShape(8.dp))
        .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
        .pressableScale(onClick = onClick)
        .padding(vertical = 6.dp),
)
```

### Step 10.4: 编译验证

Run:
```bash
java -jar gradle/wrapper/gradle-wrapper.jar compileDebugKotlin
```

Expected: BUILD SUCCESSFUL

---

## Task 11: 数字变化动画

**Files:**
- Create: `app/src/main/java/com/buylater/core/design/animation/AnimatedCount.kt`
- Modify: `app/src/main/java/com/buylater/ui/home/components/OverviewCard.kt`
- Modify: `app/src/main/java/com/buylater/ui/home/components/StatusSummaryGrid.kt`

### Step 11.1: 创建 AnimatedCount.kt

```kotlin
package com.buylater.core.design.animation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle

@Composable
fun AnimatedCount(
    count: Int,
    style: TextStyle,
    modifier: Modifier = Modifier,
    durationMillis: Int = 400,
) {
    val animatedCount by animateIntAsState(
        targetValue = count,
        animationSpec = tween(durationMillis, easing = FastOutSlowInEasing),
        label = "animatedCount",
    )

    Text(
        text = animatedCount.toString(),
        style = style,
        modifier = modifier,
    )
}
```

### Step 11.2: 修改 OverviewCard

将 `Text(text = value.toString(), ...)` 替换为：

```kotlin
AnimatedCount(
    count = value,
    style = MaterialTheme.typography.displayLarge.copy(
        fontSize = 28.sp,
        fontWeight = FontWeight.Bold,
        color = color,
    ),
)
```

### Step 11.3: 修改 StatusSummaryGrid

将数字 `Text("$count", ...)` 替换为：

```kotlin
AnimatedCount(
    count = count,
    style = MaterialTheme.typography.headlineMedium.copy(
        fontSize = 24.sp,
        fontWeight = FontWeight.SemiBold,
        color = Color(status.color).copy(alpha = 0.85f),
    ),
)
```

### Step 11.4: 编译验证

Run:
```bash
java -jar gradle/wrapper/gradle-wrapper.jar compileDebugKotlin
```

Expected: BUILD SUCCESSFUL

---

## Task 12: 详情页骨架屏

**Files:**
- Create: `app/src/main/java/com/buylater/core/design/Placeholder.kt`
- Modify: `app/src/main/java/com/buylater/ui/detail/ProductDetailScreen.kt`

### Step 12.1: 创建 Placeholder.kt

```kotlin
package com.buylater.core.design

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun Placeholder(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(8.dp),
    baseColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    highlightColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
) {
    val infiniteTransition = rememberInfiniteTransition(label = "placeholderShimmer")
    val translateAnim by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "placeholderTranslate",
    )

    val brush = Brush.linearGradient(
        colors = listOf(baseColor, highlightColor, baseColor),
        start = Offset(translateAnim - 200, 0f),
        end = Offset(translateAnim, 0f),
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(brush),
    )
}
```

### Step 12.2: 创建 ProductDetailSkeleton 组件

在 `ui/detail/components/ProductDetailSkeleton.kt`：

```kotlin
package com.buylater.ui.detail.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.buylater.core.design.Placeholder

@Composable
fun ProductDetailSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Hero icon
        Placeholder(modifier = Modifier.size(72.dp), shape = RoundedCornerShape(18.dp))
        // Title
        Placeholder(modifier = Modifier.size(width = 180.dp, height = 24.dp))
        // Chips
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Placeholder(modifier = Modifier.size(width = 60.dp, height = 20.dp), shape = RoundedCornerShape(50))
            Placeholder(modifier = Modifier.size(width = 80.dp, height = 20.dp), shape = RoundedCornerShape(50))
        }
        // Cards
        repeat(3) {
            Placeholder(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                shape = RoundedCornerShape(20.dp),
            )
        }
    }
}
```

### Step 12.3: 修改 ProductDetailScreen 加载状态

将当前 `CircularProgressIndicator` 替换为 `ProductDetailSkeleton`：

```kotlin
if (uiState.isLoading) {
    ProductDetailSkeleton(
        modifier = Modifier
            .fillMaxSize()
            .weight(1f),
    )
}
```

### Step 12.4: 编译验证

Run:
```bash
java -jar gradle/wrapper/gradle-wrapper.jar compileDebugKotlin
```

Expected: BUILD SUCCESSFUL

---

## Task 13: 可访问性改进

**Files:**
- Modify: `app/src/main/java/com/buylater/ui/shared/navigation/MainScaffold.kt`
- Modify: `app/src/main/java/com/buylater/core/design/ProductRow.kt`
- Modify: `app/src/main/java/com/buylater/ui/home/HomeScreen.kt`（section）

### Step 13.1: 底部导航 contentDescription

将 `Image` 的 `contentDescription = tab.title` 改为包含选中状态：

```kotlin
Image(
    painter = painterResource(id = tab.icon),
    contentDescription = "${tab.title}${if (isSelected) "，已选中" else ""}",
    // ...
)
```

### Step 13.2: ProductRow 语义

在 `ProductRow` 的 `Row` 上添加：

```kotlin
Row(
    modifier = Modifier
        .fillMaxWidth()
        .clickable(onClick = onClick)
        .semantics { role = Role.Button }
        .padding(vertical = 12.dp),
)
```

确保 import `androidx.compose.ui.semantics.Role` 和 `semantics`。

### Step 13.3: 编译验证

Run:
```bash
java -jar gradle/wrapper/gradle-wrapper.jar compileDebugKotlin
```

Expected: BUILD SUCCESSFUL

---

## Task 14: 暗色模式组件颜色迁移

**Files:**
- Modify: `app/src/main/java/com/buylater/ui/detail/ProductDetailScreen.kt`
- Modify: `app/src/main/java/com/buylater/ui/add/AddProductSheet.kt`
- Modify: `app/src/main/java/com/buylater/ui/festival/FestivalPlanScreen.kt`

### Step 14.1: ProductDetailScreen

- 顶部栏背景：`BuyLaterCard` → `MaterialTheme.colorScheme.surface`
- 底部操作栏 `Surface` 的 `color`：`BuyLaterCard` → `MaterialTheme.colorScheme.surface`
- 加载骨架屏背景：确保使用 `MaterialTheme.colorScheme.surface`

### Step 14.2: AddProductSheet

- `ModalBottomSheet` 的容器颜色默认跟随 theme，无需硬编码。
- `OutlinedTextFieldDefaults.colors` 中 `focusedContainerColor` 和 `unfocusedContainerColor` 改用 `MaterialTheme.colorScheme.surface` 和 `surfaceVariant`。

### Step 14.3: FestivalPlanScreen

- 概览卡片背景 `BuyLaterCard` → `MaterialTheme.colorScheme.surface`
- 卡片容器 `BuyLaterCard` → `MaterialTheme.colorScheme.surface`
- 分段选择器背景 `BuyLaterSurface` → `MaterialTheme.colorScheme.surfaceVariant`

### Step 14.4: 编译验证

Run:
```bash
java -jar gradle/wrapper/gradle-wrapper.jar compileDebugKotlin
```

Expected: BUILD SUCCESSFUL

---

## Task 15: 最终集成验证

### Step 1: 全量编译

Run:
```bash
java -jar gradle/wrapper/gradle-wrapper.jar compileDebugKotlin
```

Expected: BUILD SUCCESSFUL

### Step 2: 构建 Debug APK

Run:
```bash
java -jar gradle/wrapper/gradle-wrapper.jar assembleDebug
```

Expected: BUILD SUCCESSFUL，APK 位于 `app/build/outputs/apk/debug/app-debug.apk`

### Step 3: 运行时检查清单

- [ ] 首页各 section 有错开进入动画
- [ ] Tab 切换为淡入淡出，详情页从右侧滑入、返回时向左滑出
- [ ] 底部导航切换有指示器和轻微振动
- [ ] 想买清单筛选/排序时列表项平滑移动
- [ ] 购物节卡片展开/折叠有旋转箭头和展开动画
- [ ] 空状态有淡入缩放和图标浮动
- [ ] 详情页滚动时顶部栏出现阴影
- [ ] AddProductSheet 中类别/优先级选中时有颜色+缩放动画
- [ ] 概览卡片和状态网格数字变化时滚动
- [ ] 详情页加载时显示骨架屏
- [ ] 暗色模式下颜色协调
- [ ] 屏幕阅读器能读出底部导航选中状态

---

## 回滚策略

1. **单文件回滚**：每个 Task 改动独立，可 `git checkout <file>` 回滚。
2. **整体回滚**：所有改动提交在一个 feature 分支，可直接丢弃分支。
3. **动画性能问题**：若列表卡顿，优先移除 `StaggeredVisibility` 和列表项进入动画，保留 `animateItemPlacement`。
4. **暗色模式问题**：若某组件颜色异常，临时恢复为该组件使用硬编码原始色板颜色。

---

## 依赖关系图

```
Task 1 (动画工具)
  ├── Task 4 (底部导航使用 AnimationTokens)
  ├── Task 5 (列表动画)
  ├── Task 6 (StaggeredVisibility)
  ├── Task 7 (卡片展开)
  ├── Task 8 (空状态)
  ├── Task 9 (顶部栏)
  ├── Task 10 (按钮反馈)
  └── Task 11 (数字动画)
Task 2 (暗色模式颜色)
  └── Task 14 (组件颜色迁移)
Task 3 (页面过渡) ── 独立
Task 12 (骨架屏) ── 依赖 Task 1 的 Placeholder
Task 13 (可访问性) ── 独立
```

建议实施顺序：1 → 2 → 3 → 4 → 5 → 6 → 7 → 8 → 9 → 10 → 11 → 12 → 13 → 14 → 15
