# 想买清单重构 — 进度日志

## 2026-07-02
- 用户提出对「想买清单」页面进行大幅度重构
- 通过可视化头脑风暴收集了关键设计决策
- 创建了 `task_plan.md`、`findings.md` 和本文件
- 完成阶段 1：数据层与模型
- 完成阶段 2：UseCase 层
- 完成阶段 3：UI 重构
- 完成阶段 4：筛选功能（双视图 Tab、快速标签、底部筛选面板、状态持久化）
- 完成阶段 5：测试与打磨（新增 ViewModel 单元测试，构建 Debug APK 成功；安装验证因无连接设备未执行）
- 任务全部完成

## 2026-07-03
- 用户反馈 App 启动时闪退
- 系统化调试：通过 `adb logcat -b crash` 获取崩溃堆栈
- 根因定位：`MIGRATION_3_4` 中 `product_list_cross_ref` 表缺少 Room 期望的两个索引
- 修复：`AppDatabase.kt` 的 migration 中追加 `CREATE INDEX IF NOT EXISTS index_product_list_cross_ref_listId` 和 `index_product_list_cross_ref_productId`
- 验证：
  - `assembleDebug` 构建成功
  - 真机安装后启动正常，进程存活
  - `testDebugUnitTest` 全部通过
  - crash buffer 无新记录
- 状态：闪退问题已解决

## 2026-07-03 下午
- 开始 Claude 式 UI 重塑阶段 4：添加商品流程重构
- 重写 `AddProductViewModel`：新增 `AddProductStep` 枚举（NAME/REASON/CONDITION/OPTIONS）、步骤导航、每步验证
- 重写 `AddProductSheet`：4 步对话式 Sheet，问题引导，Claude 风格输入和按钮
- 修复编译错误：补充导入、添加 FlowRow 实验性 API 注解
- 验证：`compileDebugKotlin` 成功
- 状态：阶段 4 完成

## 2026-07-03 晚上
- 开始阶段 5：想买清单与清单详情重构
- 在 `WishlistViewModel` 中新增 `UrgencyGroup` 枚举、`urgencyScore()`、`toUrgencyGroup()` 和 `groupedProducts`
- 重写 `WishlistScreen` 的 "全部商品" Tab：按紧迫度分组展示，可折叠/展开，默认展开"本周需决策"
- 重写 `ListDetailScreen`：使用 Claude 风格顶部信息区 + BudgetBar，商品列表同样按紧迫度分组
- 修复单元测试：`Product` 构造补充 `reason = null`
- 验证：`compileDebugKotlin` 成功，`WishlistViewModelTest` 通过
- 状态：阶段 5 完成

## 2026-07-03 晚上（阶段 6）
- 开始阶段 6：商品详情页重构
- 重写 `ProductDetailScreen`：
  - 顶部改为紧凑图标 + 标题 + 状态/优先级/分类行
  - 新增"为什么想买？"卡片，未设置 reason 时显示引导文案
  - 新增"什么时候该买？"卡片，整合价格、目标价、差价、购物节、提醒日期、冷静期
  - 新增"现在该不该买？"决策总结卡片，根据状态和价格条件给出建议
  - 保留"所属清单"、"标签"、"备注"、"记录"卡片
  - 底部操作栏改为 Claude 风格主/次按钮配色
- 修复编译错误：补充 `Color` 和 `Product` 导入
- 验证：
  - `compileDebugKotlin` 成功
  - `testDebugUnitTest` 全部通过
- 状态：阶段 6 完成

