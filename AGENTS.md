# AGENTS.md

This file provides guidance to Codex (Codex.ai/code) when working with code in this repository.

## 项目定位

BuyLater — 个人购物计划管理 Android App。帮助用户记录"想买但暂时不买"的商品，在购物节、降价时提醒决策。定位为"反购物车"：不是帮你买得更划算，而是帮你判断该不该买。

## 构建命令

```bash
# 构建 Debug APK（项目无 gradlew，用 wrapper jar）
cd android
java -jar gradle/wrapper/gradle-wrapper.jar assembleDebug

# 编译验证
java -jar gradle/wrapper/gradle-wrapper.jar compileDebugKotlin

# 安装到手机（adb 路径根据本机 SDK 调整）
D:/androidsdk/platform-tools/adb.exe install -r app/build/outputs/apk/debug/app-debug.apk

# 构建 Release AAB
java -jar gradle/wrapper/gradle-wrapper.jar bundleRelease

# 运行单元测试（Android Studio 中可以 ✓，CI 不可用）
java -jar gradle/wrapper/gradle-wrapper.jar testDebugUnitTest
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
- ViewModel 通过 `@HiltViewModel @Inject constructor(Repository)` 注入
- `StateFlow.stateIn(viewModelScope, WhileSubscribed(5000), initialValue)` 用于将 Flow 转为热流
- 第一个 awaitItem() 拿到的是 initialValue，测试需跳过
- `ProductMapper.kt` 中 `ProductEntity.toDomain()` 和 `Product.toEntity()` 做映射

## 主题系统

设计系统在 `core/theme/`，为陶土暖色系（自然主义风格），支持浅色/深色双主题：

- **颜色**（`Color.kt`）：`AppColors` 数据类集中定义全部令牌，`LightAppColors` / `DarkAppColors` 两份实例经 `LocalAppColors`（CompositionLocal）按主题提供。调用点使用 `App*` 顶层 `@Composable` getter，写法不变、自动随主题切换：
  - `AppWarmBg`（页面背景）/ `AppCardBg`（卡片背景）/ `AppSubtleBg`（弱强调背景）/ `AppDisabledBg`（禁用背景）
  - `AppFg`（主文字）/ `AppFgTitle`（标题）/ `AppFgSecondary`（次级）/ `AppFgMuted` / `AppFgTertiary`（最弱/未选中）
  - `AppAccent`（主强调色：浅色 `0xFFC65F3A` 陶土色 / 深色 `0xFFE08F72`）/ `AppAccentStrong`
  - `AppBorder` / `AppBorderSubtle`（分割线）/ `AppShadow`
  - `AppStatusAttention` / `AppStatusDot`（状态点）/ `AppSuccess` / `AppDestructive`
- **字号**（`Type.kt` 的 `AppTypography`）：Material3 Typography 全集，常用 `displaySmall` 22sp（页面标题）、`headlineMedium` 20sp Medium（区块标题）、`bodyLarge` 17sp / `bodyMedium` 15sp（正文）、`labelMedium` 12sp / `labelSmall` 11sp（标签、底部导航）
- **圆角**（`Shape.kt`）：`AppShapes`（8/12/18/20/24 dp）+ 专用常量 `CardCorner` 20dp（卡片）、`SheetCorner` 28dp（底部弹窗）、`PillCorner` 22dp（胶囊）、`SmallPillCorner` 14dp（小 pill/Tab）
- **深色主题**：已支持。设置页可切换 SYSTEM / LIGHT / DARK（`SettingsPreferences.ThemeMode`），`AppTheme` 据此提供对应 `AppColors`
- 注意：`ProductStatus` 枚举自带状态色 `color: Long`（如 CAPTURED 蓝、COOLING 紫），与主题令牌是两套颜色

## 核心 UI 组件

`core/design/` 目录是可复用组件库，修改前请先检查：
- `StatusChip(status)` — 状态胶囊标签（使用 ProductStatus 自带状态色）
- `ProductRow(product, onClick)` — 商品列表行
- `AppSearchBar(query, onQueryChange)` — 搜索输入框（`SearchBar.kt`）
- `FilterChipRow(...)` — 横向可滚动筛选标签
- `EmptyState(...)` — 空状态占位
- `BudgetBar(percentage)` — 预算进度条
- `SectionCard(...)` — 区块卡片容器
- `Placeholder.kt` — 占位组件
- `animation/` — `AnimationTokens`（时长/曲线令牌）、`AnimatedCount`、`PressableScale`、`StaggeredVisibility`

注意：`AppTag`、`AnimatedCount`、`PressableScale`、`StaggeredVisibility` 当前无调用点，改动前先确认是否仍需要。

## 导航结构

`ui/shared/navigation/MainScaffold.kt` 是根组件，包含：
- `BottomBar`：三 Tab（首页 → 想买清单 → 信息汇总）
- `NavHost`：七个路由（定义在 `ui/shared/navigation/Screen.kt`）：
  `home` / `wishlist` / `festival` / `detail/{productId}` / `listDetail/{listId}` / `settings` / `about`
- FAB：全局 `+` 按钮，弹出 `AddProductSheet`（详情页自动隐藏）

页面切换使用淡入淡出过渡（`fadeIn`/`fadeOut`，时长取 `AnimationTokens.DurationNormal`）。

## 购物节自定义系统

购物节模块（已实现）：
- `FestivalDateStore`（SharedPreferences）存储：自定义日期覆盖、内置节软删除标记、自定义节列表（JSON 序列化的 `CustomFestivalEntry`）
- `FestivalRepository`（接口在 `domain/repository/`，实现 `FestivalRepositoryImpl` 在 data 层）：`loadPresetFestivals()` 加载混合列表（内置未被删 + 自定义），用户自定义日期优先；内置购物节日期解析到"下一次发生"（滚年），自定义节（id 以 `custom_` 开头）为一次性日期不滚年
- 修改日期：内置节写自定义日期覆盖，自定义节改自身日期；删除：自定义节直接移除，内置节做软删除标记
- 信息汇总页（`FestivalPlanScreen`）每个购物节有 ✏️（改日期）和 🗑（删除）按钮，删除前弹确认框

## 数据模型

核心实体在 `domain/model/`：
- `Product` — 商品（title, reason, categoryId, status, priority, purchaseStrategy, tags, currentPrice, targetPrice, platform, url, festivalId, reminderDate, coolingStartAt, coolingEndAt, seriesName, budgetGroupId, listIds, note, createdAt, updatedAt, purchasedAt, purchasedPrice, abandonedReason, lastActionAt）
- `ProductStatus` — 8 个状态枚举：CAPTURED（已记录）/COOLING（冷静中）/REVIEW_DUE（待复盘）/WAITING_PRICE（等降价）/WAITING_FESTIVAL（等购物节）/READY_TO_BUY（可购买）/BOUGHT（已购买）/ABANDONED（已放弃）。旧名 WANT/PENDING_DECISION/PURCHASED 保留为 `@Deprecated` 别名；状态计算规则见 `ProductStatusRules.kt`
- `Priority` — 枚举：MUST_BUY/OPTIONAL/CASUAL（对应 5/3/1 星，文案：高优先级/想要/只是看看）
- `ShoppingFestival` — 购物节（id, name, date, color）；内置节定义与滚年计算在同文件
- `CustomFestivalEntry` — 自定义购物节的持久化条目（@Serializable）
- `ShoppingList` — 清单（含 `ListSortRule` 排序规则）
- `ProductCategory` — 枚举：GAME_CART/DIGITAL_GAME/DLC/GAME_CONSOLE/GAME_ACCESSORY/DIGITAL/PERIPHERAL/COLLECTIBLE/DAILY/FOOD/OTHER
- 其他规则型模型：`SmartGroups`（智能分组）、`ProductActions`（详情页动态操作）、`HomeSections`（首页区块组装）、`FestivalProductMap`（购物节商品聚合）、`PurchaseStrategy`

注：`Budget` 领域模型已删除，但 `BudgetEntity` 表与 `BudgetDao` 仍保留在数据库中（勿在迁移中删表）。

Room 实体在 `data/local/entity/`，通过 `ProductMapper.kt` 的扩展函数与 domain 模型互转。

数据库版本迁移：当前 version=7，迁移链 `MIGRATION_2_3` → `MIGRATION_3_4` → `MIGRATION_4_5` → `MIGRATION_5_6` → `MIGRATION_6_7` 完整（均在 `AppDatabase.kt` 中）。升级数据库时新增 migration、更新 version，并保证链条连续。

## 其他功能入口

- **详情页"编辑条件"**：`ui/detail/EditConditionsSheet.kt`，在商品详情页修改购买条件（目标价、购物节、提醒日期等）
- **JSON 备份导出/恢复**：设置页入口，`data/backup/`（`BackupManager` + `BackupSerializer` 严格校验），导出商品和清单为 JSON；恢复为全量替换（先清后插，单事务）
- **深色主题**：设置页切换 SYSTEM / LIGHT / DARK，见"主题系统"节

## 测试

单元测试在 `app/src/test/`，使用：
- JUnit 4 + Coroutines Test
- MockK（mock Repository）
- Turbine（测试 Flow）

运行单个测试类：
```bash
java -jar gradle/wrapper/gradle-wrapper.jar testDebugUnitTest --tests "com.buylater.ui.wishlist.WishlistViewModelTest"
```

ViewModel 测试模式：mock Repository → 创建 ViewModel → 用 Turbine 的 `test {}` 收集 StateFlow → 验证发射的值。

## 依赖版本

- Kotlin: 1.9.24
- Compose BOM: 2024.06.00
- Room: 2.6.1
- Hilt: 2.50
- Navigation Compose: 2.7.7
- Coil: 2.6.0（图片加载）
- WorkManager: 2.9.0（提醒调度）

## 设计参考

- 全部页面原型：`前端设计/mobile-*.html`
- 产品设计文档：`前端设计/mqbu58pq-BuyLater_最终项目设计文档.md`（竞品分析、MVP 范围、版本规划）
- 编码规范：`doc/coding.md`
