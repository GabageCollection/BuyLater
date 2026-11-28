# AGENTS.md

This file provides guidance to AI coding agents working in this repository.

## 项目定位

BuyLater — 个人购物计划管理 Android App。帮助用户记录"想买但暂时不买"的商品，在购物节、降价时提醒决策。定位为"反购物车"：不是帮你买得更划算，而是帮你判断该不该买。

## 环境要求

- JDK 25（Gradle 9.1 + Kotlin 2.2.20 起可在 JDK 25 上运行；Android Studio 自带 jbr 即可，无需另装 JDK。注意 `jvmTarget` 仍为 17，产物字节码不变）
- 若命令行 `java` 不在 PATH（macOS 常见），把 `JAVA_HOME` 指向 Android Studio 自带的 jbr 即可：
  `export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"`
- Android SDK：compileSdk 36 + buildTools 36.1.0，`android/local.properties` 里配置 `sdk.dir`
- Gradle wrapper 已内置，无需本地安装 Gradle

## 构建命令

```bash
# 以下命令均在 android/ 目录下执行（项目无 gradlew 脚本，直接用 wrapper jar）
cd android

# 构建 Debug APK
java -jar gradle/wrapper/gradle-wrapper.jar assembleDebug

# 编译验证（最快的反馈回路）
java -jar gradle/wrapper/gradle-wrapper.jar compileDebugKotlin

# 运行单元测试
java -jar gradle/wrapper/gradle-wrapper.jar testDebugUnitTest

# 运行单个测试类
java -jar gradle/wrapper/gradle-wrapper.jar testDebugUnitTest --tests "com.buylater.ui.products.ProductsViewModelTest"

# Android Lint / Release AAB
java -jar gradle/wrapper/gradle-wrapper.jar lintDebug
java -jar gradle/wrapper/gradle-wrapper.jar bundleRelease

# 安装到手机（adb 路径按本机 SDK 调整）
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## 架构分层

```
ui/ (Screen + ViewModel + Compose 组件)
    ↕ StateFlow
domain/ (Model + UseCase + Repository 接口)   ← 纯 Kotlin，不依赖 Android SDK
    ↕ Repository 接口
