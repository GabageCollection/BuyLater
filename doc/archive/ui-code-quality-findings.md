# BuyLater — UI 层代码审查报告（简化 / 优化）

审查范围：`android/app/src/main/java/com/buylater/ui/`（33 个文件，7,733 行）+ `app/src/test/java/com/buylater/ui/`。
方式：全量通读 + 全树 grep 验证调用点。所有"未使用"结论均已 grep 验证。

统计基线（本报告引用的行数）：
- `ui/add/AddProductSteps.kt` 578 行、`ui/detail/ProductDetailScreen.kt` 489 行、`ui/shared/navigation/MainScaffold.kt` 471 行、`ui/home/components/HomeSections.kt` 458 行。
- UI 层共 **52 处 `Modifier.clickable`，0 处 `pressableClickable`**（19 个文件）。

---

## F1. 智能分组逻辑重复实现两份（WishlistViewModel ↔ ListDetailScreen）

- **位置**：`ui/wishlist/WishlistViewModel.kt:146-157`（`computeGroupedProducts`）与 `ui/wishlist/ListDetailScreen.kt:341-352`（`groupProductsForList`）
- **问题**：两个函数逐行等价，仅局部变量名不同（`filtered` / `products`）。都是"建 `SmartGroup.entries` 桶 → 遍历商品按 `getSmartGroups` 入桶 → 每组 `sortedByDescending { updatedAt }`"。同一套业务分组规则在 UI 层存在两份实现，任何分组规则调整都要改两处，且两者互相不可见（一个在 ViewModel，一个在 Screen 文件底部）。
- **建议**：把纯函数提取到 domain（与 `getSmartGroups` 同包），两边共用：
  ```kotlin
  // domain/model/SmartGroups.kt
  fun groupProductsBySmartGroup(products: List<Product>): Map<SmartGroup, List<Product>> {
      val groups = SmartGroup.entries.associateWith { mutableListOf<Product>() }
      products.forEach { p -> getSmartGroups(p).forEach { groups[it]?.add(p) } }
      return SmartGroup.entries.associateWith { g ->
          groups.getValue(g).sortedByDescending { it.updatedAt }
      }
  }
  ```
  然后 `WishlistViewModel.withDerived()` 调它，`ListDetailScreen:49` 改成 `remember(products) { groupProductsBySmartGroup(products) }`。`computeGroupedProducts` 的 `(groups[group] ?: emptyList())` 与 `groups[group]?.add` 的 `?.` 兜底也随之消失。
- **影响**：删除 12 行重复实现 + 去掉 `?: emptyList()` 空安全噪音；单点可测（domain 已有 `SmartGroupsTest`）；消除"两处分组结果可能不一致"的隐患。低成本 / 低风险。

---

## F2. `ReviewStats` 统计公式在两个 ViewModel 中逐字复制

- **位置**：`ui/home/HomeViewModel.kt:56-74` 与 `ui/festival/FestivalPlanViewModel.kt:65-75`
- **问题**：同一套 6 个统计量（`purchasedCount` / `purchasedTotal` / `abandonedCount` / `abandonedTotalSaved` / `priceReachedCount` / `coolingAbandonedCount`）在两个 ViewModel 里用完全相同的表达式各算一遍：
  ```kotlin
  // HomeViewModel.kt:67-74  ≡  FestivalPlanViewModel.kt:68-75
  purchasedTotal   = bought.sumOf { it.purchasedPrice ?: it.currentPrice ?: 0.0 }
  abandonedTotalSaved = abandoned.sumOf { it.currentPrice ?: 0.0 }
  priceReachedCount   = products.count { it.isPriceReached }
  ```
  更糟的是 domain 已有 `HomeSections.decisionReview`（`domain/model/HomeSections.kt:52-56, 96-107`）在算 `boughtCount`/`abandonedCount`/`stillWaitingCount`，是**第三套**部分重叠的聚合。三处口径漂移时（比如放弃金额该取 `currentPrice` 还是 `targetPrice`）首页与信息汇总页会显示不同数字。
- **建议**：在 domain 提取一个纯函数，UI 层只做映射：
  ```kotlin
  // domain/model/ReviewStats.kt（或 usercase）
  fun computeReviewStats(products: List<Product>): ReviewStats
  ```
  两个 ViewModel 各删约 8 行，`ReviewStats` data class 从 `ui/festival` 移到 domain（现在 `HomeUiState` 反向 import `com.buylater.ui.festival.ReviewStats`，见 `HomeViewModel.kt:14`，是 UI 包内跨模块依赖的坏味道）。
- **影响**：删除约 16 行重复逻辑；`com.buylater.ui.home → com.buylater.ui.festival` 的横向依赖消失；首页与信息汇总页统计永久一致。低成本 / 中价值。

---

## F3. `ProductFilterPanel`：未使用参数 + 5 组复制粘贴的 chip 行

- **位置**：`ui/wishlist/ProductFilterPanel.kt:239-265`（`FilterChip`）、`110-212`（5 个 `FilterGroup` 块）
- **问题 A（死参数）**：`FilterChip` 的 `color` 参数被 `@Suppress("UNUSED_PARAMETER")` 显式标注为未使用（第 242 行），说明作者知道它没用。但 3 个调用点仍在为它计算并传值：第 117 行 `val listColor = parseColorHex(list.colorHex)`（唯一用途就是喂给这个死参数），第 137、159、201 行传 `AppFgMuted`。`parseColorHex` 因此在这个文件里是纯开销。
- **问题 B（重复结构）**：`FilterGroup { FlowRow(spacedBy(8.dp) x2) { FilterChip(...) } }` 这一模板重复 5 次（清单 / 状态 / 优先级 / 价格 / 购物节），共约 100 行，唯一差异是"数据源 + 选中判断 + label 取值"。
- **建议**：
  1. 删除 `FilterChip` 的 `color` 参数、第 117 行的 `parseColorHex` 调用，以及第 242 行的 `@Suppress`。
  2. 抽一个泛型化的行组件：
     ```kotlin
     @Composable
     private fun <T> ChipRow(
         title: String,
         options: List<T>,
         selected: T?,          // null 表示"全部"
         allLabel: String = "全部",
         label: (T) -> String,
         onSelected: (T?) -> Unit,
     ) { FilterGroup(title) { FlowRow(...) { FilterChip(allLabel, selected == null) { onSelected(null) }; options.forEach { o -> FilterChip(label(o), selected == o) { onSelected(o) } } } } }
     ```
     5 个块各压缩成 1 个调用。状态/优先级/购物节三个块形状完全一致；价格块（无"全部"项）用 `options = PriceRangeFilter.entries.let { ... }` 即可覆盖。
