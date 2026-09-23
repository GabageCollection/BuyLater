# AGENTS.md

This file provides guidance to AI coding agents working in this repository.

## 项目定位

BuyLater — 个人购物计划管理 Android App。帮助用户记录"想买但暂时不买"的商品，在购物节、降价时提醒决策。定位为"反购物车"：不是帮你买得更划算，而是帮你判断该不该买。

## 环境要求

- JDK 25（Gradle 9.1 + Kotlin 2.2.20 起可在 JDK 25 上运行；Android Studio 自带 jbr 即可，无需另装 JDK。注意 `jvmTarget` 仍为 17，产物字节码不变）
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
- 把 Flow 转成热流用 `StateFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initialValue)`；不要手写 `MutableStateFlow + collect { _state.value = it }`（`ListsViewModel` 等仍需在数据更新时保留瞬态 UI 字段的场景除外，用 `combine { ... _uiState.value.copy(...) }.collect` 模式）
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
- **字号**（`Type.kt` 的 `AppTypography`）：Material3 Typography 全集，常用 `displaySmall` 22sp（页面标题）、`headlineMedium` 20sp Medium（区块标题）、`bodyLarge` 17sp / `bodyMedium` 15sp（正文）、`labelMedium` 12sp / `labelSmall` 11sp（标签、底部导航）
- **圆角**（`Shape.kt`）：`AppShapes`（8/12/18/20/24 dp）+ 专用常量 `CardCorner` 20dp（卡片）、`SheetCorner` 28dp（底部弹窗）、`PillCorner` 22dp（胶囊）、`SmallPillCorner` 14dp（小 pill/Tab）、`IconTileCorner` 14dp（图标底色块）、`DockCorner` 32dp（底部导航 dock）。**不要在业务文件里再定义圆角别名常量或硬编码数值**，直接用这些令牌；正圆用 `CircleShape`
- **深色主题**：已支持。设置页可切换 SYSTEM / LIGHT / DARK（`SettingsPreferences.ThemeMode`），`AppTheme` 据此提供对应 `AppColors`
- **M3 容器槽位**：`surfaceContainerLow` / `surfaceContainerHigh` / `surfaceContainerHighest` 已在 `Theme.kt` 映射为暖白/暖灰层级，供 M3 组件自身（`AlertDialog`、`DatePicker` 等）取容器色；业务代码仍用 `AppCardBg` 等令牌，不要直接读 M3 的 `surface*`
- 状态色**不做**深浅两套映射：`StatusChip` 按"是否需要关注"使用 `AppAccentStrong` / `AppFgMuted` 两种呈现（曾经的 `StatusColors.kt` 与 `ProductStatus.color` 已删除，不要再引入第二套状态色）

## 核心 UI 组件

`core/design/` 目录是可复用组件库，修改前请先检查：
- `StatusChip(status)` — 状态胶囊标签，展示三档简化文案（`ProductStatus.simpleDisplayName`：记录中/等待中/该做决定了/已购买/已放弃）；8 状态枚举的完整 `displayName` 仅用于筛选等内部语义场景
- `SelectablePill(label, selected, onClick, modifier, bordered, selectedContainerColor, leadingDotColor)`（`SelectablePill.kt`）— **全项目唯一的可选 pill**（快速标签、筛选面板、表单选项共用）；`ProductFilterPanel.kt` 的私有 `FilterChip`（传 `bordered = true`）是它的薄封装
- `Modifier.cardChrome()`（`CardChrome.kt`）— 卡片标准外壳：20dp 圆角 + 1dp 暖灰描边 + 卡片背景，无阴影；卡片内边距用 `Dimens.CardPadding`
- `Dimens`（`Dimens.kt`）— 布局尺寸令牌：`DockHeight` / `DockBottomOffset` / `BottomDockClearance` / `TopActionSize`（顶部图标按钮）/ `CardPadding`
- `ProductRow(product, onClick, showStatusChip)` — 商品列表行；`showStatusChip = false` 时隐藏状态点与状态文案（概览页等已在外层展示状态的场景用）
- `AppSearchBar(query, onQueryChange)` — 搜索输入框（`SearchBar.kt`）
- `EmptyState(...)` — 空状态占位
- `BudgetBar(percentage)` — 预算进度条
- `SectionCard(...)` — 区块卡片容器
- `AppBottomSheet(onDismiss, sheetState, content)` — 统一的底部弹窗外壳（28dp 顶圆角 + 拖拽条 + 卡片背景）；新弹窗一律用它，不要再手写 `ModalBottomSheet` 的 chrome
- `Placeholder.kt` / `Skeletons.kt` — 占位与骨架屏
- `GroupHeader(title, count, expanded, onToggle, description)`（`GroupHeader.kt`）— 可折叠分区标题行（描述为可选参数），商品概览页与清单详情页共用
- `parseColorHex(hex)`（`ColorHex.kt`）— 清单颜色解析，hex 非法时回退主文字色
- `animation/AnimationTokens` — 时长/曲线令牌；`animation/Pressable.kt` 的 `Modifier.pressableClickable(onClick, haptic, enabled)` — 卡片/胶囊等主要可点击元素的统一按压反馈（替代裸 `clickable`；列表项传 `haptic = false`）

