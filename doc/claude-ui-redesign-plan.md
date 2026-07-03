# BuyLater Claude 式产品体验重塑计划

## 1. 前言

### 1.1 文档目的

本计划定义将 BuyLater 从当前 iOS 风格紧凑 UI 改造为 **Claude 式产品体验** 的完整路径。Claude 式体验的核心不是"换皮肤"，而是重新设计产品与用户对话的方式：更克制、更引导、更有呼吸感。

### 1.2 改造原则

1. **反冲动，反信息过载**：每个页面只呈现当前最需要决策的信息。
2. **对话式交互**：把"填写表单"变成"回答问题"。
3. **渐进式披露**：高级选项默认隐藏，需要时再展开。
4. **留白即内容**：通过大量留白传递"不催促"的产品态度。
5. **柔和但明确**：动画慢、颜色淡，但操作反馈清晰。

### 1.3 与视觉风格迁移的区别

| 维度 | 视觉风格迁移（不做） | 本次完整重塑（做） |
|---|---|---|
| 颜色 | 换色板 | 建立语义化色彩系统 |
| 字体 | 调字号 | 建立对话式排版层级 |
| 表单 | 字段平铺，样式变 | 分步/折叠，渐进式披露 |
| 页面结构 | 不变 | 重新划分优先级 |
| 数据模型 | 不变 | 扩展 `Product` 与新增 `DecisionLog` |
| 动画 | 调参 | 重新设计为产品语言 |
| 用户感知 | "界面变好看了" | "这个 App 变聪明、变温柔了" |

---

## 2. Claude 设计语言规范

### 2.1 颜色系统

| 名称 | 色值 | 用途 |
|---|---|---|
| `ClaudeBg` | `#FAFAF8` | 页面主背景 |
| `ClaudeSurface` | `#FFFFFF` | 卡片、输入框、Sheet 内容 |
| `ClaudeSurfaceSubtle` | `#F5F2ED` | 用户输入高亮、选中态背景 |
| `ClaudeFg` | `#1A1A1A` | 主文字、主按钮 |
| `ClaudeFgSecondary` | `#4A4A4A` | 次级标题 |
| `ClaudeFgMuted` | `#6B6B6B` | 辅助说明文字 |
| `ClaudeAccent` | `#D97757` | 极少数强调（如重要提醒） |
| `ClaudeBorder` | `#E8E6E1` | 极淡分割线 |
| `ClaudeShadow` | `#000000` 8% alpha | 卡片阴影 |

状态色需要降级：
- 原 8 种鲜艳状态色 → 改为单色点 + 文字描述
- 如需颜色，只用 `ClaudeAccent` 表示"需要关注"，其余用灰阶区分

### 2.2 字体系统

| 用途 | 字号 | 字重 | 行高 | 字间距 |
|---|---|---|---|---|
| 页面主标题 | 28 sp | 400 | 36 sp | -0.5 sp |
| 区块标题 | 20 sp | 500 | 28 sp | -0.3 sp |
| 正文 | 17 sp | 400 | 28 sp | 0 |
| 辅助文字 | 14 sp | 400 | 22 sp | 0 |
| 标签/小字 | 12 sp | 500 | 16 sp | 0.2 sp |

### 2.3 间距系统

| Token | 值 | 用途 |
|---|---|---|
| `space-xs` | 8 dp | 紧凑内联间距 |
| `space-sm` | 16 dp | 组件内部 padding |
| `space-md` | 24 dp | 卡片内部 padding |
| `space-lg` | 40 dp | 区块间距 |
| `space-xl` | 64 dp | 页面级留白 |
| `space-xxl` | 96 dp | 首屏中心内容上下留白 |

### 2.4 圆角系统

| Token | 值 | 用途 |
|---|---|---|
| `radius-sm` | 8 dp | 小标签 |
| `radius-md` | 16 dp | 小卡片 |
| `radius-lg` | 24 dp | 输入框、按钮 |
| `radius-xl` | 32 dp | 大卡片、Sheet |
| `radius-full` | 50% | 圆形按钮、头像 |

### 2.5 动画规范