- **影响**：约 -70 行；消除一处"传了但被静默丢弃"的误导性 API。低成本 / 中价值。

---

## F4. `EditField` / `ClaudeTextField` 与 `EditPill` / `SelectablePill` 是重复实现

- **位置**：
  - `ui/detail/components/EditSheetComponents.kt:49-115`（`EditField`，67 行）vs `ui/add/AddSheetComponents.kt:147-215`（`ClaudeTextField`，69 行）
  - `ui/detail/components/EditSheetComponents.kt:118-139`（`EditPill`）vs `ui/add/AddSheetComponents.kt:262-292`（`SelectablePill`）
  - `ui/detail/components/EditSheetComponents.kt:142-167`（`EditSaveButton`）vs `ui/add/AddSheetComponents.kt:218-258`（`PrimaryButton`）
- **问题（逐行比对结论）**：
  - `EditField` 与 `ClaudeTextField` **函数体逐行相同**：同样的 `Column → Box(heightIn(min=64.dp) → clip → background(AppCardBg) → border(1.dp, if(isError) AppAccentStrong else AppBorder) → padding(20.dp, 4.dp))`、同样的 `TextFieldDefaults.colors(all Transparent)` 六项、同样的 `textStyle = LocalTextStyle.current.copy(16.sp, AppFg, lineHeight 24.sp)`、同样的错误文案分支。**唯一差异**是圆角：`EditField` 用 `PillCorner`，`ClaudeTextField` 用 `InputCorner`，而 `AddSheetComponents.kt:59` 写着 `internal val InputCorner = PillCorner` —— 两者其实是同一个值。
  - `EditPill` 与 `SelectablePill` 的 `Row` 修饰符链完全相同（16.dp 圆角、`if(selected) AppFg else AppCardBg`、同 border、同 clickable(指示器 null)、同 padding），`SelectablePill` 只多一个按压缩放动画。
  - `EditSaveButton` 与 `PrimaryButton` 都是"56.dp 高 + 圆角 + `AppFg/AppDisabledBg` + 居中 Text"，只差按压缩放与圆角常量（20.dp vs `ButtonCorner`=20.dp，见 `AddSheetComponents.kt:60`）。
  - 结果：**同一个 App 里存在两套视觉完全一致的输入组件库**，分属两个包，改设计要改两处。
- **建议**：保留 `AddSheetComponents.kt` 一版（它已有按压反馈），把 `EditConditionsSheet` 的 5 个调用点改为 `ClaudeTextField` / `SelectablePill` / `PrimaryButton`，删除 `EditSheetComponents.kt` 中的 `EditField`(67) + `EditPill`(22) + `EditSaveButton`(26) = **115 行**。文件随之从 167 行缩到约 52 行以下，可直接并入 `AddSheetComponents.kt` 或提到 `core/design/`。若担心跨 feature 依赖，把三者提升到 `core/design/AppTextField.kt` 更合适（`EditConditionsSheet.kt:49-51` 已经是跨包 import）。
- **影响**：删除 115 行整文件；视觉一致性由单一实现保证；`AddProductSheet` 与 `EditConditionsSheet` 的"风格保持一致"注释（`EditConditionsSheet.kt:56`）从承诺变成编译期事实。中低成本 / 高价值。

---

## F5. `ProductDetailScreen`：3 个 AlertDialog + 重复的取消按钮 / 双份 `OutlinedTextField` 骨架

- **位置**：`ui/detail/ProductDetailScreen.kt:380-409`（放弃）、`412-464`（已购买）、`467-486`（删除）
- **问题**：
  1. 三个 `AlertDialog` 的 `dismissButton` 完全一样：`TextButton(onClick = viewModel::toggleXxx) { Text("取消") }`。
  2. 两个输入型弹窗各自重复"`OutlinedTextField` + `RoundedCornerShape(12.dp)` + `Text("\"错误\"", 12.sp, AppAccentStrong)`"骨架（386-393 与 426-442）。
  3. `showBuyDialog` 分支里 `var actualPriceText by remember {...}` / `var priceError by remember {...}`（413-414）声明在 `if` 内 —— 每次该分支重组都是新的 `remember` 槽位，与 ViewModel 状态混用（`showDeleteConfirm` 等 3 个弹窗开关在 VM，输入内容在 Composable）。
  4. 489 行的单文件里，`ProductDetailScreen` 一个 composable 从 49 行跨到 487 行，承担顶栏、滚动内容、5 张 SectionCard、3 个弹窗。文件末尾的注释 `// ===== 底部动态操作栏 =====`（489 行）指向的代码根本不在这个文件里（`DetailActionBar` 在 `components/DetailComponents.kt:48`），是残留。
- **建议**：
  - 抽 `@Composable private fun ConfirmDialog(title: String, text: String, confirmLabel: String, onConfirm: () -> Unit, onDismiss: () -> Unit)` 统一 3 处，`dismissButton` 只写一次。
  - 把"为什么想买 / 什么时候该买 / 所属清单 / 标签与备注 / 记录"5 个 `SectionCard` 各自抽成 `@Composable private fun XxxSection(product, ...)`，主 composable 只留骨架（预计从 489 行降到约 250 行 + 5 个 40 行小函数）。
  - 两个输入弹窗的输入态改由 VM 持有（见 F13 状态建模），或抽 `InputDialog` 组件。
  - 删除 489 行残留注释。
- **影响**：-80 行左右，主 composable 可读性显著改善；弹窗样式集中一处。中成本 / 中价值。

---

## F6. `AddProductSteps.kt`（578 行）：同一段"标签+输入"模板重复 10 次

- **位置**：`ui/add/AddProductSteps.kt:188-557`
- **问题**：如下完全相同的 9 行模板出现 **10 次**（价格 189、购物节 224、提醒日期 258、商品类型 348、优先级 394、冷静期 420、加入清单 451、标签 487、系列名称 501、购买平台 515、商品链接 529、备注 543 —— 实为 12 次）：
  ```kotlin
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(text = "XXX", style = MaterialTheme.typography.bodyMedium,
           fontWeight = FontWeight.Medium, color = AppFg)
      <输入控件>
  }
  ```
  另有 6 处 `SelectablePill { Text(label, 13.sp, fontWeight = if (selected) Medium else Normal, color = if (selected) AppCardBg else AppFg) }` 的重复内容块（237-253、361-371、404-415、435-445、465-481）。
