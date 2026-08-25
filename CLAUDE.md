# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## 项目定位

BuyLater — 个人购物计划管理 Android App。帮助用户记录"想买但暂时不买"的商品，在购物节、降价时提醒决策。定位为"反购物车"：不是帮你买得更划算，而是帮你判断该不该买。

## 环境要求

- JDK 17（设置 `JAVA_HOME`）
- Android SDK 通过 Android Studio 或命令行工具安装
- Gradle wrapper 已内置，无需本地安装 Gradle

## 构建命令

项目根目录为 `android/`。没有 *nix 的 `gradlew` 脚本，Windows 可用 `gradlew.bat`，或直接调用 wrapper jar：

```bash
cd android

# 构建 Debug APK
java -jar gradle/wrapper/gradle-wrapper.jar assembleDebug
# Windows 也可
gradlew.bat assembleDebug

# 编译验证
java -jar gradle/wrapper/gradle-wrapper.jar compileDebugKotlin

# Android Lint
java -jar gradle/wrapper/gradle-wrapper.jar lintDebug

# 构建 Release AAB
java -jar gradle/wrapper/gradle-wrapper.jar bundleRelease

# 运行所有单元测试
java -jar gradle/wrapper/gradle-wrapper.jar testDebugUnitTest

# 运行单个测试类
java -jar gradle/wrapper/gradle-wrapper.jar testDebugUnitTest --tests "com.buylater.ui.wishlist.WishlistViewModelTest"

# 运行单个测试方法
java -jar gradle/wrapper/gradle-wrapper.jar testDebugUnitTest --tests "com.buylater.ui.wishlist.WishlistViewModelTest.initialState_isLoading"
```

安装到手机（adb 路径根据本机 SDK 调整）：

```bash
D:/androidsdk/platform-tools/adb.exe install -r app/build/outputs/apk/debug/app-debug.apk
```

## 架构分层

```
ui/ (Screen + ViewModel + Compose 组件)
    ↕ StateFlow
domain/ (Model + UseCase)       ← 纯 Kotlin，不依赖 Android SDK
    ↕ Repository 接口
data/ (Room Entity/DAO + Repo 实现 + Hilt DI)
```

依赖方向: `ui → domain ← data`（domain 层不依赖任何其他层）

**关键约定**:
- ViewModel 通过 `@HiltViewModel @Inject constructor(...)` 注入
- `StateFlow.stateIn(viewModelScope, WhileSubscribed(5000), initialValue)` 用于将 Flow 转为热流
- 第一个 `awaitItem()` 拿到的是 initialValue，测试需跳过
- `ProductMapper.kt` 中 `ProductEntity.toDomain()` 和 `Product.toEntity()` 做映射
- 复杂标签/列表筛选在 Kotlin 层通过 `Flow.map {}` 二次过滤，不在 SQL 做 JSON 解析
- Hilt 模块分两处：`data/di/DataModule.kt` 提供 Repository 与数据库依赖；顶层 `di/` 下的模块提供 ViewModel/UseCase 绑定
- WorkManager Worker 一律使用 `@HiltWorker` + `@AssistedInject` 注入依赖（见 `core/notification/`），禁止在 Worker 内手动 `AppDatabase.getInstance()` 或 new Repository；`BuyLaterApplication` 通过 `Configuration.Provider` 提供 `HiltWorkerFactory`

## 主题与 CSS 令牌映射

前端设计原型在 `前端设计/` 目录，CSS 令牌在 `前端设计/css/tokens.css`。Android 端的对应关系：

| CSS 变量 | Android 颜色 | 用途 |
|----------|-------------|------|
| `--accent: #0071e3` | `BuyLaterAccent = 0xFF0A84FF` | 主色 |
| `--bg: #ffffff` | `BuyLaterCard = 0xFFFFFFFF` | 卡片背景 |
| `--surface: #f5f5f7` | `BuyLaterSurface = 0xFFF5F6FA` | 表面色 |
| `--fg: #1d1d1f` | `BuyLaterFg = 0xFF1C1C1E` | 主文字 |
| `--muted: #6e6e73` | `BuyLaterMuted = 0xFF8E8E93` | 次要文字 |
| `--border-soft: #e8e8ed` | `BuyLaterDivider = 0xFFE5E5EA` | 分割线 |