| 类型 | 时长 | 缓动 |
|---|---|---|
| 页面进入 | 400 ms | `ease-out-cubic` |
| 元素淡入 | 300 ms | `ease-out` |
| 错位列出 | 每项延迟 40 ms，总时长 600 ms | `ease-out-cubic` |
| 按钮按压 | 150 ms | `ease-in-out` |
| Sheet 展开 | 350 ms | `spring(damping = 0.8)` |

---

## 3. 当前 BuyLater UI 差距分析

### 3.1 主要问题

1. **信息密度过高**：首页 3–4 个区块同时争夺注意力。
2. **表单字段平铺**：添加商品页一次性展示 10+ 字段。
3. **状态色过于鲜艳**：8 种状态色让页面像仪表盘。
4. **边框过多**：卡片、输入框、标签都带描边，视觉噪音大。
5. **缺少叙事感**：App 没有引导用户思考"为什么想买"。
6. **动画偏快**：250 ms 的 crossfade 传递出急躁感。

### 3.2 需要保留的优点

- 底部 Tab + FAB 导航结构清晰
- 商品与清单的多对多关系设计合理
- 购物节、冷静期、目标价格等业务逻辑成熟
- Clean Architecture 便于逐步改造

---

## 4. 完整改造路线图

### 阶段 1：设计系统与主题层（2 天）

#### 目标
建立 Claude 设计语言在代码中的基础。

#### 改动文件

- `android/app/src/main/java/com/buylater/core/theme/Color.kt`
  - 新增 `Claude*` 系列颜色常量
  - 保留原 `BuyLater*` 常量作为兼容性备份（阶段 10 清理）
- `android/app/src/main/java/com/buylater/core/theme/Type.kt`
  - 新增 `ClaudeTypography`，调整行高与字重
  - `BuyLaterTypography` 保留到阶段 10
- `android/app/src/main/java/com/buylater/core/theme/Shape.kt`
  - 新增 `ClaudeShapes`，圆角调整为 8/16/24/32/40
- `android/app/src/main/java/com/buylater/core/theme/Theme.kt`
  - `BuyLaterTheme` 使用新 color scheme、typography、shapes
  - 深色模式同步调整

#### 验收标准
- 任一页面运行后背景为 `#FAFAF8`，主按钮为深灰 `#1A1A1A`
- 深色模式可用，对比度符合 WCAG AA

---

### 阶段 2：核心组件库重塑（3 天）

#### 目标
让所有复用组件符合 Claude 设计语言，为页面改造提供零件。

#### 改动文件

- `core/design/ProductRow.kt`
  - 移除描边，改用极淡阴影 + 背景色
  - 状态从彩色胶囊改为左侧 6 dp 圆点 + 状态文字
  - 增大 padding 到 20 dp
- `core/design/StatusChip.kt`
  - 降级为文字标签，仅在需要时用 `ClaudeAccent` 背景
- `core/design/SearchBar.kt`
  - 输入框圆角改为 24 dp，背景 `#FFFFFF`
  - 无边框，仅底部一条极淡线
- `core/design/FilterChipRow.kt`
  - 选项从彩色块改为浅灰 pill，选中态为深灰背景 + 白字
- `core/design/BudgetBar.kt`
  - 进度条变细（4 dp），颜色从蓝渐变改为深灰单色
- `core/design/SectionCard.kt`
  - 卡片无描边，圆角 24 dp，阴影极淡
- `core/design/EmptyState.kt`
  - 文案从"暂无数据"改为引导性问题，如"最近有犹豫要不要买的东西吗？"
- `core/design/AnimatedCount.kt` / `StaggeredVisibility.kt`
  - 调整动画时长到 300–400 ms

#### 验收标准
- 所有组件在 `@Preview` 中看起来是 Claude 风格
- 现有页面使用这些组件后视觉统一

---

### 阶段 3：首页重构（3 天）

#### 目标
把首页从信息仪表盘变成"决策入口"。

#### 新结构