- **建议**：加两个本地组件，直接删掉约 90 行：
  ```kotlin
  @Composable private fun FieldLabel(text: String, content: @Composable ColumnScope.() -> Unit) =
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = AppFg)
          content()
      }

  @Composable private fun RowScope.PillLabel(selected: Boolean, text: String) =
      Text(text, fontSize = 13.sp,
           fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
           color = if (selected) AppCardBg else AppFg)
  ```
  调用点变成 `FieldLabel("标签") { ClaudeTextField(...) }` / `SelectablePill(...) { PillLabel(selected, category.displayName) }`。
- **影响**：-90 行（578 → 约 490）；同时它是 F4 的统一组件库的天然消费者。中低成本。

---

## F7. 列表头部/分组渲染在两处重复（WishlistScreen ↔ ListDetailScreen）

- **位置**：
  - `ui/wishlist/WishlistScreen.kt:232-297` 与 `ui/wishlist/ListDetailScreen.kt:135-177`：几乎相同的 `LazyColumn { SmartGroup.entries.forEach { 空组跳过 → item("header_$group") → if(expanded) items(...) { ProductRow + Spacer(12.dp) } } item("bottom_spacer") }`。
  - `ui/wishlist/ListDetailScreen.kt:298-336` 的 `private fun GroupHeader` 与 `ui/wishlist/components/WishlistSections.kt:167-224` 的 `internal fun GroupHeader` 是同一个组件：文字、字号、`"${count} 件 · ${group.description}"`、卡片修饰符全部一致，**只差箭头实现** —— 前者用 `if (expanded) KeyboardArrowUp else KeyboardArrowDown` 硬切换，后者用 `animateFloatAsState` 旋转 + 额外的 `AnimatedVisibility` 空 Spacer（213-223 行）。
  - "所属清单计数"逻辑也重复：`WishlistViewModel.kt:205-207`（`listProductCounts`）与 `ListDetailScreen.kt:122`（`products.sumOf { it.currentPrice ?: 0.0 }` + `ListInfoHeader` 的预算百分比）。
- **建议**：`ListDetailScreen` 删除私有 `GroupHeader`（39 行），改用 `components` 里带旋转动画的那一版；进一步把"分组商品列表"抽成 `@Composable fun GroupedProductList(groups, expandedGroups, onToggleGroup, onProductClick)`，两处共用。`WishlistSections.GroupHeader` 末尾那段只为撑开 4.dp 的 `AnimatedVisibility`（213-223）可直接删掉，改用 `Spacer(Modifier.height(if (expanded) 4.dp else 0.dp))` 或交给 `verticalArrangement`。
- **影响**：-40 行整段删除 + 头部渲染单点维护；顺手修掉两个页面箭头动画不一致的视觉瑕疵。低成本 / 中价值。

---

## F8. `ProductDetailScreen`：`collectAsState` 与 `derivedStateOf` 的 `remember` 用法

- **位置**：`ui/detail/ProductDetailScreen.kt:58-62`、`70-73`、`76`、`291-295`
- **问题**：
  1. 第 58-62 行 `val scrollProgress by remember { derivedStateOf { (scrollState.value / 20f).coerceIn(0f,1f) } }` 结果正确（`scrollState` 是稳定对象），但 `/ 20f` 是魔法数，且 `scrollState.value` 已经是像素值 —— 语义是"滚动 20px 后顶栏出阴影"，应命名常量或直接 `scrollState.value > 0`（配合 `animateDpAsState` 已有过渡）。
  2. 第 71-73 行 `LaunchedEffect(Unit) { viewModel.events.collect { snackbarHostState.showSnackbar(it) } }`：`collect` 是挂起阻塞式，`showSnackbar` 返回后才继续收集。这是**期望行为**（串行展示），但同一个 `Unit` key 的 `LaunchedEffect` 在 navigation 重建（如 `editMode` 切换导致的重组不会重建，但进程恢复会）后会重启；`extraBufferCapacity = 1` 的 `MutableSharedFlow`（`ProductDetailViewModel.kt:49`）在收集者缺失期间只缓存 1 条，快速连续操作会丢事件。建议 `_events` 改 `Channel(Channel.BUFFERED)` + `receiveAsFlow()`，语义更明确。
  3. 第 76 行 `remember(product) { product?.let { getAvailableActions(it) } ?: emptyList() }` 是正确的，但如果 `Product` 里含 `List` 字段（`tags`/`listIds`/`purchaseStrategy` 都是 `List`），data class 的 `equals` 逐元素比较，每次 DB 发射都会重新计算 —— 这是可接受的。
  4. 第 291-295 行 `remember(product.listIds, uiState.availableLists)` 用的是两个 key，正确。
- **建议**：第 58-62 行提到文件级 `private const val TOP_BAR_SHADOW_SCROLL_PX = 20f` 并加注释；`_events` 换 `Channel`。
- **影响**：删掉 1 处魔法数、修掉"连续点击只看到一条 Snackbar"的边界问题。低成本 / 低-中价值。

---

## F9. `HomeSections.kt`：`FestivalCard` 每次重组重算"还有几天"和商品总价

- **位置**：`ui/home/components/HomeSections.kt:307-364`（`FestivalCard`），关键行 `308`、`346`
- **问题**：
  - 第 308 行 `val daysUntil = getDaysUntil(festival.festival.date)` 直接写在 composable body 里 —— 每次重组都执行（内部会 `LocalDate.now()` 算日期差），且**非确定性**：同一个 `FestivalSummary` 在不同重组时刻可能得到不同值，破坏 Compose 的纯函数假设。
  - 第 346 行 `festival.products.sumOf { it.targetPrice ?: it.currentPrice ?: 0.0 }` 在 body 里对整组商品求和，O(n) 且每次重组重跑。
  - 对照 `ui/festival/components/FestivalCards.kt:117`，信息汇总页的同名组件用的是 ViewModel 预算好的 `group.daysUntil`（`FestivalPlanViewModel.kt:85`）—— 同一语义两个页面两套做法。