表单输入组件在 `ui/add/AddSheetComponents.kt`（`AppTextField` / `PrimaryButton` / `SecondaryButton` / `FieldBlock` / `StepTitle` / `StepHeader` / `SaveSuccessContent`），详情页编辑弹窗、商品筛选面板与清单编辑弹窗也复用它们；选项 pill 一律用 `core/design` 的 `SelectablePill`。

共享表单块在 `ui/shared/form/ProductFormFields.kt`（`CategoryFieldBlock` / `PriorityFieldBlock` / `PriceFieldsBlock` / `FestivalPillsBlock` / `ReminderDateField` / `MoreFieldsBlocks` 等），添加商品流程与详情页编辑弹窗共用。输入校验与日期工具在 `core/util`：`validatePriceInput`（`PriceFormatter.kt`，非法输入返回 null）、`parseReminderDate` / `localDateFromPickerMillis`（`DateFormatter.kt`）。

## 导航结构

`ui/shared/navigation/MainScaffold.kt` 是根组件，包含：
- `BottomBar`：三 Tab（清单 → 商品 → 搜索），图标为 `res/drawable/` 下的 `ic_lists.xml` / `ic_products.xml` / `ic_search.xml` 矢量图；选中态为图标回弹缩放 + 着色，**无选中指示条**（有意用裸 `clickable(indication = null)`，避免叠加按压反馈）
- `NavHost`：七个路由（定义在 `ui/shared/navigation/Screen.kt`）：
  `lists` / `products` / `search` / `detail/{productId}` / `listDetail/{listId}` / `settings` / `about`
  - `lists`（首屏）：全部购物清单的两列网格展示 + 新建/编辑/删除清单（`ui/lists/`），顶部有设置入口
  - `products`：全部商品概览（`ui/products/`），筛选面板（清单区块含"未分类"chip + 状态三组筛选 + 折叠的"更多筛选"（优先级/价格区间）+ 购物节）+ "本周需决策/其余"两层列表；**没有搜索栏**，搜索集中在搜索页
  - `search`：全局搜索页（`ui/search/`），内存搜索商品（title/note/reason，**含全部状态**）与清单（name/description），进入页面不自动弹键盘（用户点击搜索框后再弹出）；空查询时展示"最近搜索"历史（`data/local/SearchHistoryStore.kt`，SharedPreferences + kotlinx.serialization 持久化，点击搜索结果时记录，去重、最多 8 条，可清空）
- FAB：全局 `+` 按钮，默认浮于 dock 栏上方（不加额外下移偏移，避免与 dock 重叠），弹出 `AddProductSheet`（详情页自动隐藏）；添加流程默认一步完成（名称 + 可选动机 + "保存"），"添加更多条件"进入 CONDITION（价格/购物节/提醒）与 OPTIONS（类型/优先级/冷静期/清单/标签等）两步

页面切换过渡：三个底栏 Tab（lists/products/search）之间用淡入淡出（`fadeIn`/`fadeOut`，时长取 `AnimationTokens.fadeIn()`/`tweenStandard()`）；二级页（detail/listDetail/settings/about）用横向滑动 + 淡入淡出（`slideInFromRight` 入场、`slideOutToRight` 返回，时长取 `AnimationTokens.DurationScreen`/`DurationSlow`）。

## 购物节自定义系统