## 2026-07-03 晚上（阶段 9、10）
- 开始阶段 9：全局组件统一与旧系统清理
  - 改造 `MainScaffold`：BottomBar 移除背景色、颜色改为 `ClaudeFg`/`ClaudeFgMuted`；FAB 改为深灰胶囊按钮，文字"记录一个想法"
  - 改造 `ProductFilterPanel`：所有 `BuyLater*` 颜色替换，状态/优先级/价格/购物节 chip 统一为灰阶+深灰选中态
  - 改造 `AddEditListSheet`：所有 `BuyLater*` 颜色替换，保存按钮改为 `ClaudeFg`，删除按钮改为 `ClaudeAccent`
  - 改造 `ProductDetailScreen`：破坏性操作颜色改为 `ClaudeAccent`，决策总结卡片状态色降级
  - 改造 `CoolingBadge`：全面切换到 Claude 颜色
  - 在 `Color.kt` 新增 `ClaudeDestructive`/`ClaudeSuccess`/`ClaudeWarning` 语义色
- 开始阶段 10：测试补全、设置页与设计系统收尾
  - 新增 `HomeViewModelTest`：覆盖首页仪表盘核心计算与快速记录/状态标记
  - 新增 `ProductDetailViewModelTest`：覆盖商品加载、状态流转、删除、冷静期/购物节设置
  - 新增 `SettingsPreferences`、`SettingsViewModel`、`SettingsScreen`：主题切换、通知开关、数据管理入口、关于入口
  - 新增 `AboutScreen`：应用信息、简介、反馈与开源许可入口
  - 在 `Screen.kt` 和 `MainScaffold` 中接入 `settings` 和 `about` 路由
  - 在首页 Hero 区域右上角添加设置入口
  - 清理 `core/theme/Color.kt`、`Type.kt`、`Shape.kt`，删除所有旧 `BuyLater*` 颜色/字体/圆角定义
  - 重命名 `BuyLaterTheme` → `AppTheme`，更新 `MainActivity` 引用
  - 在 `build.gradle.kts` 启用 `buildConfig = true` 以支持 `BuildConfig.VERSION_NAME`
- 修复问题：
  - `DataModule` 中 `FilterPreferences` 导入缺失导致 KSP 报错
  - `BuildConfig` 未解析
  - `AboutScreen` 中文引号嵌套解析错误
  - `SettingsSection` 定义位置导致调用报错
  - KSP 增量缓存损坏
- 验证：
  - `compileDebugKotlin` 成功
  - `testDebugUnitTest` 全部通过
  - `assembleDebug` 构建成功
- 状态：阶段 9、10 完成

## 2026-07-03 晚上（阶段 7、8）
- 开始阶段 7：首页重构
  - 重写 `HomeViewModel`：新增 `thisWeekDecisions`、`coolingProducts`、`upcomingFestivals`、`reviewStats`
  - 将 `UrgencyGroup`、`urgencyScore()`、`toUrgencyGroup()` 从 `WishlistViewModel` 提取到 `domain/model/Urgency.kt`，供首页和清单复用
  - 将 `UpcomingFestival` 提取到 `domain/model/UpcomingFestival.kt`
  - 重写 `HomeScreen`：问候+状态总结、快速输入、本周需决策、冷静期商品、即将到来的购物节、决策复盘、最近犹豫的
- 开始阶段 8：购物节/信息汇总页重构
  - 重写 `FestivalPlanScreen`：Claude 风格标题、决策复盘卡片、购物节时间线、默认展开未结束购物节、已结束折叠、添加自定义购物节按钮
  - 简化 `FestivalPlanViewModel`：移除 CATEGORY 和 STATUS 视图模式，只保留购物节时间线
  - 更新 `ReviewStatItem` 使用 Claude 颜色
- 修复编译错误：
  - 补充 `clip`、`graphicsLayer`、`TextOverflow`、`KeyboardArrowUp` 等导入
  - `HomeScreen`/`ListDetailScreen`/`WishlistScreen` 适配 `UrgencyGroup` 新位置
  - `HomeViewModel` 适配 `UpcomingFestival` 新位置
- 验证：
  - `compileDebugKotlin` 成功
  - `testDebugUnitTest` 全部通过
  - `assembleDebug` 构建成功
- 状态：阶段 7、8 完成