- **建议**：在 `domain/model/HomeSections.kt` 的 `FestivalSummary` 上加 `daysUntil: Int` 和 `targetTotal: Double`（`getHomeSections` 已经为排序调用过 `getDaysUntil`，见 `HomeSections.kt:98-107`，顺手复用即可，零额外成本），`FestivalCard` 只读字段。若不想动 domain，最低成本是 `val daysUntil = remember(festival.festival.date) { getDaysUntil(...) }`。
- **影响**：删掉 1 次行内 O(n) 求和与 1 次非确定性时间计算；首页"7 天内购物节"区块重组成本从 O(n) 降到 O(1)；两页显示一致。低成本 / 中价值。

---

## F10. `DAYS_IN_WEEK` 冗余定义 + `FestivalPlanViewModel.hasEnded` 语义错位

- **位置**：`ui/home/components/HomeSections.kt:44`、`ui/festival/components/FestivalCards.kt:57`、`ui/festival/FestivalPlanViewModel.kt:17` 与 `:86`
- **问题**：同一个常量定义 3 次，其中 `HomeSections.kt:44` 的 `internal const val DAYS_IN_WEEK = 7` **零引用**（grep 全树确认）。`FestivalPlanViewModel.kt:17` 的 `private const val DAYS_IN_WEEK = 7` 是唯一被使用的（第 86 行 `d.plusDays(DAYS_IN_WEEK.toLong()) < now`），但第 86 行的语义是"购物节结束后 7 天才算真正结束"——变量名 `hasEnded` 与"再加 7 天宽限期"的规则不符，且 `.toLong()` 是多余转换。
- **建议**：删除 `HomeSections.kt:44`；把常量提到 domain（`PRESET_FESTIVALS` 附近）供两处复用；把 `hasEnded` 拆成意图明确的两步：
  ```kotlin
  val festivalEnd = LocalDate.parse(f.date).plusDays(FESTIVAL_GRACE_DAYS)
  FestivalGroup(..., hasEnded = festivalEnd.isBefore(now))
  ```
- **影响**：删除 1 个死常量；一处易错语义变自解释。低成本。

---

## F11. `Screen.kt`：4 个从未被读取的属性 + `ClaudeBottomBar` 里重复的 tab 列表

- **位置**：`ui/shared/navigation/Screen.kt:6-31`、`ui/shared/navigation/MainScaffold.kt:327-335`
- **问题**：`Screen` 的 `title`、`selectedIcon`、`unselectedIcon` 三个构造参数（`Screen.kt:9-10`）经全树 grep **零读取**：`ProductDetail`/`Settings`/`About` 甚至被塞了 `R.drawable.ic_home` 当占位。`Screen.tabs`（第 30 行）也零引用。真正的 tab 数据在 `MainScaffold.kt:327-332` 又定义了一遍（本地 `data class BottomTab` + 硬编码 `"home"`/`"wishlist"`/`"festival"` 字符串常量），和 `Screen` 里的路由常量重复。
- **建议**：
  1. `Screen` 只保留 `route` + `createRoute()`，删掉 3 个属性和 `tabs`（`Screen.kt` 从 32 行降到约 18 行）。
  2. `BottomTab` 提到文件级 `private val BottomTabs = listOf(...)`，用 `Screen.Home.route` 而不是字面量 `"home"`，并放在 `ClaudeBottomBar` 之外：
     ```kotlin
     private data class BottomTab(val route: String, val title: String, @DrawableRes val icon: Int)
     private val BottomTabs = listOf(
         BottomTab(Screen.Home.route, "首页", R.drawable.ic_home), ...
     )
     ```
     现在 `data class BottomTab` 和 `listOf(...)`（`MainScaffold.kt:327-332`）在每次重组时都重建，是 3 个 `animateFloatAsState` + 3 个 `animateColorAsState` + 3 个 `animateDpAsState`（397-412 行）之外的额外分配；提到文件级后这三个 lambda 的捕获也变稳定。
- **影响**：-14 行死属性；底部栏每次重组的对象分配减少；路由字符串单一来源。

---

## F12. `HomeViewModel` 死方法 + 手写 22 字段 `Product` 构造

- **位置**：`ui/home/HomeViewModel.kt:140-157`（`markAsBought`/`markAbandoned`）、`:100-126`（`quickRecord`）
- **问题**：
  - `markAsBought`（140）与 `markAbandoned`（150）全树 grep **零调用点**（详情页用的是 `ProductDetailViewModel` 的同名方法）。两个方法共 18 行死代码，其中 `productRepository.getProductById(productId).first()` 的 `?: return@launch` 和 `executeProductActionUseCase` + `updateProduct` 的组合是纯复制。
  - `quickRecord`（100-126）手写 `Product(...)` 的 **22 个字段**，其中 11 个显式写 `null`/`emptyList()`（`reason`、`platform`、`url`、`festivalId`、`reminderDate`、`coolingStartAt`、`coolingEndAt`、`seriesName`、`budgetGroupId`、`note`、`purchasedAt`、`purchasedPrice`、`abandonedReason`）。同类构造在 `AddProductViewModel.kt:319-346` 又写了一遍，且 `quickRecord` 漏了 `lastActionAt = now`（`AddProductViewModel` 有设）—— 已有字段漂移。
- **建议**：
  1. 删除 `markAsBought`/`markAbandoned`（-18 行）。
  2. 在 domain 加一个工厂：
     ```kotlin
     // domain/model/Product.kt
     fun newCapturedProduct(title: String, now: Instant = Instant.now()): Product =
         Product(id = UUID.randomUUID().toString(), title = title, categoryId = "other",
                 status = ProductStatus.CAPTURED, priority = Priority.OPTIONAL,
                 purchaseStrategy = emptyList(), tags = emptyList(), listIds = listOf("default"),
                 createdAt = now, updatedAt = now, lastActionAt = now)
     ```
     需要显式 `null` 的字段既然有默认值（检查 `Product` data class 是否都有 `= null` 默认）就可以只写非默认项，`quickRecord` 从 27 行降到约 3 行。
- **影响**：-18 行死代码；`lastActionAt` 漂移类 bug 从"靠人记得"变成"工厂保证"。低-中成本。

---

## F13. `WishlistViewModel`：`init` 里的"先声明后赋值"与派生数据全量重算