```
┌─────────────────────────────┐
│                             │
│      有什么想买             │
│      但暂时没买的东西？      │
│                             │
│  ┌─────────────────────┐   │
│  │ 输入想买的商品...    │   │
│  └─────────────────────┘   │
│                             │
│      [快速记录]            │
│                             │
│  ─────────────────────────  │
│  最近犹豫的（最多 3 个）     │
│  [商品卡片] [商品卡片]       │
│                             │
│  查看全部想买清单 →          │
│                             │
└─────────────────────────────┘
```

#### 改动文件

- `ui/home/HomeScreen.kt`
  - 重新布局：大标题 + 快速输入框 + 最近 3 个商品 + 轻量入口
  - 移除"购物计划"等多区块展示
- `ui/home/HomeViewModel.kt`
  - 新增 `quickInput` 状态
  - 新增 `recentUndecidedProducts` 计算属性
- `domain/model/Product.kt`
  - 新增 `reason: String?` 字段（为什么想买）

#### 验收标准
- 首页首屏只呈现一个核心输入框和最多 3 个商品
- 输入框可直接快速创建商品（只填名称和 reason）

---

### 阶段 4：添加商品流程重构（5 天）

#### 目标
把平铺表单改为分步对话式流程。

#### 新流程

**步骤 1：商品名称**
```
你想买什么？
[输入框]
[下一步]
```

**步骤 2：为什么想买？**
```
是什么让你想它？
这能帮你冷静后判断是否值得。
[多行输入框]
[下一步]
```

**步骤 3：什么时候该买？**
```
达到什么条件时，它才值得买？
[目标价格] [目标购物节] [提醒日期]
[下一步]
```

**步骤 4（可选）：整理归类**
```
还想补充什么？
[优先级 / 清单 / 标签 / 冷静期]
[完成]
```

#### 改动文件

- `ui/add/AddProductSheet.kt`
  - 重写为分步 Sheet，每步一个 Composable
  - 使用 `HorizontalPager` 或自定义状态机管理步骤
- `ui/add/AddProductViewModel.kt`
  - 新增步骤状态 `AddProductStep`
  - 每一步单独验证
  - 支持返回上一步修改
- `domain/model/Product.kt`
  - 新增 `reason: String?`
  - 新增 `decisionContext: DecisionContext?`（封装目标价/购物节/提醒日）
- `data/local/entity/ProductEntity.kt`
  - 新增对应字段
- `data/repository/ProductMapper.kt`
  - 新增映射
- `data/local/AppDatabase.kt`
  - 新增 `MIGRATION_4_5`

#### 验收标准
- 添加商品至少分 3 步完成
- 步骤间可前进/后退
- 最后一步为可选的高级选项
- 保存后商品出现在清单中

---

### 阶段 5：想买清单与清单详情重构（4 天）

#### 目标
降低列表信息密度，强化"决策"而非"管理"。

#### 新结构

- 顶部轻量筛选（默认折叠）
- 商品按"决策紧迫度"分组：
  - 本周需决策
  - 冷静期中
  - 等待降价/购物节
  - 长期关注
- 每个商品卡片可展开查看简要建议

#### 改动文件

- `ui/wishlist/WishlistScreen.kt`
  - 改为分组列表
  - 搜索/筛选收进可展开面板
- `ui/wishlist/WishlistViewModel.kt`
  - 新增分组逻辑
  - 新增 `urgencyScore` 计算
- `ui/wishlist/ListDetailScreen.kt`
  - 与 WishlistScreen 统一卡片风格
  - 清单顶部显示累计预算和进度

#### 验收标准
- 列表按紧迫度分组
- 默认展开"本周需决策"，其余折叠
- 卡片展开后显示目标价和当前价差

---

### 阶段 6：商品详情页重构（4 天）

#### 目标
把详情页从"字段展示"变成"决策记录"。

#### 新结构

```
┌─────────────────────────────┐
│ ← 返回                      │
│                             │
│      商品名称                │
│      ¥299  |  等降价         │
│                             │
│  "为什么想买"               │
│  用户当初写的理由           │
│                             │
│  ─────── 时间线 ───────     │
│  2026-07-01  添加           │
│  2026-07-08  冷静期结束      │
│  2026-11-11  目标购物节      │
│                             │
│  ─── 当前建议 ───           │
│  当前价比目标价高 100 元，   │
│  建议继续等待。              │
│                             │
│  [记录购买] [放弃] [编辑]   │
│                             │
└─────────────────────────────┘
```

