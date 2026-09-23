# 想买清单重构 — 研究发现

## 当前代码结构
- 商品模型：`domain/model/Product.kt`
- 数据库实体：`data/local/entity/ProductEntity.kt`
- 映射器：`data/local/ProductMapper.kt`
- 当前想买清单页：`ui/wishlist/WishlistScreen.kt` + `WishlistViewModel.kt`
- 添加商品 Sheet：`ui/add/AddProductSheet.kt` + `AddProductViewModel.kt`
- 商品详情页：`ui/detail/ProductDetailScreen.kt`
- 数据库：`data/local/AppDatabase.kt`（当前 version = 5）

## 关键约束
- 项目使用 Clean Architecture：`ui → domain ← data`
- `domain` 层不能依赖 Android SDK
- ViewModel 通过 Hilt 注入 Repository
- StateFlow + Turbine 测试模式
- 数据库版本升级需要写 migration

## 设计参考
- 前端设计原型：`前端设计/mobile-*.html`
- CSS tokens：`前端设计/css/tokens.css`
- 颜色映射已记录在项目 CLAUDE.md 中

## 数据模型决策
- `ShoppingList` 与 `Product` 是多对多关系
- 需要中间表：`product_list_cross_ref(product_id, list_id)`
- 商品表不直接存储 `listIds`，通过 JOIN 查询
- 迁移时创建默认清单并把所有现有商品关联进去

## 启动闪退根因（2026-07-03）
- **现象**：真机安装后启动立即闪退，`FATAL EXCEPTION: main`
- **异常**：`IllegalStateException: Migration didn't properly handle: product_list_cross_ref`
- **原因**：`MIGRATION_3_4` 中创建 `product_list_cross_ref` 表时，只写了列和主键，没有创建 Room 在 `@Entity(indices = [...])` 中声明的两个索引：`index_product_list_cross_ref_listId` 和 `index_product_list_cross_ref_productId`。
- **Room 行为**：当提供的 migration 存在但生成的 schema 与当前 entity 不一致时，Room 会直接抛出异常；`fallbackToDestructiveMigration()` 只在缺少 migration 时触发，因此不会回退。
- **修复**：在 `MIGRATION_3_4` 的建表 SQL 后追加两条 `CREATE INDEX IF NOT EXISTS` 语句，索引名与 `@Entity` 声明完全一致。
- **验证**：重新构建 Debug APK 并安装到真机，应用可正常启动，进程存活；`adb logcat -d -b crash` 无新崩溃记录；`testDebugUnitTest` 全部通过。

## 阶段 4：添加商品流程重构（2026-07-03）
- 新流程：4 步对话式
  1. 商品名称
  2. 为什么想买（reason）
  3. 什么时候该买（目标价/购物节/提醒日）
  4. 可选高级选项（优先级/清单/标签/冷静期）
- 技术方案：在 `AddProductViewModel` 中新增 `AddProductStep` 枚举和 `currentStep` 状态，Sheet 内用 `AnimatedContent` 切换步骤。
- 不再引入新的 `DecisionContext` 数据类（计划文档中建议），而是复用 `Product` 已有字段：`reason`、`targetPrice`、`festivalId`、`reminderDate` 等。
- 状态色需要降级，复用阶段 2 已改造的核心组件风格。
- 保存逻辑仍统一调用 `productRepository.insertProduct()`。

## 阶段 5：想买清单与清单详情重构（2026-07-03）
- 新增 `UrgencyGroup` 枚举：本周需决策 / 冷静期中 / 等待降价/购物节 / 长期关注。
- 新增 `Product.urgencyScore()` 和 `Product.toUrgencyGroup()` 用于分组和组内排序。
- `WishlistScreen` 的"全部商品" Tab 改为分组 LazyColumn，顶部保留搜索和快速标签。
- `ListDetailScreen` 顶部改为 Claude 风格清单信息卡 + BudgetBar，商品列表同样按紧迫度分组。
- 默认只展开"本周需决策"分组，其余分组可点击展开。
- 分组逻辑只过滤掉 `PURCHASED` 和 `ABANDONED` 商品，保留在分组中的是"想买"、"冷静中"、"待决策"等活跃商品。

## 阶段 6：商品详情页重构（2026-07-03）
- 目标：从信息堆砌式布局重构为"决策记录"式布局，以"动机 → 条件 → 动作"为主线。
- 重写 `ProductDetailScreen`：
  - 顶部信息区：紧凑分类图标 + 商品标题 + 状态/优先级/分类行。
  - "为什么想买？"卡片：展示 `reason`；未设置时显示引导文案。
  - "什么时候该买？"卡片：整合当前价、目标价、差价/达成状态、购物节、提醒日期、冷静期。
  - "现在该不该买？"卡片：根据商品状态和价格条件给出决策建议（已达目标价、冷静期、等待降价、等购物节、已设提醒、暂无明确条件）。
  - 保留"所属清单"、"标签"、"备注"、"记录"卡片，弱化管理字段。
  - 底部操作栏：活跃商品显示"标记已购买/标记已放弃"和"再冷静 7 天/继续等待/等购物节"；已购/已放弃商品显示"重新想买/删除商品"。