- **位置**：`ui/wishlist/WishlistViewModel.kt:178-183`、`218-222`、`97-166`
- **问题**：
  1. 第 178-183 行把 `_uiState`/`uiState` 的声明与 `init` 赋值拆开（`private val _uiState: MutableStateFlow<WishlistUiState>` 后写类型、再在 `init` 里 `_uiState = MutableStateFlow(WishlistUiState().withDerived())`），只是为了在构造时跑一次 `withDerived()`。可以用 `by lazy` 或在属性初始化器里直接调用，省掉 4 行非惯用写法与"可空性靠编译器"的脆弱点。
  2. `updateState`（218-222）在**任何** UI 状态变化后都跑 `withDerived()` —— 包括 `toggleListFilter`、`onStatusFilter`、`onPriceRangeFilter`、`onFestivalFilter`、`clearAdvancedFilters`、`onQuickTagSelected`、`onTabSelected`、`showAddSheet`/`showEditSheet`/`dismissSheet`、`createList` 后的 `dismissSheet`。其中"打开/关闭新建清单 sheet"完全不影响 `filteredProducts`，却仍然执行一次全量 filter + `SmartGroup.entries` 分桶 + 每组排序（O(n·g log n)）。注释（75-76 行）说这是为了避免重组期计算，方向对，但粒度错了。
  3. `filteredProducts` 与 `groupedProducts` 同时存在，`groupedProducts` 已经包含全部商品，`filteredProducts` 只被 `ListDetailScreen` 之外的少数地方用（测试里用得多）。
- **建议**：把"影响派生数据的字段"收敛成一个 data class，用 `distinctUntilChanged` 只在其变化时重算；或者最小改动：给 `updateState` 加一个 `recompute: Boolean = true` 参数，`showAddSheet`/`dismissSheet`/`showEditSheet`/`onTabSelected` 传 `false`：
  ```kotlin
  private fun updateState(recompute: Boolean = true, transform: (WishlistUiState) -> WishlistUiState) {
      val newState = transform(_uiState.value).let { if (recompute) it.withDerived() else it }
      ...
  }
  fun showAddSheet() = updateState(recompute = false) { it.copy(showAddSheet = true, editingList = null) }
  ```
  另外 `toggleGroupExpansion`（310-319）已经正确地跳过了重算，可作为先例。
- **影响**：sheet 开关、tab 切换等 10+ 个高频交互不再触发 O(n) 全量重算；`searchQuery` 每次击键仍会全量重算（这是需要的，但见 F14 可懒计算）。低成本 / 中-高价值。

---

## F14. `WishlistViewModel` 过滤/排序生命周期与 `FilterPreferences` 写入放大

- **位置**：`ui/wishlist/WishlistViewModel.kt:225-235`、`272`
- **问题**：
  1. `persistFilters`（225-235）每次状态变化都 `viewModelScope.launch` 一个协程并**串行写 7 个 DataStore key**（`saveSelectedTab` … `saveActiveFestival`）。滑动搜索框时每敲一个字就触发一次（`updateState` → `persistFilters`），而 `searchQuery` 明明标注"不持久化"（271 行）—— 所以输入搜索词也会把另外 7 个 key 原值重写一遍，产生无意义的磁盘 IO 与协程排队。
  2. 第 272 行 `onSearch` 用 `_uiState.update { ... }`（唯一一个不走 `updateState` 的方法），但它仍然会跑 `withDerived()`（全量过滤），只不过不持久化 —— 这是有意的，但读代码时不易区分两条路径。
- **建议**：
  - `persistFilters` 前加 `distinctUntilChanged` 语义：只在筛选相关字段真的变化时写。最简单做法是在 `updateState` 里比较 `old.hasAdvancedFilters`/具体字段，或用 `snapshotFlow` 思路把 7 个字段合成一个 `data class FilterSnapshot` 再 `drop(1).distinctUntilChanged().collectLatest { write(it) }`。
  - 把 7 个 `saveXxx` 合并成一个 `filterPreferences.saveAll(snapshot)`（DataStore 单次 `edit`），IO 次数从 7 降到 1。
- **影响**：搜索/筛选交互的磁盘写从"每次击键 7 次"降到"实际变化时 1 次"；协程泄漏面变小。低成本 / 中价值。

---

## F15. `MainScaffold.ClaudeBottomBar`：循环内动画与逐帧对象分配

- **位置**：`ui/shared/navigation/MainScaffold.kt:394-457`，尤其 `397-412` 与 `407`
- **问题**：`tabs.forEachIndexed { index, tab -> ... }` 的循环体内声明了 3 个动画状态（`animateFloatAsState` 397、`animateColorAsState` 401、`animateDpAsState` 408）和 1 个 `remember { MutableInteractionSource() }`（407）。这些在 `forEach` 里是合法的（Compose 按调用位置索引），但：
  - `animateColorAsState` 和 `animateDpAsState` 被用于**未选中**的 tab 时也照常创建动画对象，共 9 个动画对象。
  - 第 407 行的 `interactionSource` 每次重组都新建（`remember` 无 key 且在循环内，理论上稳定，但同一个 `MutableInteractionSource` 被 `clickable` 消费，`LocalIndication.current` 的涟漪在切换 tab 时会持续挂在旧 source 上）。
  - `val iconScaleSpec = AnimationTokens.springPop<Float>()` / `indicatorSpec`（338-339）在每次重组重新构造 spring spec 对象。
- **建议**：把 `iconScaleSpec`/`indicatorSpec` 提到文件级 `private val`（或用 `remember`）；循环体抽成 `@Composable private fun BottomTabItem(tab, isSelected, onClick)`，让每个 tab 的动画状态独立、命名清晰；`indicatorWidth` 只在选中项做动画（未选中直接 `0.dp`，无需 `animateDpAsState`）。
- **影响**：底部栏每次重组的动画对象从 9 个降到 3-6 个；文件 471 行里 138 行的 `ClaudeBottomBar` 拆成 2 个函数后主结构更清晰。低成本。

---

## F16. `Modifier.pressableClickable()` 全 UI 层零采用；按压反馈被手写 3 次