#### 改动文件

- `ui/detail/ProductDetailScreen.kt`
  - 重写布局：标题区 + reason 区 + 时间线 + 建议卡片 + 操作按钮
- `ui/detail/ProductDetailViewModel.kt`
  - 新增 `decisionAdvice` 生成逻辑
  - 新增 `timelineEvents` 构建
- `domain/usecase/GetDecisionAdviceUseCase.kt`（新增）
  - 根据价格、购物节、冷静期生成建议文本
- `domain/model/DecisionLog.kt`（新增）
  - 记录购买、放弃、价格更新等事件
- `data/local/entity/DecisionLogEntity.kt`（新增）
- `data/local/dao/DecisionLogDao.kt`（新增）

#### 验收标准
- 详情页展示"为什么想买"
- 时间线至少包含添加、冷静期结束、目标购物节
- 建议卡片根据实际数据生成

---

### 阶段 7：信息汇总页重构（2 天）

#### 目标
从节日日历变成"决策概览"。

#### 新结构

- 顶部：本月/本季需决策商品数量
- 中部：即将到来的购物节列表（弱化颜色）
- 底部：预算使用情况和 90 天未处理提醒

#### 改动文件

- `ui/festival/FestivalPlanScreen.kt`
  - 减少区块数量
  - 购物节卡片改为时间线形式
  - 增加"即将需要决策"提醒

#### 验收标准
- 页面信息密度降低 50%
- 购物节以时间线形式呈现

---

### 阶段 8：导航与动画系统（3 天）

#### 目标
让导航更轻、动画更柔和。

#### 改动文件

- `ui/shared/navigation/MainScaffold.kt`
  - 底部 Tab 改为无背景，仅图标和文字
  - FAB 改为深灰胶囊按钮，文字"记录一个想法"
  - 页面切换动画从 crossfade 改为更淡的 fadeIn/fadeOut（400 ms）
- `core/design/animation/AnimationTokens.kt`
  - 调整时长和缓动曲线
- `core/design/animation/StaggeredVisibility.kt`
  - 支持错位列出动画

#### 验收标准
- 底部栏无背景色
- FAB 为圆角胶囊
- 页面切换柔和

---

### 阶段 9：数据模型与迁移（3 天）

#### 目标
支持 reason、决策上下文、决策日志。

#### 改动文件

- `domain/model/Product.kt`
  - `reason: String?`
  - `decisionContext: DecisionContext?`
- `domain/model/DecisionContext.kt`（新增）
  - `targetPrice: Double?`
  - `targetFestivalId: String?`
  - `reminderDate: String?`
- `domain/model/DecisionLog.kt`（新增）
  - `id`, `productId`, `type`, `timestamp`, `note`, `price`
- `data/local/entity/ProductEntity.kt`
- `data/local/entity/DecisionLogEntity.kt`（新增）
- `data/local/dao/DecisionLogDao.kt`（新增）
- `data/local/AppDatabase.kt`
  - 版本 5
  - `MIGRATION_4_5`：新增 `reason`、`targetPrice`、`targetFestivalId`、`reminderDate` 字段，创建 `decision_logs` 表
- `data/repository/ProductMapper.kt`
- `data/repository/ProductRepository.kt` / `ProductRepositoryImpl.kt`
  - 新增决策日志相关方法

#### 验收标准
- 数据库迁移成功
- 旧数据不丢失
- 新字段可正常读写

---

### 阶段 10：清理、测试与发布（4 天）

#### 目标
移除旧主题、补齐测试、保证质量。

#### 改动文件

- `core/theme/Color.kt`、`Type.kt`、`Shape.kt`
  - 移除 `BuyLater*` 旧常量
- 各页面移除硬编码颜色/字号
- 测试：
  - `AddProductViewModelTest`：分步状态机测试
  - `WishlistViewModelTest`：分组逻辑测试
  - `ProductDetailViewModelTest`：建议生成测试
  - `ProductRepositoryTest`：迁移后 CRUD 测试
  - 数据库迁移测试

