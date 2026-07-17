# Changelog

所有对 BuyLater Android 项目的显著变更都会记录在此文件。

格式遵循 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)，版本号遵循 [Semantic Versioning](https://semver.org/lang/zh-CN/)。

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