- **位置**：`core/design/animation/Pressable.kt:22`（定义），`ui/**` 共 **52 处 `Modifier.clickable`，0 处 `pressableClickable`**（grep 全树确认）
- **问题**：AGENTS.md 明确规定"卡片/胶囊点击统一用 `Modifier.pressableClickable()`（按压缩放 + 触觉反馈），替代裸 `clickable`"。实际情况：
  - 唯一使用点是 `core/design/ProductRow.kt:60`。
  - UI 层 52 处 `clickable` 全部是裸调用，其中至少 12 处明显是"卡片/胶囊"语义：`WishlistSections.kt:82,154,185,238`、`FestivalCards.kt:79,134,183,192`、`AddEditListSheet.kt:116,160`、`HomeSections.kt:260`、`SettingsScreen.kt:233,263,300`。
  - 同时 `AddSheetComponents.kt:224-258`（`PrimaryButton`）、`:268-292`（`SelectablePill`）、`HomeSections.kt:150-196`（`QuickRecordButton`）各自**手写了一遍** `MutableInteractionSource` + `collectIsPressedAsState` + `animateFloatAsState(PressScale)` + `graphicsLayer{scale}` + `clickable(indication = null)` —— 正是 `pressableClickable` 的内容。
- **建议**：把 `pressableClickable` 用于上述 12+ 处卡片/胶囊；`PrimaryButton`/`SelectablePill` 保留各自的颜色/圆角逻辑，但按下缩放改走 `pressableClickable`（或把 `pressableClickable` 的 scale 部分抽成 `Modifier.pressScale()` 供 `Button` 复用）。注意 `pressableClickable` 默认 `haptic = true`，列表项密集区（`FestivalCards.kt:237` 的商品行等）应传 `haptic = false`。
- **影响**：3 处手写按压逻辑（约 30 行）可删；全 App 触点反馈一致；`Pressable.kt` 从"死代码"回归到设计系统基石。低成本 / 中价值。

---

## F17. 死代码与文档失真（已逐条 grep 验证）

- **位置 / 结论**：
  1. **`ui/wishlist/components/FilterSection.kt` 整文件（61 行）零调用点。** `FilterSection` 与它唯一依赖的 `core/design/FilterChipRow` 在全树（含 `androidTest`）都只在该文件内出现。`FilterChipRow.kt`（99 行）因此也是事实死代码。整个文件可删（-61 行，连带 `FilterChipRow.kt` 再 -99 行）。
  2. **`ui/home/components/HomeSections.kt:44` 的 `internal const val DAYS_IN_WEEK = 7` 零引用**（见 F10）。
  3. **`ui/settings/SettingsViewModel.kt:25` 的 `versionName: String = "1.0.0"`** 零读取 —— `SettingsScreen.kt:164` 直接用 `BuildConfig.VERSION_NAME`。默认值 `"1.0.0"` 与真实版本号不一致，属于"看着像真数据"的陷阱。删除该字段。
  4. **`ui/home/HomeViewModel.kt:140-157` 的 `markAsBought`/`markAbandoned`** 零调用点（见 F12）。
  5. **`Screen.kt` 的 `title`/`selectedIcon`/`unselectedIcon`/`tabs`** 零读取（见 F11）。
  6. **`ui/detail/ProductDetailViewModel.kt:81` 的 `enterEditMode()`** 只被同文件 `executeAction`（103 行）和一个测试调用，可直接内联 `_uiState.update { it.copy(editMode = true) }`，减少一个单行 public 方法。
  7. **`AddProductViewModel.validatePriceInput`（195 行）为 `fun`（public）但只被同类内部调用**，可以降级为 `private`；同时它与 `EditConditionsSheet.kt:322` 的 `private fun validatePriceInput` 是**逐字相同的第三份拷贝**（正则 `^\d*\.?\d{0,2}$`、`"." 特判`、空串返回 `""`）—— 应提取到 `core/util/`。
  8. **AGENTS.md 已失真**："`AppTag`、`AnimatedCount`、`PressableScale`、`StaggeredVisibility` 当前无调用点，改动前先确认是否仍需要" —— 这 4 个组件在磁盘上**已不存在**（`core/design/animation/` 只有 `AnimationTokens.kt` + `Pressable.kt`）。该提示会让后续 agent 浪费时间搜索不存在的文件，应删除或改为"已移除"。
- **影响**：可删除约 160 行确认无用的代码（`FilterSection.kt` 61 + `FilterChipRow.kt` 99）+ 若干死字段/方法；每处删除都会减少一个"改这里到底有没有用"的判断成本。低成本 / 中价值。

---

## F18. 未使用 import 大面积堆积（约 110 处，集中在 festival 模块）

- **位置 / 问题**（脚本按"简单名在本文件仅出现于 import 行"判定，已排除 `*` 通配 import；个别 operator 扩展名如 `getValue` 是误报）：
  | 文件 | 未使用 import 数 |
  |---|---|
  | `ui/festival/components/FestivalDialogs.kt` | 31 |
  | `ui/festival/FestivalPlanScreen.kt` | 30 |
  | `ui/detail/components/DetailComponents.kt` | 17 |
  | `ui/festival/components/FestivalCards.kt` | 16 |
  | `ui/add/AddProductSheet.kt` | 26 |
  | `ui/add/AddSheetComponents.kt` | 21 |
  | `ui/home/HomeScreen.kt` | 24 |
  | `ui/wishlist/WishlistScreen.kt` | 14 |
  - 典型：`FestivalDialogs.kt` 只有 2 个 composable（170 行），却 import 了 `AnimatedVisibility`、`animateFloatAsState`、`expandVertically`、`shrinkVertically`、`LazyColumn`、`items`、`Delete`、`Edit`、`KeyboardArrowDown`、`rotate`、`BudgetBar`、`EmptyState`、`StatusChip`、`getCategoryEmoji`、`formatPrice`、`MonthlyReviewCard`、`ReviewStatsCard`、`hiltViewModel`、`collectAsStateWithLifecycle`、`ChronoUnit` 等 —— 全部来自 `FestivalCards.kt` / `FestivalPlanScreen.kt` 的复制粘贴。
  - `DetailComponents.kt`（199 行）import 了 `animateDpAsState`、`rememberScrollState`、`verticalScroll`、`Icons`、`ArrowBack`、`EmptyState`、`InfoRow`、`SectionCard`、`StatusChip`、`hiltViewModel`、`collectAsStateWithLifecycle`、`ProductDetailSkeleton`（还 import 了自己所在包 —— `:44` `import com.buylater.ui.detail.components.ProductDetailSkeleton` 是自引用）等 17 个。
