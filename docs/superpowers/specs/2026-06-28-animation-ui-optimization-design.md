# BuyLater 动画与 UI 交互优化设计文档

## 背景与目标

当前 BuyLater App 的动画基础已有（使用 `AnimatedVisibility`、`animateColorAsState`、`animateFloatAsState`），但缺乏系统性的动画编排和一致性。本次优化目标：

1. 提升页面切换、列表、按钮等核心交互的流畅感与反馈感。
2. 建立统一的动画语言（时长、缓动、缩放、进入/退出模式）。
3. 改善暗色模式与可访问性体验。
4. 保持改动范围可控，不引入新的架构依赖。

## 设计原则

- **克制**：动画服务于交互，不炫技。
- **一致性**：相类型的动画使用相同的时长与缓动。
- **响应性**：所有可点击元素都应有即时反馈。
- **可访问性**：动画不遮挡信息，支持减少动画偏好。

## 动画令牌

| 令牌 | 值 | 用途 |
|------|-----|------|
| `DurationFast` | 150ms | 按钮按下、颜色切换、Chip 选中 |
| `DurationNormal` | 250ms | 页面淡入淡出、导航切换、卡片展开 |
| `DurationSlow` | 350ms | 列表项进入、Sheet 滑入、空状态过渡 |
| `EasingStandard` | `FastOutSlowInEasing` | 进入动画 |
| `EasingEmphasized` | `EaseOutCubic` | 展开、缩放 |
| `PressScale` | 0.97f | 按钮按下缩放 |
| `NavIconScale` | 1.15f | 底部导航选中缩放（保持现有） |

## 优化项

### 1. 页面/路由过渡动画

**文件**：`ui/shared/navigation/MainScaffold.kt`

**当前**：所有页面统一 `fadeIn(tween(250))` / `fadeOut(tween(250))`。

**设计**：
- Tab 之间（首页 ↔ 想买清单 ↔ 信息汇总）：保持 `fadeIn` / `fadeOut`，时长 250ms。
- 从列表进入详情页：
  - 进入：`slideInHorizontally { it } + fadeIn`
  - 退出：`slideOutHorizontally { -it } + fadeOut`
  - Pop 返回：反向滑动
- 为所有路由补充 `popEnterTransition` 和 `popExitTransition`。

### 2. 底部导航反馈

**文件**：`ui/shared/navigation/MainScaffold.kt`

**当前**：图标缩放 + 颜色过渡，无涟漪，无触觉反馈，无选中指示器。

**设计**：
- 保留现有缩放与颜色动画。
- 添加选中指示器：选中项下方显示 4dp 宽、3dp 高的圆角短横线，颜色为 `BuyLaterAccent`。
- 切换时触发 `HapticFeedbackType.TextHandleMove`（轻微）。
- 恢复 `indication`：使用 `LocalIndication` 默认 ripple，或自定义轻量 ripple。

### 3. 列表项动画

**文件**：`ui/wishlist/WishlistScreen.kt`、`ui/home/HomeScreen.kt`

**当前**：`LazyColumn` items 无动画，筛选/排序时位置突变。

**设计**：
- `WishlistScreen` 的 `items(products, key = { it.id })` 添加 `Modifier.animateItemPlacement()`。
- 列表整体加载时，为每个 item 添加错开进入动画：
  - `slideInVertically(initialOffsetY = { it / 2 }) + fadeIn`
  - 错开延迟 30ms
- `HomeScreen` 各 section 也添加 `AnimatedVisibility` 进入/退出（`fadeIn` + `slideInVertically`）。

### 4. 暗色模式与颜色系统

**文件**：`core/theme/Color.kt`、`core/theme/Theme.kt`、各 Screen/组件

**当前**：组件大量使用硬编码主题色，`DarkColorScheme` 映射不完整。

**设计**：
- 保持 `Color.kt` 中的命名颜色作为"原始色板"。
- 组件应优先读取 `MaterialTheme.colorScheme`，而非直接使用原始色板。
- 扩展 `Theme.kt` 的 `DarkColorScheme`：
  - `surfaceVariant = Color(0xFF2C2C2E)`
  - `primaryContainer = BuyLaterAccent.copy(alpha = 0.2f)`
  - `error = BuyLaterDestructive`
  - `errorContainer = BuyLaterDestructive.copy(alpha = 0.2f)`
- 对 `ProductDetailScreen`、`AddProductSheet`、`FestivalPlanScreen` 中仍使用 `BuyLaterCard` / `BuyLaterSurface` 等硬编码的地方，改用 `MaterialTheme.colorScheme.surface` / `background` / `surfaceVariant`。
- 状态色（`StatusWant`、`StatusCooling` 等）在暗色模式下自动降低亮度：通过为每个状态色提供 dark variant，或在组件中根据 `isSystemInDarkTheme()` 调整。

### 5. 按钮点击反馈

**文件**：`ui/add/AddProductSheet.kt`、`ui/home/components/TodayFocusSection.kt`、`core/design/FilterChipRow.kt`

**当前**：大量 `clickable` 未配置 `interactionSource` / `indication`。

**设计**：
- 为所有自定义可点击元素添加 `LocalIndication` ripple（除非设计明确不需要）。
- 对主要操作按钮（保存、购买、放弃）添加按压缩放：
  - 使用 `Modifier.pointerInput` 或包装 `Button` 的 `scale`。
  - 更简单方案：用 `LocalIndication` + `Button` 默认 ripple。