#### 验收标准
- 所有单元测试通过
- 编译无警告
- 深色模式、小屏设备、RTL 通过手动验证

---

## 5. 关键 Composable 改造清单

| 文件 | 改造方式 | 优先级 |
|---|---|---|
| `core/theme/*.kt` | 新增 Claude 设计令牌 | P0 |
| `core/design/ProductRow.kt` | 无边框卡片 + 状态点 | P0 |
| `core/design/SearchBar.kt` | 大圆角输入框 | P0 |
| `core/design/Button*.kt`（如有） | 深灰主按钮 | P0 |
| `ui/home/HomeScreen.kt` | 重写为决策入口 | P1 |
| `ui/add/AddProductSheet.kt` | 重写为分步 Sheet | P1 |
| `ui/add/AddProductViewModel.kt` | 新增步骤状态机 | P1 |
| `ui/wishlist/WishlistScreen.kt` | 分组列表 | P1 |
| `ui/detail/ProductDetailScreen.kt` | 决策记录布局 | P1 |
| `ui/festival/FestivalPlanScreen.kt` | 概览+时间线 | P2 |
| `ui/shared/navigation/MainScaffold.kt` | 轻量导航+柔和动画 | P2 |

---

## 6. 数据模型变更详细说明

### 6.1 `Product` 扩展

```kotlin
data class Product(
    val id: String,
    val title: String,
    val reason: String?,                    // 新增：为什么想买
    val decisionContext: DecisionContext?,  // 新增：决策条件
    val categoryId: String,
    val status: ProductStatus,
    val priority: Priority,
    val tags: List<String>,
    val currentPrice: Double?,
    val platform: String?,
    val url: String?,
    val coolingStartAt: Instant?,
    val coolingEndAt: Instant?,
    val listIds: List<String>,
    val note: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
    val purchasedAt: Instant?,
    val purchasedPrice: Double?,
    val abandonedReason: String?,
)
```

### 6.2 新增 `DecisionContext`

```kotlin
data class DecisionContext(
    val targetPrice: Double?,
    val targetFestivalId: String?,
    val reminderDate: LocalDate?,
)
```

### 6.3 新增 `DecisionLog`

```kotlin
data class DecisionLog(
    val id: String,
    val productId: String,
    val type: DecisionLogType,
    val timestamp: Instant,
    val note: String?,
    val price: Double?,
)

enum class DecisionLogType {
    CREATED,
    PRICE_UPDATED,
    COOLING_STARTED,
    COOLING_ENDED,
    REMINDER_TRIGGERED,
    PURCHASED,
    ABANDONED,
}
```

### 6.4 数据库迁移

```kotlin
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE products ADD COLUMN reason TEXT")
        db.execSQL("ALTER TABLE products ADD COLUMN targetPrice REAL")
        db.execSQL("ALTER TABLE products ADD COLUMN targetFestivalId TEXT")
        db.execSQL("ALTER TABLE products ADD COLUMN reminderDate TEXT")
        db.execSQL("""
            CREATE TABLE decision_logs (
                id TEXT PRIMARY KEY NOT NULL,
                productId TEXT NOT NULL,
                type TEXT NOT NULL,
                timestamp INTEGER NOT NULL,
                note TEXT,
                price REAL,
                FOREIGN KEY(productId) REFERENCES products(id) ON DELETE CASCADE
            )
        """)
        db.execSQL("CREATE INDEX index_decision_logs_productId ON decision_logs(productId)")
    }
}
```

---

## 7. 动画规范

### 7.1 页面切换

```kotlin
enterTransition = { fadeIn(tween(400, easing = EaseOutCubic)) },
exitTransition = { fadeOut(tween(300, easing = EaseOut)) },
```

### 7.2 列表项错位出现

```kotlin
itemsIndexed(products) { index, product ->
    AnimatedVisibility(
        visible = true,
        enter = fadeIn(tween(300, delayMillis = index * 40)) +
                slideInVertically(tween(400, delayMillis = index * 40)) { it / 4 },
    ) {
        ProductRow(product)
    }
}
```