- `FestivalDateStore`（SharedPreferences）存储：自定义日期覆盖、内置节软删除标记、自定义节列表（kotlinx.serialization 序列化的 `CustomFestivalEntry`）
- `FestivalRepository`（接口在 `domain/repository/`，实现 `FestivalRepositoryImpl` 在 data 层）**只读**：`loadPresetFestivals()` 加载混合列表（内置未被删 + 自定义），用户自定义日期优先；内置购物节日期解析到"下一次发生"（滚年），自定义节（id 以 `custom_` 开头）为一次性日期不滚年。`loadPresetFestivalsFlow()` 发射存储变化——需要响应变化的界面订阅它，不要手动重算
- 节日日期在 UI 上可见：添加/编辑/筛选面板的节日 pill 与详情页信息行均显示"名称 · M月d日"，格式化用 `core/util/DateFormatter.kt` 的 `formatFestivalDate`
- ⚠️ 自定义节的写入 API（`addCustomFestival` / `updateFestivalDate` / `deleteFestival`）与 `FestivalDateStore` 的写方法已删除，读取侧与 `snapshot()` / `restore()`（备份导出/恢复用）保留：持久化的自定义节数据仍会被读取和备份，但应用内**无法新增/修改/删除**自定义节；如需恢复管理能力，要在 data 层补回写方法并在界面层加入口
- ⚠️ 自定义购物节的持久化依赖 kotlinx.serialization **编译器插件**（`org.jetbrains.kotlin.plugin.serialization`）。插件缺失时 `@Serializable` 不会生成 serializer，运行时才抛异常（曾被静默吞掉导致自定义购物节丢失）

## 数据模型

核心实体在 `domain/model/`：
- `Product` — 商品（id, title, createdAt, updatedAt 必填，其余字段都有默认值：reason, categoryId, status, priority, tags, currentPrice, targetPrice, platform, url, festivalId, reminderDate, coolingStartAt, coolingEndAt, seriesName, listIds, note, purchasedAt, purchasedPrice, abandonedReason）
- `ProductStatus` — 8 个状态枚举：CAPTURED（已记录）/COOLING（冷静中）/REVIEW_DUE（待复盘）/WAITING_PRICE（等降价）/WAITING_FESTIVAL（等购物节）/READY_TO_BUY（可购买）/BOUGHT（已购买）/ABANDONED（已放弃）。`fromId()` / `fromIdOrNull()` 兼容旧 id（want/pending/purchased）；状态计算规则见 `ProductStatusRules.kt`；对外展示用 `simpleDisplayName` 三档简化文案（记录中/等待中/该做决定了/已购买/已放弃），见 `StatusChip`
- `Priority` — 枚举：MUST_BUY/OPTIONAL/CASUAL（对应 5/3/1 星，文案：高优先级/想要/只是看看）
- `ShoppingFestival` — 购物节（id, name, date, color）；内置节定义与滚年计算在同文件
- `CustomFestivalEntry` — 自定义购物节的持久化条目（@Serializable）
- `ShoppingList` — 清单（含 `ListSortRule` 排序规则，`rule.sort(products)` 是唯一的排序实现）
- `ProductCategory` — 枚举：GAME_CART/DIGITAL_GAME/DLC/GAME_CONSOLE/GAME_ACCESSORY/DIGITAL/PERIPHERAL/COLLECTIBLE/DAILY/FOOD/OTHER（自带 `emoji`，不要再写第二份 id→emoji 映射）
- 规则型模型：`DecisionPartition`（`partitionDecisionDue`：把商品划分为"本周需决策 + 其余"两层，互斥）、`ProductActions`（详情页操作：至多 1 个主按钮，次操作 ≤2 个时平铺为文字按钮、超过 2 个收进"更多"菜单（`DropdownMenu`）；`DeleteProduct` 在所有状态可用，编辑条件走 TopBar 入口不在操作列表中；CAPTURED 状态无主按钮。曾经的 `SmartGroups` / `HomeSections` / `MonthlyDecisionReview` / `ReviewStats` 已随分组与首页改造一并删除

注：`Budget` 领域模型已删除，`BudgetEntity` 表仍然保留（勿在迁移中删表），但 `BudgetDao` 已删除。`Product.purchaseStrategy` / `Product.budgetGroupId` / `Product.lastActionAt` 也已从领域层移除（DB 列保留以兼容 schema：purchaseStrategy/budgetGroupId 映射时恒为 null，lastActionAt 的 toDomain 忽略、toEntity 写出恒定值 createdAt；`ProductDao.updateStatus` 仍写该列，后台 Worker 在用）。