- 对类别网格、Chip、优先级选项等选中项添加：
  - `animateColorAsState` 背景/边框过渡
  - `animateFloatAsState` 轻微缩放（选中时 1.0 → 1.02）

### 6. 卡片展开/折叠动画

**文件**：`ui/festival/FestivalPlanScreen.kt`

**当前**：`AnimatedVisibility(visible = expanded)` 使用默认动画。

**设计**：
- 自定义 `AnimatedVisibility`：
  - `enter = expandVertically(tween(300, easing = EaseOutCubic)) + fadeIn(tween(200))`
  - `exit = shrinkVertically(tween(250, easing = FastOutLinearInEasing)) + fadeOut(tween(150))`
- 展开箭头 `▾`/`▸` 使用 `animateFloatAsState` 旋转 90°。

### 7. 空状态过渡

**文件**：`core/design/EmptyState.kt`、`ui/wishlist/WishlistScreen.kt`

**当前**：空状态直接显示。

**设计**：
- `EmptyState` 组件外层使用 `AnimatedVisibility`：
  - `enter = fadeIn(tween(300)) + scaleIn(initialScale = 0.95f, animationSpec = tween(300))`
  - `exit = fadeOut(tween(200))`
- 图标添加轻微浮动动画（`animateFloatAsState` 上下 4dp，循环）。

### 8. 详情页顶部栏滚动反馈

**文件**：`ui/detail/ProductDetailScreen.kt`

**当前**：顶部栏固定，滚动无变化。

**设计**：
- 使用 `rememberScrollState` 监听滚动位置。
- 顶部栏背景从透明渐变到 `MaterialTheme.colorScheme.surface`。
- 当滚动超过 20dp 时，显示底部阴影（`elevation` 从 0 到 4dp）。
- 标题保持居中，不缩放（避免 iOS 风格顶部栏复杂化）。

### 9. 下拉菜单动画

**文件**：`ui/wishlist/WishlistScreen.kt`、`ui/detail/ProductDetailScreen.kt`

**当前**：`DropdownMenu` 默认动画。

**设计**：
- 保持使用 `DropdownMenu`（Material3 默认动画已足够）。
- 对自定义菜单或复杂菜单，可考虑 `AnimatedVisibility` 自定义。
- 本次优化暂不替换为自定义实现。

### 10. 加载状态

**文件**：`ui/detail/ProductDetailScreen.kt`

**当前**：仅 `CircularProgressIndicator`。

**设计**：
- 详情页使用内容骨架屏：顶部 72dp 图标占位 + 标题占位 + 3-4 行信息卡片占位。
- 骨架屏使用 `Placeholder` 风格（浅灰背景 + shimmer 渐变动画）。
- 首页、清单页保留 `CircularProgressIndicator` 或加文字提示。

### 11. 数字变化动画

**文件**：`ui/home/components/OverviewCard.kt`、`ui/home/components/StatusSummaryGrid.kt`

**当前**：数字直接变化。

**设计**：
- 使用 `animateIntAsState` 实现数字从旧值滚动到新值。
- 时长 400ms，缓动 `FastOutSlowInEasing`。

### 12. 首页区块错开进入

**文件**：`ui/home/HomeScreen.kt`

**当前**：所有 section 同时出现。

**设计**：
- 为每个 `item(key = ...)` 添加 `AnimatedVisibility`：
  - `enter = fadeIn(tween(300)) + slideInVertically(initialOffsetY = { it / 4 })`
  - 错开延迟 50ms × index
- 使用 `derivedStateOf` 避免每次重组都重新计算动画。

### 13. 状态切换微交互

**文件**：`ui/add/AddProductSheet.kt`、`core/design/FilterChipRow.kt`

**当前**：选中状态只有颜色和边框变化。

**设计**：
- 背景色使用 `animateColorAsState`。
- 选中时轻微缩放 1.02（`animateFloatAsState`，spring 动画）。
- 边框宽度从 0dp 到 1.5dp 过渡。

### 14. 可访问性

**文件**：多处

**设计**：
- 为所有无文本图标添加 `contentDescription`。
- 底部导航图标描述包含选中状态："首页，已选中"。
- 可点击卡片使用 `semantics { role = Role.Button }`。
- 确保点击目标 ≥ 48dp。
- 提供"减少动画"开关（可选，本次可先检测 `WindowManager` 的动画缩放设置，暂不实现设置页开关）。

## 不包含在本次优化中

- 共享元素过渡（需要 Compose 1.7+ 的 Shared Element API，当前 BOM 2024.06.00 可能不支持或支持有限）。
- 手势返回（需 Accompanist 或新 Navigation 版本支持，超出本次范围）。
- 全新设计系统（本次是在现有基础上优化，不重做视觉）。

## 验证方式

1. 编译：`java -jar gradle/wrapper/gradle-wrapper.jar compileDebugKotlin`
2. 构建 APK：`java -jar gradle/wrapper/gradle-wrapper.jar assembleDebug`
3. 运行时检查：
   - 页面切换是否有方向感
   - 底部导航切换是否有指示器和触觉反馈
   - 列表加载/筛选是否有平滑动画
   - 购物节卡片展开/折叠是否流畅
   - 暗色模式下颜色是否协调
   - 详情页滚动时顶部栏是否有阴影

## 风险

- 动画代码增加可能导致列表滚动性能下降，需用 `derivedStateOf` 和 `remember` 优化。
- 暗色模式颜色替换范围大，需逐个页面验证。
- 底部导航添加 `HapticFeedback` 需要权限？不需要，但需在支持振动的设备上测试。