- **建议**：删除所有未使用 import；在 `build.gradle.kts` 打开 `allWarningsAsErrors` 或至少让 Detekt/ktlint 的 `no-unused-imports` 规则进 CI，防止复发。这类堆积是"整文件复制后改造"的直接指纹，也解释了几处逻辑重复的来源。
- **影响**：-110 行；`AddProductSheet.kt` 从 218 行里 45 行 import 降到约 20 行，文件真实逻辑一眼可见；开启 lint 后不会再退化。极低成本。

---

## F19. 4 个底部弹窗重复同一段 `ModalBottomSheet` chrome

- **位置**：`ui/add/AddProductSheet.kt:81-110`、`ui/detail/EditConditionsSheet.kt:86-109`、`ui/wishlist/AddEditListSheet.kt:47-65`、`ui/wishlist/ProductFilterPanel.kt:44-64`
- **问题**：四处各自写了一遍完全相同的参数：
  ```kotlin
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(onDismissRequest = ..., sheetState = sheetState,
      shape = RoundedCornerShape(topStart = SheetCorner, topEnd = SheetCorner),
      dragHandle = { Box(Modifier.padding(top = 12.dp).width(40.dp).height(4.dp)
                          .clip(RoundedCornerShape(50)).background(AppBorderSubtle)) },
      containerColor = AppCardBg, contentColor = AppFg,
      scrimColor = AppFg.copy(alpha = 0.28f), tonalElevation = 0.dp)
  ```
  其中 `dragHandle` 那段 10 行的 Box 链重复了 4 次（`AddProductSheet` 版本还多包了一层 `Column`）。另外三处都以 `Spacer(windowInsetsBottomHeight(WindowInsets.navigationBars))` 收尾。
- **建议**：在 `core/design/BottomSheet.kt` 加：
  ```kotlin
  @Composable fun AppBottomSheet(
      onDismiss: () -> Unit,
      content: @Composable ColumnScope.() -> Unit,
  ) { /* sheetState + shape + dragHandle + colors + 底部 navigationBars spacer 全部收口 */ }
  ```
  4 个调用点各删约 20 行。`AddProductSheet`/`EditConditionsSheet` 的"内容 Column"（`.fillMaxWidth().background(AppCardBg).padding(horizontal=24).padding(top=12, bottom=24/32)`）也是同一份，可一并收进 `content` 参数。
- **影响**：-80 行；sheet 视觉/行为（含 `skipPartiallyExpanded`、insets 处理）单点修改，避免"改了一个忘了一个"。低-中成本 / 中价值。

---

## F20. `SettingsScreen`：Android 框架 API 直接进 UI（`Toast` + `LocalContext`），与详情页 Snackbar 方案不一致

- **位置**：`ui/settings/SettingsScreen.kt:6`（`import android.widget.Toast`）、`:26`（`LocalContext`）、`:53`、`:70-72`；对照 `ui/detail/ProductDetailScreen.kt:70-73`（`SnackbarHostState`）
- **问题**：
  - 一次性事件（导出/恢复/重置结果）用 `Toast.makeText(context, it, Toast.LENGTH_LONG).show()` 展示。`Toast` 无法在 Compose UI 测试中断言、无法在预览中工作、样式与 App 设计系统无关，且和详情页用 Snackbar 的做法不一致（同一个 App 两套反馈）。
  - `LocalContext` 只用于 Toast；`ContextCompat.checkSelfPermission(context, ...)`（125 行）也是唯一另一处用途 —— 后者更适合放进 `SettingsViewModel`（`@ApplicationContext` 已经注入了，见 `SettingsViewModel.kt:37`），因为"是否需要申请通知权限"是业务判断而非渲染逻辑，放 VM 里可单测。
  - `SettingsViewModel` 已经暴露 `BackupRestorePreview` 等状态（`SettingsViewModel.kt:29-33`），说明 VM 有能力承载 UI 状态；`exportBackup`/`importLauncher` 的 `Uri` 参数则必须留在 UI（`rememberLauncherForActivityResult` 只能在 Compose 里）。
- **建议**：
  1. 用 `SnackbarHost(hostState)` + `LaunchedEffect(Unit) { viewModel.events.collect { snackbarHostState.showSnackbar(it) } }` 替换 Toast，和详情页统一（可抽 `@Composable fun AppEventSnackbar(events: Flow<String>)` 供两页共用）。
  2. 把"是否需要请求 POST_NOTIFICATIONS"提取成 VM 方法（如 `fun needsNotificationPermission(): Boolean`，用注入的 `Context` 判断），`SettingsScreen` 只负责 `launcher.launch(...)`。
  3. 顺带删除 `SettingsUiState.versionName`（见 F17）。
- **影响**：-8 行 UI 代码；设置页可在 Compose 测试中断言反馈文案；去掉 `SettingsScreen` 对 `Manifest`/`PackageManager`/`ContextCompat` 的直接依赖（4 个 import + 1 个 `Build.VERSION` 判断可移走）。中低成本 / 中价值（可测试性）。

---

## F21. `AddProductViewModel`：重复的价格输入处理与可简化的步骤导航

- **位置**：`ui/add/AddProductViewModel.kt:133-151`、`207-254`
- **问题**：
  1. `onCurrentPriceChange`（133-141）与 `onTargetPriceChange`（143-151）**除目标字段名外逐字相同**（同样的 `validatePriceInput`、同样的错误串 `"只能输入数字，最多两位小数"`、同样的 `validated ?: price` 三元）。
  2. `canGoForward()`（207-216）对 REASON/CONDITION/OPTIONS 都返回 `true`，只有 NAME 有实际判断；`AddProductSheet.kt:126` 也在重复判断 `canGoBack = uiState.currentStep != AddProductStep.NAME`。这套"是否可前进/可后退"是纯枚举序数运算，用 `when` 手写 8 个分支（`goForward` 224-229 + `goBack` 239-244）容易漏改（比如将来在中间插一步）。
  3. `save()`（265-270）与 `saveQuick()`（259-263）前半段重复 `if (state.name.isBlank()) return`。