- ViewModel 未引入新字段，复用现有 `ProductDetailViewModel` 操作。
- 样式切换到 Claude 设计系统：使用 `ClaudeBg`、`ClaudeSurface`、`ClaudeSurfaceSubtle`、`ClaudeFg`、`ClaudeFgMuted`、`ClaudeAccent`、`ClaudeBorder`。
- 修复编译错误：补充 `Color` 和 `Product` 导入。
- 验证：`compileDebugKotlin` 成功，`testDebugUnitTest` 全部通过。

## 阶段 7：首页重构（2026-07-03）
- 目标：将首页从快速入口升级为决策仪表盘，一眼看到"本周需要我做什么决定"。
- 扩展 `HomeUiState`：新增 `thisWeekDecisions`、`coolingProducts`、`upcomingFestivals`、`reviewStats`。
- 扩展 `HomeViewModel`：组合 products 和 festivals，计算上述状态。
- 抽取公共逻辑：
  - `UrgencyGroup` 和 `Product.urgencyScore()`、`Product.toUrgencyGroup()` 从 `WishlistViewModel` 移到 `domain/model/Urgency.kt`，供首页、想买清单、清单详情共用。
  - `UpcomingFestival` 数据类移到 `domain/model/UpcomingFestival.kt`。
- 重写 `HomeScreen`：
  - 顶部问候语 + 一句话状态总结。
  - 保留快速输入卡片，样式切换到 Claude 设计系统。
  - "本周需决策"：显示最多 3 个商品，使用关注色状态点。
  - "冷静期中"：显示冷静期商品。
  - "即将到来的购物节"：7 天内且有关联商品的购物节卡片。
  - "决策复盘"：已购 / 放弃 / 达目标价统计。
  - "最近犹豫的"：保留原入口。
- 所有旧 `BuyLater*` 颜色替换为 `Claude*` 颜色。

## 阶段 8：购物节/信息汇总页重构（2026-07-03）
- 目标：从分类汇总升级为购物节时间线，减少信息过载。
- 简化 `FestivalPlanViewModel`：移除 `CATEGORY` 和 `STATUS` 视图模式，只保留购物节时间线。
- 重写 `FestivalPlanScreen`：
  - 顶部标题 + "购物节时间线与决策复盘"说明。
  - 决策复盘概览卡片（已购 / 放弃 / 达目标价）。
  - 购物节时间线：未结束购物节默认展开，显示倒计时、关联商品数、目标总价、当前总价。
  - 每个购物节展开显示 BudgetBar 和关联商品列表（状态 + 名称 + 价格）。
  - 已结束购物节折叠到"已结束"区域。
  - "添加自定义购物节"按钮改为 Claude 风格描边按钮。
- 更新 `ReviewStatItem` 使用 Claude 颜色。
- 保留自定义购物节弹窗，使用 Claude 风格输入框和图标选择。

## 阶段 10：设计系统收尾与测试补全（2026-07-03）
- 清理了 UI 层所有旧 `BuyLater*` 颜色引用，包括 `MainScaffold`、`ProductFilterPanel`、`AddEditListSheet`、`ProductDetailScreen`、`CoolingBadge`。
- `BottomBar` 改造为透明背景，`FAB` 改为胶囊按钮并显示"记录一个想法"。
- 新增 `SettingsPreferences`、`SettingsScreen`、`SettingsViewModel`、`AboutScreen`，并接入导航。
- 新增 `HomeViewModelTest` 和 `ProductDetailViewModelTest`，覆盖阶段 7/8 新增的核心逻辑与商品详情状态流转。
- 删除 `core/theme/` 中所有旧 `BuyLater*` 颜色/字体/圆角定义，重命名 `BuyLaterTheme` → `AppTheme`。
- 在 `build.gradle.kts` 中启用 `buildConfig = true` 以支持 `BuildConfig.VERSION_NAME`。

## 遇到的错误
| 错误 | 尝试次数 | 解决方案 |
|------|---------|---------|
| `Color` 未解析 | 1 | 添加 `import androidx.compose.ui.graphics.Color` |
| `Product` 未解析 | 1 | 添加 `import com.buylater.domain.model.Product` |
| `UrgencyGroup` 在首页/ListDetail 不可见 | 1 | 将 `UrgencyGroup` 和扩展函数从 `WishlistViewModel` 提取到 `domain/model/Urgency.kt` |
| `UpcomingFestival` 引用冲突 | 1 | 将 `UpcomingFestival` 从 `HomeViewModel` 提取到 `domain/model/UpcomingFestival.kt` |
| `clip`、`graphicsLayer`、`TextOverflow`、`KeyboardArrowUp` 未解析 | 1 | 补充对应 Compose 导入 |
| `HomeViewModel` 中 `now` 变量未使用 | 1 | 删除多余变量 |
| `DataModule` 中 `FilterPreferences` 导入缺失导致 KSP `error.NonExistentClass` | 1 | 恢复 `FilterPreferences` 导入 |
| `BuildConfig` 未解析 | 1 | 在 `build.gradle.kts` 中启用 `buildFeatures.buildConfig = true` |
| `AboutScreen` 中文引号嵌套导致字符串解析错误 | 1 | 改为中文直角引号「」 |
| `SettingsScreen` 中 `SettingsSection` 调用报错 | 1 | 将 `SettingsSection` 定义移到 `SettingsScreen` 之前 |
| KSP 增量编译缓存损坏 | 1 | `clean compileDebugKotlin --rerun-tasks` |