data/ (Room Entity/DAO + Repo 实现 + Hilt DI)
```

依赖方向: `ui → domain ← data`（domain 层不依赖任何其他层）

**关键约定**:
- Repository 接口（`ProductRepository` / `ShoppingListRepository` / `FestivalRepository`）在 `domain/repository/`，实现类（`*Impl`）在 `data/repository/`
- ViewModel 通过 `@HiltViewModel @Inject constructor(...)` 注入
- use case 只在**有真实逻辑**时保留（如 `ExecuteProductActionUseCase`、`SaveProductUseCase`、`CreateListUseCase`）；一行转发的薄封装不要新增，ViewModel 直接注入 Repository 即可
- 把 Flow 转成热流用 `StateFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initialValue)`；不要手写 `MutableStateFlow + collect { _state.value = it }`（需要在数据更新时保留瞬态 UI 字段的场景除外，用 `combine { ... _uiState.value.copy(...) }.collect` 模式）
- 派生数据（过滤/分组/统计）在 ViewModel 里算一次存进 UiState，不要在 Compose 重组期间重复计算
- `ProductMapper.kt` 中 `ProductEntity.toDomain()` 和 `Product.toEntity()` 做映射
- 状态与规则的纯函数在 `domain/model/`（`ProductStatusRules.kt`、`DecisionPartition.kt`、`ProductActions.kt`）；它们都接受 `now: Instant` 与 `festivals: List<ShoppingFestival>` 参数，**调用时必须传入合并后的节日列表**（含自定义节与改过日期的内置节），否则会回落到内置预设
- 时间来源尽量通过参数注入（默认 `Instant.now()`），便于测试

## 主题系统

设计系统在 `core/theme/`，为陶土暖色系（自然主义风格），支持浅色/深色双主题：

- **颜色**（`Color.kt`）：`AppColors` 数据类集中定义全部令牌，`LightAppColors` / `DarkAppColors` 两份实例经 `LocalAppColors`（CompositionLocal）按主题提供。调用点使用 `App*` 顶层 `@Composable` getter，写法不变、自动随主题切换：
  - `AppWarmBg`（页面背景）/ `AppCardBg`（卡片背景）/ `AppSubtleBg`（弱强调背景）/ `AppDisabledBg`（禁用背景）
  - `AppFg`（主文字）/ `AppFgSecondary`（次级）/ `AppFgMuted`（更弱）
  - `AppAccent`（主强调色：浅色 `0xFFC65F3A` 陶土色 / 深色 `0xFFE08F72`）/ `AppAccentStrong`
  - `AppBorder` / `AppBorderSubtle`（分割线）
  - `AppStatusAttention` / `AppStatusDot`（状态点）
- **字号与字族**（`Type.kt`）：`AppTypography` 为 Material3 Typography 全集；字族按原型分三族——标题档（`display*`/`headline*`）用衬线 `AppDisplayFontFamily`（= `FontFamily.Serif` 系统回退），正文/标签档（`title*`/`body*`/`label*`）用无衬线 `AppBodyFontFamily`，数字用等宽 `AppMonoFontFamily`。Android 无内置衬线中文字体，中文 glyph 在多数 ROM 上仍会回退到系统默认黑体；当前未提供、下载或内置字体资产。若后续引入 Noto Serif SC 等字体，必须先确认字体授权、实际字体包来源与版本，并评估 APK/AAB 体积、下载字体失败回退和各厂商 ROM 渲染体验。常用 `displaySmall` 22sp（页面标题）、`headlineMedium` 20sp Medium（区块标题）、`bodyLarge` 17sp / `bodyMedium` 15sp（正文）、`labelMedium` 12sp / `labelSmall` 11sp（标签、底部导航）。等宽数字令牌：`TextStyle.withTabularNumbers()`（等宽 + tnum）及现成档位 `AppNumBadge` 11sp（徽标计数）/ `AppNumLabel` 12sp（计数/日期/eyebrow）/ `AppNumValue` 14sp（信息行数值）/ `AppDisplayHero` 60sp 衬线（购物节倒计时）；价格/日期/倒计时/计数一律用这些，不要手写 `FontFamily.Monospace`
- **圆角**（`Shape.kt`）：`AppShapes`（8/12/18/20/24 dp）+ 专用常量 `CardCorner` 20dp（卡片）、`SheetCorner` 28dp（底部弹窗）、`PillCorner` 22dp（胶囊）、`SmallPillCorner` 14dp（小 pill/Tab）、`IconTileCorner` 14dp（图标底色块）、`DockCorner` 32dp（底部导航 dock）、`CapsuleShape`（50% 全圆胶囊，原型 pill/chip/toast 的 999px 语义）。**不要在业务文件里再定义圆角别名常量或硬编码数值**，直接用这些令牌；正圆用 `CircleShape`
- **深色主题**：已支持。设置页可切换 SYSTEM / LIGHT / DARK（`SettingsPreferences.ThemeMode`），`AppTheme` 据此提供对应 `AppColors`
- **M3 容器槽位**：`surfaceContainerLow` / `surfaceContainerHigh` / `surfaceContainerHighest` 已在 `Theme.kt` 映射为暖白/暖灰层级，供 M3 组件自身（`AlertDialog`、`DatePicker` 等）取容器色；业务代码仍用 `AppCardBg` 等令牌，不要直接读 M3 的 `surface*`
- **设计基准同步**：`前端设计/opendesign/` 是现行设计基准；其中 token 与组件变化必须同步更新本节主题系统和下方核心 UI 组件文档。
- 状态色**不做**深浅两套映射：`StatusChip` 按"是否需要关注"使用 `AppAccentStrong` / `AppFgMuted` 两种呈现（曾经的 `StatusColors.kt` 与 `ProductStatus.color` 已删除，不要再引入第二套状态色）

## 核心 UI 组件

`core/design/` 目录是可复用组件库，修改前请先检查：
- `StatusChip(status)` — 状态胶囊标签，展示三档简化文案（`ProductStatus.simpleDisplayName`：记录中/等待中/该做决定了/已购买/已放弃）；9 状态枚举的完整 `displayName` 仅用于筛选等内部语义场景
- `SelectablePill(label, selected, onClick, modifier, bordered, selectedContainerColor, leadingDotColor)`（`SelectablePill.kt`）— **全项目唯一的可选 pill**（快速标签、筛选面板、表单选项共用）；商品与清单筛选直接复用它
- `Modifier.cardChrome()`（`CardChrome.kt`）— 卡片标准外壳：20dp 圆角 + 1dp 暖灰描边 + 卡片背景，无阴影；卡片内边距用 `Dimens.CardPadding`
- `Dimens`（`Dimens.kt`）— 布局尺寸令牌：`DockHeight` / `DockBottomOffset` / `DockHorizontalMargin` / `BottomDockClearance` / `TopActionSize`（顶部图标按钮）/ `CardPadding` / `DetailSectionCardPadding` / `DetailActionBarTopPadding` / `DetailActionBarBottomPadding` / `DetailContentTopPadding` / `DetailContentBottomPadding` / `TouchTarget`（通用最小触控区：色块等视觉小目标用它的容器撑开点击范围）/ `FabSize` / `ProductTileSize` / `StatusDotSize` / `BudgetBarHeight`
- `ProductRow(product, onClick, showStatusChip)` — 商品列表行；`showStatusChip = false` 时隐藏状态点与状态文案（概览页等已在外层展示状态的场景用）
- `ProductCategoryIcon(categoryId, modifier)`（`ProductCategoryIcon.kt`）— 现有 `ProductCategory` 领域分类的唯一 drawable 映射；11 个内置分类各用独立、可 tint 的 1.6dp 描边 vector，列表、详情、搜索等商品入口统一复用。表单/筛选若按既有设计显示 emoji，继续使用 `ProductCategory.emoji`，不要另建图标映射
- `AppSearchBar(query, onQueryChange)` — 搜索输入框（`SearchBar.kt`）：暖白卡面 + 常态 1dp 暖灰边框，无投影；聚焦态用 `AppFgSecondary` 的 2dp 平面 focus ring，不得重新引入卡片阴影
- `EmptyState(...)` — 空状态占位
- `BudgetBar(percentage)` — 预算进度条
- `FilterCountBadge(count, modifier)`（`FilterCountBadge.kt`）— 筛选生效数量徽标：`count > 0` 时带回弹缩放浮出、清空时淡出；商品概览页与清单详情页的筛选入口（`Alignment.TopEnd`）共用
- `SectionCard(...)` — 区块卡片容器
- `AppBottomSheet(onDismiss, sheetState, dragScale, content)` — 统一的底部弹窗外壳（28dp 顶圆角 + 拖拽条 + 卡片背景）；新弹窗一律用它，不要再手写 `ModalBottomSheet` 的 chrome
- `AppBottomSheet(dragScale = ...)` / `FormSheetDragScale`（`AppBottomSheet.kt`）— 下拉阻尼：手指下滑的位移只按 `dragScale` 的比例传给弹窗，`0.5f` 意味着要把弹窗拉掉得下拉约两倍距离（M3 默认阈值 56dp → 实际约 112dp），并顺手吃掉下滑的甩动速度，让"关不关"只看拉的距离。整页表单（`AddProductSheet` / `AddEditListSheet`）都传 `FormSheetDragScale`，要调手感只改这一个常量。实现挂在内容外层的 `nestedScroll` 上：M3 的弹窗拖拽是嵌套滚动里的**外层**节点、只在 `onPostScroll` 消费下滑位移，而 post-scroll 自内向外分发，所以内层先吞多少、外层就少拿多少；**M3 的 56dp / 125dp/s 阈值本身是 `SheetState` 内部硬编码常量，公开 API 改不了**，不要用 `confirmValueChange` 来实现阻尼手感（阻尼是"拉得远才关"，拦截是"拉不掉"，两回事）。注意它只对**可滚动内容上的**下拉生效，拖拽条/底部固定按钮那一小条仍走 M3 默认手势
- `rememberGuardedFormSheetState(guardDismiss, onDismissBlocked, onDismiss)` / `GuardedFormSheetState.dismissBypassingGuard()`（`AppBottomSheet.kt`）— 整页表单弹窗的"防误关"守卫，`AddProductSheet` / `AddEditListSheet` / `EditConditionsSheet` 共用：`guardDismiss` 为 true（有未保存内容）时，下拉 / 甩动 / 点遮罩 / 系统返回在 `confirmValueChange` 层被否决，弹窗原地回弹并回调 `onDismissBlocked`（弹"放弃编辑？"确认框）；确认放弃后调 `dismissBypassingGuard()` 绕过守卫动画滑出，并在 `SheetState.hide()` 完成后显式调用 `onDismiss` 移除组合。Material3 1.3.2 的程序化 `hide()` 不会自动触发 `onDismissRequest`。**不要在手势关闭的 `onDismissRequest` 里再做 hasInput 拦截**——M3 是先把弹窗滑走才回调，那时再拦会留下"弹窗已滑走、组合还挂着"的空壳，"继续编辑"回不来
- `Placeholder.kt` / `Skeletons.kt` — 占位与骨架屏
- `GroupHeader(title, count, expanded, onToggle, description)`（`GroupHeader.kt`）— 可折叠分区标题行（描述为可选参数），商品概览页与清单详情页共用
- `parseColorHex(hex)`（`ColorHex.kt`）— 清单颜色解析，hex 非法时回退主文字色
- **共享元素过渡已移除**：此前 modifier 是空实现，现已删除对应 scope、wrapper 和 modifier，不要再恢复无效基础设施；常规页面过渡与 FAB 动效保留。
- `animation/AnimationTokens` — 时长/曲线令牌，含全局动效缩放 `motionScale` / `isMotionEnabled`（由 `MainActivity` 同步系统"移除动画"，取 animator/transition/window 三个 scale 的最小值；为 0 时 tween 时长归零，无限循环动画需用 `isMotionEnabled` 显式降级为静态）；`animation/Pressable.kt` 的 `Modifier.pressableClickable(onClick, haptic, enabled)` — 卡片/胶囊等主要可点击元素的统一按压反馈（替代裸 `clickable`；列表项传 `haptic = false`）
- `animation/FabTransitions.kt` 的 `fabEnter()` / `fabExit()` — FAB 从底部锚点弹簧放大（带回弹过冲）+ 上浮的入场、反向收回的出场；全局 FAB 与页内 FAB 共用

表单输入组件在 `ui/add/AddSheetComponents.kt`（`FormSheetHeader` / `AppTextField` / `PrimaryButton` / `SecondaryButton` / `FieldBlock`），详情页编辑弹窗、商品筛选面板与清单编辑弹窗也复用它们；选项 pill 一律用 `core/design` 的 `SelectablePill`。

共享表单块在 `ui/shared/form/ProductFormFields.kt`（`CategoryFieldBlock` / `PriorityFieldBlock` / `PriceFieldsBlock` / `FestivalPillsBlock` / `ReminderDateField` / `MoreFieldsBlocks` 等），添加商品流程与详情页编辑弹窗按需复用（前者用 `CategoryFieldBlock` / `PriorityFieldBlock` / `ReminderDateField` / `ListSelectionFieldBlock`，`PriceFieldsBlock` / `FestivalPillsBlock` / `MoreFieldsBlocks` 目前只在编辑弹窗里出现）；`PriceFieldsBlock` 固定渲染"当前价 + 目标价"两个字段（两者同时给出才能算出"是否已到目标价"，**不要再给它加 `showCurrentPrice` 之类只显示一半的开关**；当前只有详情页编辑弹窗在用，添加流程用的是 `AddProductSteps.kt` 里的单个"目标价格"字段），`FestivalPillsBlock` / `CategoryFieldBlock` / `ListSelectionFieldBlock` 只负责平铺选项（**不要在这些块里再套一层"更多"**）；`CategoryFieldBlock` 开启 `allowCustomInput` 时，"自定义类型"入口是同一行 `FlowRow` 里的最后一颗 pill（`+ 自定义类型`），点开后就地换成输入框（`weight(1f)` 占满余下宽度），**不要挪到 `FlowRow` 下面另起一行**。输入校验与日期工具在 `core/util`：`validatePriceInput`（`PriceFormatter.kt`，非法输入返回 null）、`parseReminderDate` / `localDateFromPickerMillis`（`DateFormatter.kt`）；另有 `formatFestivalDate` / `formatDate` / `formatShortDate` / `relativeTime`（`DateFormatter.kt`）、`formatPrice` / `formatEventPrice`（`PriceFormatter.kt`）、`calculateCooling`（`CoolingCalculator.kt`）与 `firstDisplayChar`（`TextFormatter.kt`）。

## 导航结构

`ui/shared/navigation/MainScaffold.kt` 是根组件（签名 `MainScaffold(notificationProductId, notificationRequestId, onNotificationHandled)`，非空时用于从通知深链跳转到对应商品详情），包含：
- `BottomBar`：三 Tab（概览 → 商品 → 搜索），图标为 `res/drawable/` 下的 `ic_lists.xml` / `ic_products.xml` / `ic_search.xml` 矢量图；选中态为图标回弹缩放 + 着色，**无选中指示条**（有意用裸 `clickable(indication = null)`，避免叠加按压反馈）
- `NavHost`：六个路由（定义在 `ui/shared/navigation/Screen.kt`）：
  `lists` / `products` / `search` / `detail/{productId}` / `listDetail/{listId}` / `settings`
  - `lists`（首屏，展示名“概览”）：待决策预览前 3 件（购买可填成交价、推迟 7 天、放弃）→ 我的清单两列入口 → 等待预览前 3 件 → 下个购物节 → 去重后的其他最近记录前 3 件。待决策和等待有查看全部入口，明确重置商品页旧筛选。无关联商品时购物节降为信息行。全为终态时提示“暂时没有待办计划”，不再暗示数据丢失。
  - `listDetail`：清单详情（`ListDetailScreen` + `ListDetailViewModel`），顶部栏是「返回 + 筛选 + 编辑清单」；**页面自带的 `+` FAB 直接打开 `AddProductSheet`（默认预选本清单），不经添加选择面板**（全局 FAB 只在三个顶层 Tab 显示）；商品可按**优先级**与**商品类型**筛选：`ListFilterSheet`（`ui/lists/`）两组各自单选（"全部"即不筛），商品类型只铺**该清单里已经有商品的类型**（枚举按定义顺序、自定义类型去 `custom_` 前缀后排在后面，见 `ListDetailViewModel.presentCategories`），不列空类型；筛选条件、结果与决策分区（`activePriorityFilter` / `activeCategoryFilter` / `sortedProducts` / `decisionProducts` / `restProducts`）都在 `ListDetailViewModel` 里算好，筛选只影响展示列表，头部「N 件商品」与预算仍是整份清单的口径
  - `products`：全部商品含活跃和历史，标题明确各自数量；筛选后显示匹配数和筛选数量。筛选平铺状态、清单、类型、计划价、优先级、购物节，底部只有一个清除入口和完成按钮。清单选项（含未分类）用 OR 合并，不同筛选组用 AND；失效 ID 自动清理。价格筛选/排序/预算共用 `Product.plannedPrice`（目标价优先，未填则当前价）。分区为“待决策/其余”，不声称本周窗口。
  - `search`：全局搜索页（`ui/search/`），内存搜索商品（title/note/reason、类型、平台、标签、系列，**含全部状态**；状态经合并购物节与当前时间重算，清单计数仅活跃）与清单（name/description），进入页面不自动弹键盘（用户点击搜索框后再弹出）；空查询时展示"最近搜索"历史（`data/local/SearchHistoryStore.kt`，SharedPreferences + kotlinx.serialization 持久化，点击搜索结果时记录，去重、最多 8 条，可清空）
- FAB：三个顶层 Tab 显示全局添加选择（新建清单使用轻量的 `CreateListViewModel`，不重复实例化 `ListsViewModel`）；清单详情的 + 直接打开商品表单并预选来源清单。添加商品为单页表单，固定标题/关闭/保存，中间滚动；名称、目标价、动机、全部内置类型及自定义类型、优先级、可清除的提醒日期、清单归属依次展示。目标价错误时保存禁用；提交中禁止编辑、关闭与重复提交。默认归入默认清单，`reset()` 保留 `availableLists`；即使清单列表为空，也保留新建清单入口。内联新建清单成功才关闭对话框，失败保留输入。保存成功即关闭，不再强制停留成功页。
- 新建/编辑清单与商品共用固定 90% 高度表单外壳、IME 留白和关闭入口。顺序为名称、主题色、预算、紧凑预览、默认排序菜单、用途描述。表单使用 Saver 恢复基线与草稿，保存/删除中锁定关闭和修改；失败保留表单。删除仅在成功后返回。
- 清单详情支持活跃/历史切换与临时排序；头部件数、预算始终为整份清单的活跃口径。预算显示已知计划金额、预算、剩余/超额、未知价件数，不把未知价当成确定的零。商品编辑允许不加入清单；未分类是合法稳定状态，普通保存不会擅自移回默认清单。

**页面动效**：共享元素过渡的空实现与 scope 包装已移除，页面继续使用下述常规过渡。

页面切换过渡：三个底栏 Tab（lists/products/search）之间用淡入淡出（`fadeIn`/`fadeOut`，时长取 `AnimationTokens.fadeIn()`/`tweenStandard()`）；二级页（detail/listDetail/settings/about）用横向滑动 + 淡入淡出（`slideInFromRight` 入场、`slideOutToRight` 返回，时长取 `AnimationTokens.DurationScreen`/`DurationSlow`）。

**顶部间距（insets）**：根 `Scaffold` 把状态栏高度作为 `innerPadding.top` 让给了 NavHost，所以 NavHost 内的页面**不要再自己消耗状态栏**——二级页的 `TopAppBar` 都显式传 `windowInsets = WindowInsets(0, 0, 0, 0)`，否则状态栏间距会被叠加两次（顶栏整体下移一整条状态栏的高度）。顶层 Tab 页没有自己的顶栏，直接吃 NavHost 让出的间距即可；底部 dock 是有意不消费 `innerPadding.bottom` 的（见 FAB 一节）。

## 本地提醒与后台任务

通知与后台调度都在 `core/notification/`；`BuyLaterApplication.onCreate` 创建通知渠道并注册每日周期任务。

- **通知渠道 / 权限**：渠道 id `buy_later_reminders`（`BuyLaterApplication.CHANNEL_ID`，名称"购买提醒"）；Android 13+（`SDK_INT >= TIRAMISU`）才检查并申请 `POST_NOTIFICATIONS` 运行时权限，设置页"每日提醒"开关打开且未授权时发起申请，用户拒绝则回退关闭开关
- **每日提醒**（`ReminderWorker`）：`ReminderScheduler.schedule()` 注册唯一的每日 `PeriodicWorkRequest`（`ExistingPeriodicWorkPolicy.KEEP`、无网络约束）；执行时先读 `SettingsPreferences.getNotificationsEnabled()`，关闭则直接返回。三类提醒的窗口判定是纯函数 `ReminderRules`（`now` 可注入，单测 `ReminderRulesTest`）：购物节临近（未来 1~3 天）、冷静期结束（已到期且未超 3 天）、提醒日期（今天起 0~3 天）。`ReminderScheduler.setEnabled()` 随设置开关注册/取消周期任务
- **去重**：`ReminderDeliveryStore`（SharedPreferences）按含日期/截止时间的键记录已投递的提醒，记录保留 180 天，避免周期任务浮动窗口重复打扰；已通过 `res/xml/backup_rules.xml` 与 `data_extraction_rules.xml` 从系统自动备份排除
- **精确提醒**（`ExactReminderPlanner`）：为冷静期结束 / 提醒日期到期的商品排一次性 WorkManager 任务，在到期后尽力触发，不承诺精确时刻（周期 Worker 仍是兜底）；商品进入终态或删除时取消对应任务
- **状态刷新**（`RefreshProductStatusScheduler`，与 `ReminderScheduler` 同在 `ReminderScheduler.kt`；`RefreshProductStatusWorker`）：每日用 `computePersistentStatus(product, now, festivals)`（**必须传合并后的节日列表**）在单事务里把满足条件的商品刷成 READY_TO_BUY / REVIEW_DUE，只更新 status、不触碰 `updatedAt`
- **点击通知深链**：`NotificationHelper.showReminder(...)` 把商品 id 放进 PendingIntent extra，`MainActivity.handleNotificationIntent` 读出后经 `MainScaffold(notificationProductId = ...)` 跳到该商品详情页；通知 id 由"标题 + 商品"共同决定，不同商品的同类提醒不会互相覆盖
- **Hilt Worker 工厂已接线**：`BuyLaterApplication` 实现 `Configuration.Provider`，注入 `HiltWorkerFactory`；Manifest 移除默认 `WorkManagerInitializer`，保留其他 Startup 初始化。`WorkerWiringTest` 用实际 WorkManager 验证两个 Worker 的构造与执行（需设备）。

## 购物节自定义系统

- `FestivalDateStore`（SharedPreferences）存储：自定义日期覆盖、内置节软删除标记、自定义节列表（kotlinx.serialization 序列化的 `CustomFestivalEntry`）
- `FestivalRepository`（接口在 `domain/repository/`，实现 `FestivalRepositoryImpl` 在 data 层）**只读**：`loadPresetFestivals()` 加载混合列表（内置未被删 + 自定义），用户自定义日期优先；内置购物节日期解析到"下一次发生"（滚年），自定义节（id 以 `custom_` 开头）为一次性日期不滚年。`loadPresetFestivalsFlow()` 发射存储变化——需要响应变化的界面订阅它，不要手动重算
- 节日日期在 UI 上可见：添加/编辑/筛选面板的节日 pill 与详情页信息行均显示"名称 · M月d日"，格式化用 `core/util/DateFormatter.kt` 的 `formatFestivalDate`
- ⚠️ 自定义节的写入 API（`addCustomFestival` / `updateFestivalDate` / `deleteFestival`）与 `FestivalDateStore` 的写方法已删除，读取侧与 `snapshot()` / `restore()`（备份导出/恢复用）保留：持久化的自定义节数据仍会被读取和备份，但应用内**无法新增/修改/删除**自定义节；如需恢复管理能力，要在 data 层补回写方法并在界面层加入口
- ⚠️ 自定义购物节的持久化依赖 kotlinx.serialization **编译器插件**（`org.jetbrains.kotlin.plugin.serialization`）。插件缺失时 `@Serializable` 不会生成 serializer，运行时才抛异常（曾被静默吞掉导致自定义购物节丢失）

## 数据模型

核心实体在 `domain/model/`：
- `Product` — 商品（id, title, createdAt, updatedAt 必填，其余字段都有默认值：reason, categoryId, status, priority, tags, currentPrice, targetPrice, platform, url, festivalId, reminderDate, coolingStartAt, coolingEndAt, seriesName, listIds, note, purchasedAt, purchasedPrice, abandonedReason, festivalDate）
- `ProductStatus` — 9 个状态：CAPTURED / COOLING / REVIEW_DUE / WAITING_PRICE / WAITING_FESTIVAL / WAITING_DATE / READY_TO_BUY / BOUGHT / ABANDONED。WAITING_DATE 表示未来的回顾日期。显示层与持久层共用 `computePersistentStatus`；显式冷静与待复盘优先于已满足的价格/日期条件。
- `Priority` — 枚举：MUST_BUY/OPTIONAL/CASUAL（对应 5/3/1 星，文案：高优先级/想要/只是看看）
- `ShoppingFestival` — 购物节（id, name, date, color）；内置节定义与滚年计算在同文件
- `CustomFestivalEntry` — 自定义购物节的持久化条目（@Serializable）
- `ShoppingList` — 清单（含 `ListSortRule` 排序规则，`rule.sort(products)` 是唯一的排序实现）
- `ProductCategory` — 枚举：GAME_CART/DIGITAL_GAME/DLC/GAME_CONSOLE/GAME_ACCESSORY/DIGITAL/PERIPHERAL/COLLECTIBLE/DAILY/FOOD/OTHER（自带 `emoji`，不要再写第二份 id→emoji 映射）
- 规则型模型：`DecisionPartition`（`partitionDecisionDue`：把商品划分为"待决策 + 其余"两层，互斥）、`ProductActions`（详情页操作：至多 1 个主按钮，次操作 ≤2 个时平铺为文字按钮、超过 2 个收进"更多"菜单（`DropdownMenu`）；`DeleteProduct` 在所有状态可用，编辑条件走 TopBar 入口不在操作列表中；CAPTURED 状态以冷静 7 天为主操作，购买记录作为次操作可达。曾经的 `SmartGroups` / `HomeSections` / `MonthlyDecisionReview` / `ReviewStats` 已随分组与首页改造一并删除

注：`Budget` 领域模型已删除，`BudgetEntity` 表仍然保留（勿在迁移中删表），但 `BudgetDao` 已删除（`data/local/dao/` 现只剩 `ProductDao.kt` / `ShoppingListDao.kt`）。`Product.purchaseStrategy` / `Product.budgetGroupId` / `Product.lastActionAt` 也已从领域层移除（DB 列保留以兼容 schema：purchaseStrategy/budgetGroupId 映射时恒为 null，lastActionAt 的 toDomain 忽略、toEntity 写出恒定值 createdAt；`ProductDao.updateStatus` 仍写该列，后台 Worker 在用）。

Room 实体在 `data/local/entity/`，通过 `ProductMapper.kt` 的扩展函数与 domain 模型互转。实体同时用于 JSON 备份，因此**新增字段必须给默认值**（否则旧备份解析失败）。

数据库版本迁移：当前 version=10，迁移链 `MIGRATION_2_3` → `3_4` → `4_5` → `5_6` → `6_7` → `7_8` → `8_9` → `9_10` 完整（均在 `AppDatabase.kt` 中），迁移测试在 `AppDatabaseMigrationTest.kt` 中**执行真实的 Migration 对象**（通过 `JdbcSupportDatabase` 把 sqlite-jdbc 连接包装成 `SupportSQLiteDatabase`）。升级数据库时新增 migration、更新 version、补测试，并保证链条连续。

## 其他功能入口

- **详情页“编辑商品”**：固定标题/关闭/保存，中间直接展开商品信息、决策条件、补充记录；减少分段编号和重复说明。可改清单归属（含未分类）、自定义类型、冷静期、标签和系列；购买记录不因编辑改变。商品链接仅允许完整 http/https URL，无嵌入凭据。草稿支持状态恢复，保存中禁止关闭与重复提交。
- **设置页**：`ui/settings/`，分「偏好」（主题 SYSTEM/LIGHT/DARK、每日提醒开关）与「数据」（导出备份 / 从备份恢复 / 关于入口）；主题切换经 `SettingsPreferences`（DataStore，从旧 SharedPreferences 一次性迁移）订阅生效，通知开关联动 `ReminderScheduler.setEnabled`
- **JSON 备份导出/恢复**：设置页入口，`data/backup/`。`BackupSerializer` 用 kotlinx.serialization 直接映射 Room 实体（无中间 Map 层），负责版本校验与内容校验；备份内容含商品、清单、购物节（`festivalDates`）与设置（`settings` + `preferencesIncluded`），恢复时用 DAO 批量接口在单事务内全量替换；若备份带设置，恢复后同步通知开关。`BackupManager` 负责 SAF 读写
- **深色主题**：设置页切换 SYSTEM / LIGHT / DARK，见"主题系统"节
- **全局动效缩放**：`MainActivity.syncMotionScale()` 读取系统 animator/transition/window 三个动画 scale 取最小值写入 `AnimationTokens.motionScale`（由 `mutableFloatStateOf` 驱动，切回前台时可触发重组），跟随系统"移除动画"设置；`onResume` 也会重新同步
- **启动画面**：`androidx.core:core-splashscreen`，`MainActivity.onCreate` 开头调用 `installSplashScreen()`；启动主题 `Theme.BuyLater.Splash`（`res/values/themes.xml` 与 `values-night/themes.xml`）挂在 Manifest 的 Activity 上，背景与 `AppWarmBg` 深浅两色保持一致（防冷启动白屏闪烁），结束后回落到 `Theme.BuyLater`

## 测试

单元测试在 `app/src/test/`（330 用例；新增测试后以当前 XML 报告为准），使用：
- JUnit 4 + Coroutines Test
- MockK（mock Repository / UseCase）
- Turbine（测试 Flow）

测试脚手架（**优先复用，不要新建夹具**）：
- `testing/TestFixtures.kt` — `product(...)` / `productEntity(...)` / `shoppingList(...)` / `festival(...)`，默认值齐全，各测试只覆盖关心的字段
- `testing/MainDispatcherRule.kt` — `@get:Rule val mainDispatcherRule = MainDispatcherRule()`，替代手写 `Dispatchers.setMain/resetMain`

ViewModel 测试模式：mock Repository → 创建 ViewModel → `advanceUntilIdle()` 后断言 `uiState`。

UI 测试在 `app/src/androidTest/`（`DesignComponentsTest` / `AddProductFormTest` / `ProductEditFormTest` / `AddEditListSheetTest` / `AppBottomSheetDragTest` / `Migration7To8Test`）：用 `createComposeRule()` + `AppTheme { }` 挂载**纯状态组件**（state 传入、回调改写 state，不依赖 Hilt/ViewModel；`internal` 组件在 androidTest 中可直接访问），断言首屏该显示什么、折叠展开后该出现什么、按钮何时可点；`AppBottomSheetDragTest` 用 `performTouchInput` 的下拉手势断言"拉多远才关弹窗"（短下拉回弹、够远才关闭，并与 `dragScale = 1f` 的默认灵敏度对照）；**需要连接设备/模拟器才能跑**（`connectedDebugAndroidTest`，可按类过滤：`-Pandroid.testInstrumentationRunnerArguments.class=...`，注意 `connectedDebugAndroidTest` 不支持 `--tests`），没有设备时只能验证到 `compileDebugAndroidTestKotlin` 通过。

## 依赖版本

- Gradle: 9.1.0（wrapper）/ AGP: 8.13.0
- MockK: 1.14.9（JDK 25 下需 1.14+，1.13.x 的 Byte Buddy 不支持 class file 69）

- Kotlin: 2.2.20（含 `kotlin.plugin.compose` 与 `kotlin.plugin.serialization` 两个编译器插件；KSP 2.2.20-2.0.4，默认 KSP2）
- Compose BOM: 2025.06.00（compose/foundation 1.8.2、material3 1.3.2；共享元素 API 参数 `state` 已改名 `sharedContentState`）
- Room: 2.8.5（KSP2 要求 Room 2.7+，勿降回 2.6.x）
- Hilt: 2.57.2（androidx.hilt: 1.3.0；`hiltViewModel` 已全仓迁至 `androidx.hilt.lifecycle.viewmodel.compose` 包）
- Navigation Compose: 2.9.0（声明 2.8.5 被 hilt-navigation-compose 1.3.0 传递拉高）
- WorkManager: 2.9.0 + androidx.hilt:hilt-work 1.3.0；Application 使用 HiltWorkerFactory 自定义初始化，见“本地提醒与后台任务”。
- DataStore Preferences: 1.1.1（`SettingsPreferences` 主题/通知开关、`FilterPreferences` 筛选条件）
- kotlinx.serialization: 1.6.3

## 文档

- 编码规范：`doc/coding.md`（已对照本文件与实际代码修订；如有出入仍以本文件为准）
- 现行设计基准：`前端设计/opendesign/`；`前端设计/mobile-*.html` 仅为历史资料，不代表当前页面结构
- 产品设计文档：`doc/BuyLater_最终项目设计文档.md`（2026-06 原始定义，部分范围已在迭代中调整，文首有阅读提示）
- 历史过程记录：`doc/archive/`（task_plan / progress / findings，仅作追溯用）

## 2026-10-16 全量修复后的规则补充

- `Product.festivalDate` 是用户选择的具体发生日期；Room v10 增加可空列，旧备份仍可读取。新绑定固定日期，旧记录只对未改日期的预设兼容滚年，不允许已删除或改期的节日被原始月日覆盖。
- `AppClock` 由 Activity 在前台每 30 秒及恢复时刷新，日期变化时刷新节日仓库；`LocalAppNow` 使用 `compositionLocalOf` 避免每 30 秒触发全树重组；首页、商品、搜索、详情和清单详情订阅同一时钟，不靠数据库变更刷新到期状态。
- 记录中主操作为开始冷静 7 天；等待/冷静态主操作为调整计划；购买标记作为事实记录始终可达但不突出绕过约束。重新想买前说明重置范围并确认，写入成功后才关闭确认框。所有决策写入有提交锁和失败提示；异常缺失 `coolingEndAt` 的 `COOLING` 记录自动落回 `REVIEW_DUE` 不卡死。
- 通知默认偏好关闭；Android 13+ 才检查/申请 `POST_NOTIFICATIONS` 权限（保障 Android 8–12 正常发通知）；设置展示系统通知是否开放，授权成功才开启，并在恢复前台检查系统/渠道状态。备份恢复后对账一次性提醒；通知导航请求有独立序号，处理后消费，支持重复点击同一商品。
- JSON 导出格式为 v3，含 `format=BuyLater`，在单 Room 事务内导出快照；旧 v1/v2 必须包含 version 和 products/shoppingLists/crossRefs 数组才允许恢复，v1 旧状态自动归一，并校验清单名称/ID 与路由安全字符，不接受无关 JSON 或缺结构对象作为空备份。恢复在 `Dispatchers.IO` 执行且兜底保留默认清单，DAO 写入统一使用 `@Upsert`。恢复为覆盖型操作，期间禁止重复提交并说明是否覆盖设置。
- 金额最多两位小数，输入须有限且在 0..999999999.99；价格与预算输入框统一使用 `KeyboardType.Decimal`；展示保留分，不四舍五入到元。计划价采用目标价优先，当前价是用户手动更新值，不承诺自动采价。
- 浅色次级/弱文字令牌保持清晰对比层级：`LightFgSecondary` `#5E564E` 深于 `LightFgMuted` `#756B61`，深色弱文字 `#AAA095`；`MainActivity` 同步状态栏与导航栏深浅色；SelectablePill 统一提供选中语义；搜索框采用最小高度而非固定 48dp。日期选择是整行点击，清除/重置等使用触控尺寸令牌。
- 当前关于只有设置弹窗一份；依赖许可在 `res/raw/open_source_notices.txt`，不再列未声明的 Coil。没有共享元素空 modifier 或未接路由的 AboutScreen。
- 当前探查报告是历史基线；修复映射及验证结果见 `doc/App全量修复-2026-10-16.md`。没有设备时不得把 AndroidTest 编译通过写成已通过实机/视觉验收。