### 7.3 Sheet 展开

```kotlin
ModalBottomSheet(
    // 使用默认 spring 动画，避免生硬滑动
)
```

### 7.4 按钮按压

```kotlin
@Composable
fun ClaudeButton(...) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = tween(150),
    )
    Box(
        modifier = Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clickable(interactionSource = interactionSource, indication = null) { ... }
    )
}
```

---

## 8. 验收标准

### 8.1 整体视觉

- [ ] 主背景为 `#FAFAF8`
- [ ] 主按钮为深灰 `#1A1A1A`，白字
- [ ] 无硬边框卡片
- [ ] 大圆角输入框和按钮
- [ ] 深色模式可用

### 8.2 交互流程

- [ ] 添加商品至少分 3 步
- [ ] 每步有明确问题引导
- [ ] 高级选项默认折叠
- [ ] 步骤间可前进/后退

### 8.3 信息架构

- [ ] 首页首屏只有一个核心输入框
- [ ] 清单页按决策紧迫度分组
- [ ] 详情页展示 reason 和时间线
- [ ] 汇总页信息密度降低

### 8.4 数据与质量

- [ ] 数据库迁移成功
- [ ] 单元测试全部通过
- [ ] 无编译警告
- [ ] 小屏设备可用

---

## 9. 时间估算与排期

| 阶段 | 内容 | 人天 | 累计 |
|---|---|---|---|
| 1 | 设计系统与主题层 | 2 | 2 |
| 2 | 核心组件库重塑 | 3 | 5 |
| 3 | 首页重构 | 3 | 8 |
| 4 | 添加商品流程重构 | 5 | 13 |
| 5 | 想买清单与清单详情重构 | 4 | 17 |
| 6 | 商品详情页重构 | 4 | 21 |
| 7 | 信息汇总页重构 | 2 | 23 |
| 8 | 导航与动画系统 | 3 | 26 |
| 9 | 数据模型与迁移 | 3 | 29 |
| 10 | 清理、测试与发布 | 4 | 33 |
| **总计** | | **33 人天** | |

**建议排期**：按阶段顺序执行，每 2–3 个阶段做一次集成测试。不要跳过阶段 1 和 2，因为它们是后续所有页面的基础。

---

## 10. 风险与回滚方案

### 10.1 主要风险

| 风险 | 影响 | 应对 |
|---|---|---|
| 数据迁移失败 | 高 | 阶段 9 单独测试，备份旧数据库 |
| 用户不适应新流程 | 中 | 保留快速输入作为兜底，逐步引导 |
| 动画性能问题 | 中 | 使用 `LazyColumn` 配合 `AnimatedVisibility`，避免全局重排 |
| 深色模式覆盖不全 | 中 | 阶段 10 做完整主题回归 |

### 10.2 回滚方案

- 如果改造中需要紧急发布，可以从阶段 1–2 切出一个 `theme-only` 分支，只发布视觉风格迁移。
- 数据迁移不可逆，执行前必须做数据库快照测试。
- 每个阶段结束后保留一个可运行的 commit，便于 bisect。

---

## 11. 建议的最小可行改造（MVP）

如果 33 人天超出预算，建议先做这个 **10 人天的 MVP**：

1. 阶段 1 + 2：主题 + 组件库（5 天）
2. 阶段 4：添加商品分步化（5 天）

这能让用户立刻感受到"Claude 式"体验，同时不影响其他页面的数据流。

---

## 12. 相关文件索引

- 设计原型：`前端设计/mobile-*.html`
- 现有设计令牌：`前端设计/css/tokens.css`
- 当前主题：`android/app/src/main/java/com/buylater/core/theme/`
- 当前组件库：`android/app/src/main/java/com/buylater/core/design/`
- 当前页面：`android/app/src/main/java/com/buylater/ui/`
- 数据模型：`android/app/src/main/java/com/buylater/domain/model/`
- 数据层：`android/app/src/main/java/com/buylater/data/`
- 测试：`android/app/src/test/`