字号映射（`Type.kt` 中的 `BuyLaterTypography`）：
- `displayLarge`: 22sp SemiBold — 页面标题（"BuyLater"、"想买清单"）
- `headlineMedium`: 20sp SemiBold — 区块标题（"我的购物计划"、"即将到来的购物节"等高亮区块标题等）
- `bodyLarge`: 17sp Normal — 正文
- `bodyMedium`: 14sp Normal — 商品列表项
- `labelMedium`: 12sp Medium — 标签、辅助信息
- `labelSmall`: 11sp Medium — 底部导航文字

圆角（`Shape.kt` 中的 `AppShapes`）：4/8/12/18/28 dp

## 核心 UI 组件

`core/design/` 目录是可复用组件库，修改前请先检查：
- `StatusChip(status)` — 状态胶囊标签（自动使用状态色+12%透明背景）
- `ProductRow(product, onClick)` — 商品列表行
- `AppSearchBar(query, onQueryChange)` — 搜索输入框
- `FilterChipRow(label, options, selectedId, onSelected)` — 横向可滚动筛选标签
- `EmptyState(icon, message)` — 空状态占位
- `BudgetBar(percentage)` — 预算进度条

## 导航结构

`MainScaffold.kt` 是根组件，包含：
- `BottomBar`：三 Tab（首页 → 想买清单 → 信息汇总）
- `NavHost`：五个路由（`home`/`wishlist`/`festival`/`detail/{productId}`/`listDetail/{listId}`）
- FAB：全局 `+` 按钮，弹出 `AddProductSheet`（详情页自动隐藏）

页面切换使用 Crossfade 动画（250ms），Tab 切换时图标缩放 1.15x + 颜色过渡。

## 购物节自定义系统

购物节模块最近的改动（v1.1+）：
- `FestivalDateStore`（SharedPreferences）存储：自定义日期、内置节删除标记、自定义节列表
- `loadPresetFestivals(store)` 加载混合列表（内置未被删 + 自定义），用户日期优先
- 删除购物节时，自定义的（id 以 `custom_` 开头）直接移除，内置的标记为软删除
- 信息汇总页每个购物节有 ✏️（改日期）和 ❌（删除）按钮

## 数据模型

核心实体在 `domain/model/`：
- `Product` — 商品（title, categoryId, status, priority, purchaseStrategy, tags, currentPrice, targetPrice, platform, url, festivalId, reminderDate, coolingStartAt, coolingEndAt, seriesName, budgetGroupId, listIds, note, createdAt, updatedAt, purchasedAt, purchasedPrice, abandonedReason）
- `ProductStatus` — 枚举：CAPTURED（已记录）/COOLING（冷静中）/REVIEW_DUE（待复盘）/WAITING_PRICE（等降价）/WAITING_FESTIVAL（等购物节）/READY_TO_BUY（可购买）/BOUGHT（已购买）/ABANDONED（已放弃）。WANT/PENDING_DECISION/PURCHASED 为已废弃别名，`fromId()` 兼容旧 id
- `Priority` — 枚举：MUST_BUY/OPTIONAL/CASUAL（对应 5/3/1 星）
- `ProductCategory` — 枚举：GAME_CART/DIGITAL_GAME/DLC/GAME_CONSOLE/GAME_ACCESSORY/DIGITAL/PERIPHERAL/COLLECTIBLE/DAILY/FOOD/OTHER
- `ShoppingFestival` — 购物节（name, date, isCustom）
- `Budget` — 预算（month, amount, spent）
- `ShoppingList` — 购物清单（id, name, iconName, colorHex, budgetCap, sortRule, description）
- `ListSortRule` — 清单内排序规则：CREATED_DESC/CREATED_ASC/UPDATED_DESC/PRICE_ASC/PRICE_DESC/PRIORITY_DESC/TITLE_ASC

Room 实体在 `data/local/entity/`，通过 `ProductMapper.kt` 的扩展函数与 domain 模型互转。

### 商品与清单关系

- 一个商品可以属于多个清单，多对多关系通过 `ProductListCrossRef` 关联表维护
- `ProductEntity` 本身不存储 `listIds`，`ProductWithLists.toDomain()` 将关联清单 ID 注入 domain 模型
- 默认清单 ID 为 `"default"`

## 数据库迁移

当前数据库版本为 **9**（`MIGRATION_2_3` 至 `MIGRATION_8_9` 共 7 个手写迁移，均定义在 `AppDatabase.kt`）。关键迁移：`MIGRATION_3_4` 做了：
- 创建 `shopping_lists` 表
- 创建 `product_list_cross_ref` 关联表
- 插入默认清单
- 将现有商品全部关联到默认清单

