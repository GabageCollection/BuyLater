# Changelog

所有对 BuyLater Android 项目的显著变更都会记录在此文件。

格式遵循 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)，版本号遵循 [Semantic Versioning](https://semver.org/lang/zh-CN/)。

## [Unreleased]

### 修复与优化

- **高优先级缺陷修复**：
  - **Android 8–12 通知修复**：`NotificationHelper.showReminder` 仅在 Android 13+（`SDK_INT >= TIRAMISU`）检查 `POST_NOTIFICATIONS` 权限，修复 API 26–32 通知永远无法弹出的问题。
  - **消除 30 秒整树重组**：`LocalAppNow` 由 `staticCompositionLocalOf` 改为 `compositionLocalOf`，仅重组读取当前时间的节点。
  - **备份与路由健壮性**：`BackupSerializer` 兼容并归一 v1 旧状态、补全清单 ID/名称与路由安全字符校验；`Screen` 路由参数统一 URL 编码；`BackupManager` 单事务导出快照、`restoreBackup` 切至 `Dispatchers.IO` 并兜底保留默认清单；Room DAO 写入迁移至 `@Upsert` 防止外键级联误删关联。
- **中优先级并发与体验修复**：
  - 修复 `SettingsViewModel` / `AddProductViewModel` 协程 `CancellationException` 被吞问题；补齐 `AddProductViewModel.selectList` 保存锁与 `AddProductSheet` 无输入关闭重置；`ProductsViewModel` 改为 `Channel(CONFLATED)` 串行持久化筛选并阻止异步 `load()` 覆盖用户新选条件；`ProductDetailViewModel.confirmRecapture` 改为写入成功后关闭确认框。
  - 根导航新建清单抽离为轻量 `CreateListViewModel`，避免在 `MainScaffold` 重复订阅全量流。
  - 表单与展示细节：目标价与清单预算键盘改为 `KeyboardType.Decimal`；编辑自定义分类退格不闪退并在保存时 `trim`；`EditConditionsSheet` 基线纳入 `rememberSaveable`；清单详情决策分区移入 `ListDetailViewModel` 预计算并修正历史空态文案；购物节通知不再把未知价格显示为 `¥0`；异常缺失 `coolingEndAt` 的 `COOLING` 记录自动落回 `REVIEW_DUE`。
  - 视觉与系统适配：浅色次级文字 `LightFgSecondary` 加深至 `#5E564E` 恢复层级；`MainActivity` 同步导航栏深浅色；系统通知设置跳转补齐 `ActivityNotFoundException` 兜底。
- **工程与构建清理**：
  - 全仓 `hiltViewModel` 迁至 `androidx.hilt.lifecycle.viewmodel.compose`；开启 Release `isShrinkResources = true` 并迁至 Kotlin `compilerOptions`；修正 `proguard-rules.pro` 并移除根目录冗余副本。
  - 清理 11 个未使用的旧分类图标、死代码分支与 3 条 `ic_launcher` 资源规范 Lint 警告（移动至 `drawable-nodpi/ic_launcher_foreground.png`）；`AnimationTokens.motionScale` 改由 `mutableFloatStateOf` 驱动，移除 `Pressable` 多余 `composed` 包装；缓存 `DateFormatter` 并为 `relativeTime` 注入时钟；配置 Android 自动备份规则排除 `reminder_delivery.xml`。

### 验证

- `testDebugUnitTest`：30 个测试套件、330 项单元测试全部通过。
- `compileDebugAndroidTestKotlin`、`lintDebug`（应用自身 0 errors / 0 warnings）、`assembleDebug`、`assembleRelease` 全部通过。

## [2.6.0] - 2026-10-18

### 新增与修复

- **全量逻辑与页面体验收敛**：
  - **JSON 备份防误清与对账**：导入前强校验 BuyLater 特征标识与商品/清单/关联数组完整性，防止无关文件清空数据；恢复后自动取消旧排期任务并精准对账商品状态与提醒。
  - **HiltWorkerFactory 依赖注入**：Application 实现 `Configuration.Provider`，解决后台 `ReminderWorker` 与 `RefreshProductStatusWorker` 无法注入的问题。
  - **冷静期与状态判定闭环**：显式冷静优先于到期价格/日期条件；状态流转规则统一；新增 `Product.festivalDate` 具体发生日期字段（Room DB 升级至 v10），解决改期/软删除被预设规则覆盖问题。
  - **AppClock 全局时钟驱动**：引入全局时钟订阅，前台每 30 秒及页面恢复时自动刷新状态，解决跨日状态未主动刷新的问题。
  - **表单与弹窗体验安全**：引入 `rememberGuardedFormSheetState` 拦截误触关闭；下拉手势添加阻尼（`FormSheetDragScale`）；保存/删除状态原子锁与错误提示，删除成功后再执行返回。
  - **各页面视觉与交互统一**：首屏概览结构重塑（待决策/清单入口/等待预览）；筛选面板重构支持 OR/AND 复合过滤与失效标签自愈；清单详情支持历史视图切换与临时排序，商品类型按清单内商品动态呈现；新增 11 个内置分类矢量图标（`ProductCategoryIcon`）。
  - **设计系统收敛**：规范 `Dimens` 令牌、`AppColors` 陶土暖色主题体系，清理无效的共享元素过渡残留。

### 验证

- 单元测试覆盖扩充至 324 项，全部通过（`testDebugUnitTest`）。
- APK Release 混淆构建打包正常通过。

## [2.5.0] - 2026-09-23

### 变更

- **导航与页面结构重构**：底部导航改为「清单 / 商品 / 搜索」三 Tab；购物清单网格为首屏；新增全局搜索页（商品与清单内存搜索，含最近搜索历史）；商品概览页改为筛选面板 + 「本周需决策 / 其余」两层列表；原首页 / 想买清单 / 信息汇总页随之移除。
- **预算功能移除**：`Budget` 领域模型与 `BudgetDao` 删除（`BudgetEntity` 表保留以兼容数据库 schema）。
- **状态色简化**：删除 `StatusColors` 与 `ProductStatus.color`，`StatusChip` 统一按「是否需要关注」两档呈现。
- **自定义购物节管理下线**：应用内不再提供新增 / 修改 / 删除自定义购物节的入口（已持久化的自定义节数据仍可读取并参与备份）。
- **设计系统收敛**：`SelectablePill` 成为全项目唯一可选 pill；新增 `cardChrome()` 卡片外壳、`AppBottomSheet` 统一弹窗外壳、`GroupHeader` 折叠分区标题、`Dimens` 尺寸令牌等。
- **文档体系整理**：`AGENTS.md` 作为唯一事实来源全面修订；重写 `README.md`；`doc/coding.md` 对照实际代码订正；清理过时文档与历史过程记录（移入或删除）。

### 构建

- 构建链升级以支持在 JDK 25 上编译（Android Studio 自带 jbr 可直接构建，无需另装 JDK）：
  Gradle 8.7 → 9.1.0、AGP 8.3.2 → 8.13.0、Kotlin 2.0.21 → 2.2.20、KSP 2.0.21-1.0.28 → 2.2.20-2.0.4（KSP2）、
  Compose BOM 2024.12.01 → 2025.06.00（compose 1.7.6 → 1.8.2）、
  Room 2.6.1 → 2.8.5、Hilt 2.50 → 2.57.2、MockK 1.13.12 → 1.14.9。
- `sharedElement` 参数 `state` 更名为 `sharedContentState`（Compose 1.8 API 变更）。
- `jvmTarget` / `compileOptions` 保持 17 不变，产物字节码不变；CI 的 setup-java 同步升到 temurin 25。

### 构建与测试

- `assembleRelease`：构建成功（R8 混淆后 APK 约 2.2 MB）。
- `testDebugUnitTest`：241 个单元测试全部通过。

## [2.3.0] - 2026-07-17

### 新增

- **详情页"编辑条件"**：`EditConditionsSheet` 支持在商品详情页直接修改购买条件（目标价、购物节、提醒日期等）。
- **购物节改日期 / 删除**：信息汇总页每个购物节提供 ✏️（改日期）与 🗑（删除）入口；内置节改日期为自定义日期覆盖、删除为软删除，自定义节（`custom_` 前缀）直接修改 / 移除（`FestivalRepository.updateFestivalDate` / `deleteFestival`）。
- **深色主题**：`AppColors` 令牌集拆分为 `LightAppColors` / `DarkAppColors`，经 `LocalAppColors` 按主题提供；设置页可切换 SYSTEM / LIGHT / DARK。
- **JSON 备份导出 / 恢复**：设置页入口，`data/backup/` 导出商品与清单为 JSON；恢复为全量替换（`BackupSerializer` 严格校验，先清后插、单事务）。

### 修复

- 数据库迁移链补全：version 7，`MIGRATION_2_3` → `MIGRATION_3_4` → `MIGRATION_4_5` → `MIGRATION_5_6` → `MIGRATION_6_7`。
- `REVIEW_DUE` 状态丢失问题。
- 通知系统（`ReminderWorker` / `RefreshProductStatusWorker`）。
- 清单分组展开崩溃。

### 改进

- Repository 接口（`ProductRepository` / `ShoppingListRepository` / `FestivalRepository`）从 data 层移至 `domain/repository/`，修正依赖方向为 `ui → domain ← data`；`CustomFestivalEntry` 随之移入 `domain/model/`。
- 多步写操作纳入 Room 事务（`saveProductWithLists`、备份恢复等）。
- 死代码清理。

### 构建与测试

- `compileDebugKotlin`：编译通过。
- `testDebugUnitTest`：265 个单元测试全部通过。

## [2.2.0] - 2026-07-04

### 概述

本次重构将 BuyLater 的核心业务模型从「状态驱动 UI」升级为「规则驱动决策」。商品状态、购买优先级、智能分组、决策条件被清晰解耦，首页从简单的列表展示转变为「本周需要我做什么决定」的决策仪表盘。

### 新增

- **全新商品状态模型** (`ProductStatus`)
  - 8 个精确状态：`CAPTURED`（已记录）、`COOLING`（冷静中）、`REVIEW_DUE`（待复盘）、`WAITING_PRICE`（等降价）、`WAITING_FESTIVAL`（等购物节）、`READY_TO_BUY`（可购买）、`BOUGHT`（已购买）、`ABANDONED`（已放弃）。
  - 保留旧状态别名：`WANT → CAPTURED`、`PENDING_DECISION → REVIEW_DUE`、`PURCHASED → BOUGHT`，兼容旧代码与数据库。

- **状态计算规则** (`ProductStatusRules`)
  - `getProductStatus(product, now)`：根据冷静期、提醒日期计算当前有效状态（展示层只读）。
  - `isReadyConditionMet(product, now, festivals)`：判断商品是否已满足购买条件。
  - `Product.isTerminal()`：判断终态（已购买 / 已放弃）。

- **智能分组系统** (`SmartGroups`)
  - 6 个分组：`IN_COOLING`、`THIS_WEEK_REVIEW`、`THIS_WEEK_DECISION`、`LONG_TERM`、`RECENT`、`PRICE_REACHED`。
  - 支持一个商品同时属于多个分组。
  - `getSmartGroups(product, now, festivals)` 返回分组集合，`getGroupReason(...)` 返回分组原因。

- **详情页动态操作** (`ProductActions`)
  - `ProductAction` 密封类定义所有可执行动作：`Cooling`、`SkipCooling`、`WaitForPrice`、`WaitForFestival`、`MarkReady`、`MarkBought`、`Abandon`、`ReCapture`、`CoolAgain`、`Edit`。
  - `getAvailableActions(product)` 根据当前状态返回可用的主/次操作列表。

- **首页数据组装** (`HomeSections`)
  - `getHomeSections(products, festivals, now)` 统一组装首页各区块：本周需决策、本周待复盘、冷静期中、快到了的购物节、决策复盘、最近记录的。
  - `FestivalSummary` / `DecisionReview` 数据类提供类型安全的统计视图。

- **购物节商品聚合** (`FestivalProductMap`)
  - `getFestivalProductMap(products, festivals)` 将商品按购物节分组，支持信息汇总页展示。

- **数据迁移** (`MIGRATION_5_6`)
  - 新增 `lastActionAt` 字段。
  - 将数据库中旧状态 id（`want` / `pending` / `purchased`）重命名为新 id（`captured` / `review_due` / `bought`）。
  - 补充默认值与迁移测试。

- **筛选偏好兼容** (`FilterPreferences`)
  - 读取保存的状态 / 优先级 id 时自动迁移旧值，避免升级后崩溃。

### 变更

- **新增商品流程**：快速记录与完整添加商品默认进入 `CAPTURED` 状态，不再直接为 `WANT`。
- **清单页**：按智能分组（冷静中 / 本周待决策 / 长期关注 / 最近记录）组织商品，并支持按分组筛选。
- **清单详情页**：新增 FAB，可在当前清单内直接添加商品。
- **商品详情页**：底部操作栏改为动态生成，根据当前状态显示主操作与次级操作。
- **信息汇总页**：统计口径从旧状态迁移到 `BOUGHT` / `ABANDONED` / `PRICE_REACHED`。
- **首页 UI**：从列表改为决策仪表盘，突出「本周需决策」与「本周待复盘」。
- **Priority 文案**：从「必买 / 可选 / 随便」改为中性描述（5 星 / 3 星 / 1 星）。
- **SeedData**：示例数据状态字段同步为新状态 id。
- **UI 组件**：`StatusChip` 与 `ProductRow` 将 `REVIEW_DUE`、`READY_TO_BUY` 标记为需要关注的状态色。

### 废弃

- **移除 `Urgency.kt`**：旧的紧迫感模型已被智能分组系统替代，无剩余引用。

### 兼容

- 旧版本保存的筛选状态 id 在读取时自动迁移。
- 旧版本 Room 数据库通过 `MIGRATION_5_6` 自动升级，保留用户数据。
- 代码中仍可短暂使用 `ProductStatus.WANT` / `PENDING_DECISION` / `PURCHASED` 别名（已标记 `@Deprecated`）。

### 修复

- `isReadyConditionMet` 补充冷静期到期判断。
- `SmartGroups.THIS_WEEK_DECISION` 与 `THIS_WEEK_REVIEW` 边界清晰化：冷静期 7 天内结束的商品只属于 `THIS_WEEK_REVIEW`，避免 review 分组被 decision 完全覆盖。
- 同步更新 `HomeSectionsTest` 与 `HomeViewModelTest` 断言以匹配新规则。

### 构建与测试

- `assembleDebug`：构建成功。
- `lintDebug`：通过（SDK `api-versions.xml` 解析异常为本地环境问题，不影响构建结果）。
- `testDebugUnitTest`：176 个单元测试全部通过。

## [2.0.0] - 2024-06-10

- Claude 风格暖色 UI 全面上线。
- 动画与 UI 交互全面优化。
- 修复 `lintDebug` 失败问题。