Room 实体在 `data/local/entity/`，通过 `ProductMapper.kt` 的扩展函数与 domain 模型互转。实体同时用于 JSON 备份，因此**新增字段必须给默认值**（否则旧备份解析失败）。

数据库版本迁移：当前 version=9，迁移链 `MIGRATION_2_3` → `3_4` → `4_5` → `5_6` → `6_7` → `7_8` → `8_9` 完整（均在 `AppDatabase.kt` 中），迁移测试在 `AppDatabaseMigrationTest.kt` 中**执行真实的 Migration 对象**（通过 `JdbcSupportDatabase` 把 sqlite-jdbc 连接包装成 `SupportSQLiteDatabase`）。升级数据库时新增 migration、更新 version、补测试，并保证链条连续。

## 其他功能入口

- **详情页"编辑商品"**：`ui/detail/EditConditionsSheet.kt`，在商品详情页编辑名称、优先级、类型（自定义类型会被保留展示）、当前/目标价、购物节、提醒日期、平台、链接、备注；字段 UI 复用 `ui/shared/form/ProductFormFields.kt` 的共享表单块，与添加商品流程一致
- **JSON 备份导出/恢复**：设置页入口，`data/backup/`。`BackupSerializer` 用 kotlinx.serialization 直接映射 Room 实体（无中间 Map 层），负责版本校验与内容校验；`BackupManager` 负责 SAF 读写，恢复时用 DAO 批量接口在单事务内全量替换
- **深色主题**：设置页切换 SYSTEM / LIGHT / DARK，见"主题系统"节
- **启动画面**：`androidx.core:core-splashscreen`，`MainActivity.onCreate` 开头调用 `installSplashScreen()`；启动主题 `Theme.BuyLater.Splash`（`res/values/themes.xml` 与 `values-night/themes.xml`）挂在 Manifest 的 Activity 上，背景与 `AppWarmBg` 深浅两色保持一致（防冷启动白屏闪烁），结束后回落到 `Theme.BuyLater`

## 测试

单元测试在 `app/src/test/`（241 用例），使用：
- JUnit 4 + Coroutines Test
- MockK（mock Repository / UseCase）
- Turbine（测试 Flow）

测试脚手架（**优先复用，不要新建夹具**）：
- `testing/TestFixtures.kt` — `product(...)` / `productEntity(...)` / `shoppingList(...)` / `festival(...)`，默认值齐全，各测试只覆盖关心的字段
- `testing/MainDispatcherRule.kt` — `@get:Rule val mainDispatcherRule = MainDispatcherRule()`，替代手写 `Dispatchers.setMain/resetMain`

ViewModel 测试模式：mock Repository → 创建 ViewModel → `advanceUntilIdle()` 后断言 `uiState`。

## 依赖版本

- Gradle: 9.1.0（wrapper）/ AGP: 8.13.0
- MockK: 1.14.9（JDK 25 下需 1.14+，1.13.x 的 Byte Buddy 不支持 class file 69）

- Kotlin: 2.2.20（含 `kotlin.plugin.compose` 与 `kotlin.plugin.serialization` 两个编译器插件；KSP 2.2.20-2.0.4，默认 KSP2）
- Compose BOM: 2025.06.00（compose/foundation 1.8.2、material3 1.3.2；共享元素 API 参数 `state` 已改名 `sharedContentState`）
- Room: 2.8.5（KSP2 要求 Room 2.7+，勿降回 2.6.x）
- Hilt: 2.57.2（androidx.hilt: 1.3.0；`hiltViewModel` 已迁至 `androidx.hilt.lifecycle.viewmodel.compose` 包，旧包仍可用）
- Navigation Compose: 2.9.0（声明 2.8.5 被 hilt-navigation-compose 1.3.0 传递拉高）
- WorkManager: 2.9.0（提醒调度，Worker 经 HiltWorkerFactory 注入）
- DataStore Preferences: 1.1.1
- kotlinx.serialization: 1.6.3

## 文档

- 编码规范：`doc/coding.md`（已对照本文件与实际代码修订；如有出入仍以本文件为准）
- 全部页面原型：`前端设计/mobile-*.html`（历史原型，与现行页面结构不同步）
- 产品设计文档：`doc/BuyLater_最终项目设计文档.md`（2026-06 原始定义，部分范围已在迭代中调整，文首有阅读提示）
- 历史过程记录：`doc/archive/`（task_plan / progress / findings，仅作追溯用）