后续迁移要点：
- `MIGRATION_4_5`：products 增加 `reason` 列
- `MIGRATION_5_6`：增加 `lastActionAt`，旧状态 id 重命名为新 8 状态 id
- `MIGRATION_6_7`：shopping_lists 删除 `iconName` 列（重建表，兼容 SQLite < 3.35）
- `MIGRATION_7_8`：product_list_cross_ref 补外键与级联删除，清理孤儿关联
- `MIGRATION_8_9`：修复 v4 之后新装设备缺失默认清单的问题（`onCreate` 回调也会兜底插入）

**重要教训**：如果 `@Entity` 声明了 `indices`，migration 中的 `CREATE TABLE` 必须同时创建同名索引。Room 会在打开数据库时严格校验 schema，索引缺失会抛出 `IllegalStateException: Migration didn't properly handle ...`。`fallbackToDestructiveMigration()` 只在缺少 migration 时触发，不会覆盖写错的 migration。

## 想买清单筛选状态持久化

`WishlistViewModel` 初始化时从 `FilterPreferences`（DataStore）异步恢复筛选状态，并用 `valueOf()` 还原枚举：
- `WishlistTab`（LISTS / ALL_PRODUCTS）
- `QuickTag`（ALL / UNLISTED / RECENTLY_EDITED）
- `PriceRangeFilter`（ALL / UNDER_100 / ...）
- `ProductStatus`、`Priority`

如果 SharedPreferences 中保存了当前枚举不存在的旧值，`valueOf()` 会抛出 `IllegalArgumentException`。新增枚举或重命名时，需要同步处理默认值或迁移偏好设置键。

## 测试

单元测试在 `app/src/test/`，使用：
- JUnit 4 + Coroutines Test
- MockK（mock Repository / UseCase）
- Turbine（测试 Flow）

ViewModel 测试模式：mock Repository → 创建 ViewModel → 用 Turbine 的 `test {}` 收集 StateFlow → 验证发射的值。

## 持久化方案

- **Room**：商品、清单、关联表（见"数据库迁移"）
- **DataStore Preferences**：`SettingsPreferences`（主题/通知/引导）、`FilterPreferences`（清单页筛选）。首次读取自动从旧版 SharedPreferences 迁移；读写均为挂起函数，ViewModel 中需在 `viewModelScope.launch` 内调用，持久化状态恢复改为"默认值 → 异步恢复"模式
- **SharedPreferences**：仅 `FestivalDateStore`（购物节用户数据，动态键设计且纳入 JSON 备份）与 `ReminderDeliveryStore`（通知投递去重记录）

## 依赖版本

- Kotlin: 2.0.21（Compose 编译器走 `org.jetbrains.kotlin.plugin.compose` 插件，不再用 composeOptions）
- Compose BOM: 2024.12.01
- Room: 2.6.1
- Hilt: 2.50
- Navigation Compose: 2.8.5（预测性返回手势，`enableOnBackInvokedCallback=true`）
- Coil: 2.6.0（图片加载）
- WorkManager: 2.9.0（提醒调度，Worker 经 HiltWorkerFactory 注入）`n- DataStore Preferences: 1.1.1

## 动画与共享元素约定

- 所有动画时长/缓动走 `core/design/animation/AnimationTokens`；`motionScale` 由 MainActivity 同步系统"移除动画"设置，为 0 时全局动画瞬时完成
- 卡片/胶囊点击统一用 `Modifier.pressableClickable()`（按压缩放 + 触觉反馈），替代裸 `clickable`
- 列表项用 `items(key = ...)` + `Modifier.animateItem()` 获得重排动画
- 共享元素：`core/design/SharedTransition.kt` 提供 `LocalSharedTransitionScope`/`LocalNavAnimatedVisibilityScope` 与 `Modifier.sharedProductIcon(productId)`（商品图标 列表→详情）；MainScaffold 负责提供 scope，非导航场景自动退化
- 状态色走 `core/theme/StatusColors.kt`（深浅两套），domain 的 `ProductStatus.color` 已废弃
- 骨架屏：`core/design/Skeletons.kt` 的 `SkeletonRows`，加载态替代转圈/白屏

## 设计参考

- 全部页面原型：`前端设计/mobile-*.html`
- 产品设计文档：`前端设计/mqbu58pq-BuyLater_最终项目设计文档.md`（竞品分析、MVP 范围、版本规划）
- 编码规范：`doc/coding.md`