- **建议**：
  ```kotlin
  private fun priceFieldUpdate(
      transform: (AddProductUiState, String, String?) -> AddProductUiState,
      input: String,
  ) { val v = validatePriceInput(input); _uiState.update { transform(it, v ?: input, if (v == null && input.isNotBlank()) PRICE_ERROR else null) } }
  fun onCurrentPriceChange(p: String) = priceFieldUpdate({ s, t, e -> s.copy(currentPrice = t, currentPriceError = e) }, p)
  fun onTargetPriceChange(p: String)  = priceFieldUpdate({ s, t, e -> s.copy(targetPrice  = t, targetPriceError  = e) }, p)

  val hasNext get() = currentStep.ordinal < AddProductStep.entries.lastIndex
  fun goForward() { if (!canGoForward()) return; _uiState.update { it.copy(currentStep = AddProductStep.entries[it.currentStep.ordinal + 1]) } }
  fun goBack()    { _uiState.update { it.copy(currentStep = AddProductStep.entries[maxOf(0, it.currentStep.ordinal - 1)]) } }
  fun canGoBack() = _uiState.value.currentStep != AddProductStep.NAME   // 供 UI 用，替换 AddProductSheet.kt:126
  ```
  把错误串提成 `private const val`（现在同一串在 `EditConditionsSheet.kt:148,165` 又出现两次）。
- **影响**：-15 行；新增/重排步骤不会再打破 `when` 分支；错误文案单点。低成本。

---

## F22. `StepHeader` 的导航点：无效参数与"看似可点实则恒定"的交互

- **位置**：`ui/add/AddSheetComponents.kt:101-119`（尤其 `113-117`）
- **问题**：每个步骤点都是 `.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, enabled = true) { onStepClick(step) }`。`enabled = true` 是 `clickable` 的默认值，显式写出却毫无作用（也暗示原意是"只有走过的步骤可点"）。结果是用户可以点击**未来**的步骤直接跳到 OPTIONS，绕过 NAME 步骤的必填校验 —— `jumpToStep`（`AddProductViewModel.kt:252-254`）也不做任何校验，而 `save()` 里靠 `if (state.name.isBlank()) return` 兜底，表现为"点了完成但什么都没发生"（无错误提示）。
- **建议**：要么删掉 `enabled = true` 并把 `jumpToStep` 限制为 `step.ordinal <= currentStep.ordinal`，要么在 `StepOptions` 的 `PrimaryButton` 上显示校验失败原因（当前 `saveError` 只在 `state.saveError != null` 时展示，即只覆盖 DB 异常，不覆盖"名称为空"）。同时 `remember { MutableInteractionSource() }` 在 `forEach` 内可提到循环外复用（`indication = null` 时共享 source 无副作用）。
- **影响**：修掉一个可复现的用户困惑路径；-1 行无效参数。低成本 / 中价值（正确性）。

---

## 汇总表

| # | 主题 | 位置 | 预计净删行 | 成本 | 价值 |
|---|---|---|---|---|---|
| F1 | 智能分组逻辑重复两份 | WishlistViewModel ↔ ListDetailScreen | -12 | 低 | 中 |
| F2 | ReviewStats 公式复制 + 三套口径 | HomeViewModel ↔ FestivalPlanViewModel | -16 | 低 | 中-高 |
| F3 | 筛选面板死参数 + 5 组 chip 行 | ProductFilterPanel | -70 | 低 | 中 |
| F4 | 两套重复输入组件库 | EditSheetComponents ↔ AddSheetComponents | **-115** | 中 | **高** |
| F5 | 3 个弹窗 + 单文件 489 行 | ProductDetailScreen | -80 | 中 | 中 |
| F6 | "标签+输入"模板重复 12 次 | AddProductSteps | -90 | 低-中 | 中 |
| F7 | 分组列表/GroupHeader 重复 | WishlistScreen ↔ ListDetailScreen | -40 | 低 | 中 |
| F8 | `derivedStateOf`/事件流细节 | ProductDetailScreen + VM | -1 | 低 | 低-中 |
| F9 | 重组期重算日期与求和 | HomeSections FestivalCard | -5 | 低 | 中 |
| F10 | `DAYS_IN_WEEK` ×3 + hasEnded 语义 | 3 文件 | -3 | 低 | 低 |
| F11 | `Screen` 死属性 + 底部栏重建 | Screen.kt / MainScaffold.kt | -14 | 低 | 中 |
| F12 | VM 死方法 + 22 字段手写构造 | HomeViewModel | -18 | 低-中 | 中 |
| F13 | 派生数据全量重算粒度 | WishlistViewModel | ±0 | 低 | 中-高 |
| F14 | 持久化写入放大（每击键 7 次） | WishlistViewModel | -5 | 低 | 中 |
| F15 | 底部栏循环内动画/对象分配 | MainScaffold.kt | -10 | 低 | 低-中 |
| F16 | `pressableClickable` 零采用（52:0） | core/design + 12 处 UI | -30 | 低 | 中 |
| F17 | 死代码 + AGENTS.md 失真 | FilterSection.kt 等 | **-160** | 低 | 中 |
| F18 | 未使用 import ≈110 处 | 12 个文件 | **-110** | 极低 | 中 |
| F19 | 4 处 ModalBottomSheet chrome 重复 | 4 个 sheet | -80 | 低-中 | 中 |
| F20 | `Toast` + `LocalContext` 进 UI | SettingsScreen | -8 | 中 | 中（可测性） |
| F21 | 重复价格处理 + `when` 步骤导航 | AddProductViewModel | -15 | 低 | 低-中 |
| F22 | 导航点可跳过必填步骤 | AddSheetComponents | -1 | 低 | 中（正确性） |

**净删除合计约 700 行**（当前 UI 层 7,733 行，约 9%），其中 F4/F17/F18 三项（-385 行）是纯删除、零行为变化，可最先落地。

**建议落地顺序**：
1. 纯删除、零风险：F17（死代码）、F18（import）、F3 的问题 A、F10、F11、F12 的死方法、F20 的 `versionName`。
2. 提取共用：F1、F2（domain 纯函数）、F4（唯一输入组件库）、F19（sheet 容器）。
3. 结构拆分：F5、F6、F7（拆大文件 + 消模板）。
4. 行为/性能微调：F13、F14（重算与写入粒度）、F9（重组期重算）、F16（统一按压反馈）、F22（步骤校验）。

**注意**：F1/F2 涉及跨 ViewModel 契约，落地后需同步跑 `WishlistViewModelTest`、`ListDetailViewModelTest`、`HomeViewModelTest`、`FestivalPlanViewModelTest`（这些测试大量断言 `filteredProducts`/`reviewStats`/`thisWeekDecision`，见 `WishlistViewModelTest.kt:101-181`、`HomeViewModelTest.kt:63-66`）。F22 会改变"点击未到达的步骤点"的行为，属可见交互变更，建议单独提交。
