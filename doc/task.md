# BuyLater Android App 实现任务方案

**文档版本**：V1.0  
**撰写日期**：2026-06-13  
**前提**：基于 [BuyLater_最终项目设计文档.md](BuyLater_最终项目设计文档.md) 的产品定义和 [前端设计/](../前端设计/) 中的 UI 原型

---

## 一、技术决策

| 决策项 | 选择 | 说明 |
|---|---|---|
| 平台 | Android 原生 | Kotlin + Jetpack Compose |
| UI 风格 | Apple 设计系统（方案 A） | 沿用 `前端设计/css/tokens.css` 的设计令牌体系，在 Compose 中用自定义 Theme 覆盖 Material3 默认值 |
| 架构模式 | MVVM | ViewModel + StateFlow + Compose 收集，Google 官方推荐 |
| 实现策略 | 功能垂直切片（方案 3） | 每个功能从 Entity → DAO → Repository → ViewModel → Compose 完整做完，再进入下一个功能 |

### 技术栈明细

| 层 | 组件 | 版本要求 |
|---|---|---|
| UI | Jetpack Compose + Material3 基础组件 | Compose BOM 2024+ |
| 设计令牌 | 自定义 `BuyLaterTheme` 覆盖 M3 颜色/字体/圆角/阴影 | — |
| 导航 | Navigation Compose + `BottomNavigation` | navigation-compose 2.8+ |
| 状态管理 | ViewModel + `StateFlow` | lifecycle-viewmodel-compose 2.8+ |
| 数据库 | Room + KSP | room 2.6+ |
| 本地通知 | NotificationCompat + WorkManager | — |
| 图片加载 | Coil Compose | coil-compose 2.6+ |
| 依赖注入 | Hilt | hilt 2.50+ |
| 序列化 | kotlinx.serialization（标签 JSON 字段） | 1.6+ |
| 最低 SDK | Android 8.0（API 26） | — |

---

## 二、UI 设计令牌映射

将 `前端设计/css/tokens.css` 中的 Apple 设计令牌映射为 Compose 代码：

### 2.1 色彩映射

```kotlin
// core/theme/Color.kt
// ---- 表面 ----
val BuyLaterBg = Color(0xFFFFFFFF)
val BuyLaterSurface = Color(0xFFF5F5F7)
val BuyLaterSurfaceWarm = Color(0xFFFBFBFD)

// ---- 前景文字 ----
val BuyLaterFg = Color(0xFF1D1D1F)
val BuyLaterFg2 = Color(0xFF424245)
val BuyLaterMuted = Color(0xFF6E6E73)
val BuyLaterMeta = Color(0xFF86868B)

// ---- 强调色（保持 Apple 蓝色）----
val BuyLaterAccent = Color(0xFF0071E3)
val BuyLaterAccentOn = Color(0xFFFFFFFF)

// ---- 状态色（8色）----
val StatusWant = Color(0xFF0071E3)
val StatusCooling = Color(0xFF8B5CF6)
val StatusWaitPrice = Color(0xFFF59E0B)
val StatusWaitFestival = Color(0xFFEC4899)
val StatusMustBuy = Color(0xFF10B981)
val StatusMaybe = Color(0xFF6E6E73)
val StatusPurchased = Color(0xFF16A34A)
val StatusAbandoned = Color(0xFF9CA3AF)

// ---- 语义色 ----
val BuyLaterSuccess = Color(0xFF16A34A)
val BuyLaterWarn = Color(0xFFEAB308)
val BuyLaterDanger = Color(0xFFDC2626)
```

### 2.2 字体映射

```kotlin
// core/theme/Type.kt
// Android 无 SF Pro，使用系统默认字体 + 备选
// Display 大号：fontWeight = SemiBold, fontSize = 22/20sp
// Body 正文：fontWeight = Normal, fontSize = 17sp
// Caption 辅助：fontWeight = Medium, fontSize = 12sp
// Mono 价格：fontFamily = FontFamily.Monospace, fontSize = 13sp
```

### 2.3 间距与圆角

```kotlin
// core/theme/Spacing.kt — 映射 CSS 变量
object AppDimens {
    val space1 = 4.dp;  val space2 = 8.dp;  val space3 = 12.dp
    val space4 = 16.dp; val space5 = 20.dp; val space6 = 24.dp
    val space8 = 32.dp; val space12 = 48.dp
}

// core/theme/Shape.kt
object AppShapes {
    val sm = RoundedCornerShape(8.dp)
    val md = RoundedCornerShape(12.dp)
    val lg = RoundedCornerShape(18.dp)
    val pill = RoundedCornerShape(50.percent)
}
```

### 2.4 前端原型 → Compose 组件映射

| 原型 CSS 组件 | Compose 组件 | 参考文件 |
|---|---|---|
| `.status-chip` | `StatusChip` | `core/design/StatusChip.kt` |
| `.tag` / `.tag.festival` | `AppTag` | `core/design/AppTag.kt` |
| `.filter-chips` + `.filter-chip` | `FilterChipRow` | `core/design/FilterChips.kt` |
| `.stats-grid` + `.stat-item` | `StatGrid` | `core/design/StatGrid.kt` |
| `.festival-card` / `.home-festival-card` | `FestivalCard` | `core/design/FestivalCard.kt` |
| `.product-row` | `ProductRow` | `core/design/ProductRow.kt` |
| `.search-bar` | `SearchBar` | `ui/wishlist/components/SearchBar.kt` |
| `.bottomsheet` | `ModalBottomSheet` | `core/design/BottomSheet.kt` |
| `.budget-bar` | `BudgetBar` | `core/design/BudgetBar.kt` |
| `.empty-state` | `EmptyState` | `core/design/EmptyState.kt` |
| `.btn-primary` / `.btn-secondary` | `AppButton` | `core/design/AppButton.kt` |

---

## 三、项目包结构

```text
app/src/main/java/com/buylater/
│
├── BuyLaterApplication.kt          // @HiltAndroidApp
├── MainActivity.kt                 // setContent { BuyLaterTheme { NavHost } }
│
├── core/
│   ├── theme/
│   │   ├── Theme.kt                // BuyLaterTheme (Apple Token 覆盖 M3)
│   │   ├── Color.kt                // 状态色、语义色
│   │   ├── Type.kt                 // 字体定义
│   │   └── Shape.kt                // 圆角体系
│   ├── design/                     // Apple 风格组件库
│   │   ├── StatusChip.kt           // 状态标签（8色）
│   │   ├── AppTag.kt               // 普通标签 + 购物节标签
│   │   ├── FilterChipRow.kt        // 横向滚动筛选组
│   │   ├── StatGrid.kt             // 4列统计网格
│   │   ├── FestivalCard.kt         // 购物节卡片
│   │   ├── ProductRow.kt           // 商品列表行
│   │   ├── BottomSheet.kt          // 半屏弹窗脚手架
│   │   ├── BudgetBar.kt            // 预算进度条
│   │   ├── EmptyState.kt           // 空状态页
│   │   ├── AppButton.kt            // 按钮（主/次/危险）
│   │   └── SearchBar.kt            // 搜索栏
│   └── util/
│       ├── PriceFormatter.kt       // ¥ 格式化
│       ├── DateFormatter.kt        // 时间/倒计时格式化
│       └── CoolingCalculator.kt    // 冷静期剩余计算
│
├── data/
│   ├── local/
│   │   ├── entity/
│   │   │   ├── ProductEntity.kt    // Room @Entity (24 字段)
│   │   │   └── BudgetEntity.kt
│   │   ├── dao/
│   │   │   ├── ProductDao.kt       // @Dao, Flow 查询 + 筛选
│   │   │   └── BudgetDao.kt
│   │   ├── converter/
│   │   │   └── Converters.kt       // List<String> ↔ JSON
│   │   └── AppDatabase.kt          // @Database, 单例
│   ├── repository/
│   │   ├── ProductRepository.kt    // 接口
│   │   ├── ProductRepositoryImpl.kt
│   │   ├── BudgetRepository.kt
│   │   └── BudgetRepositoryImpl.kt
│   └── di/
│       └── DataModule.kt           // @Module: DB, DAO, Repository 绑定
│
├── domain/
│   ├── model/
│   │   ├── Product.kt              // 领域模型（对应原型 data.js 中的 product 对象）
│   │   ├── ProductStatus.kt        // enum: 8 个状态（对应原型 STATUSES）
│   │   ├── ProductCategory.kt      // enum: 11 分类 + icon + name（对应原型 CATEGORIES）
│   │   ├── ShoppingFestival.kt     // 购物节定义（对应原型 FESTIVALS）
│   │   ├── Tag.kt                  // 预设标签（对应原型 PRESET_TAGS + PLATFORM_TAGS）
│   │   └── Budget.kt
│   └── usecase/
│       └── FestivalStatsUseCase.kt // 购物节统计计算（对应原型 computeFestivalStats）
│
├── ui/
│   ├── home/
│   │   ├── HomeScreen.kt           // 首页（参考 mobile-home.html）
│   │   ├── HomeViewModel.kt
│   │   └── components/
│   │       ├── StatusSummaryGrid.kt
│   │       ├── UpcomingFestivalSection.kt
│   │       └── RecentItemsSection.kt
│   │
│   ├── wishlist/
│   │   ├── WishlistScreen.kt       // 想买清单（参考 mobile-wishlist.html）
│   │   ├── WishlistViewModel.kt
│   │   └── components/
│   │       ├── FilterSection.kt
│   │       └── SortMenu.kt
│   │
│   ├── festival/
│   │   ├── FestivalPlanScreen.kt   // 购物节计划（参考 mobile-festival.html）
│   │   ├── FestivalPlanViewModel.kt
│   │   └── components/
│   │       ├── ViewToggleTabs.kt
│   │       └── FestivalGroupCard.kt
│   │
│   ├── detail/
│   │   ├── ProductDetailScreen.kt  // 商品详情（参考 mobile-detail.html）
│   │   ├── ProductDetailViewModel.kt
│   │   └── components/
│   │       ├── DetailHero.kt
│   │       ├── DetailSection.kt
│   │       ├── CoolingBadge.kt
│   │       └── EditSheet.kt
│   │
│   ├── add/
│   │   ├── AddProductSheet.kt      // 快速添加 BottomSheet
│   │   └── AddProductViewModel.kt
│   │
│   └── shared/
│       └── navigation/
│           ├── Screen.kt           // sealed class 路由定义
│           └── MainScaffold.kt      // Scaffold + BottomNav + FAB
│
└── di/
    └── ViewModelModule.kt          // @Module: ViewModel 注入
```

---

## 四、数据模型设计

### 4.1 ProductEntity（对应原型 Product 对象 + 项目文档 8.1 节）

```kotlin
@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,            // UUID
    val name: String,                      // 商品名称
    val category: String,                  // 商品类型 ID（如 "game-cart"）
    val status: String,                    // 商品状态 ID（如 "want"）
    val currentPrice: Double?,             // 当前价格
    val targetPrice: Double?,              // 目标价格
    val tags: String?,                     // JSON Array: ["实体卡带","Switch"]
    val festivalTags: String?,             // JSON Array: ["double11","618"]
    val targetDate: Long?,                 // 目标购买日期 (epoch millis)
    val releaseDate: Long?,                // 发售日 (epoch millis)
    val coolingDays: Int?,                 // 冷静期天数
    val coolingStart: Long?,               // 冷静期开始时间 (epoch millis)
    val series: String?,                   // 所属系列
    val note: String?,                     // 备注
    val imagePath: String?,                // 本地图片路径
    val link: String?,                     // 商品链接
    val priority: Int,                     // 优先级 1-5，默认 3
    val actualPrice: Double?,              // 实际购买价格
    val purchasedAt: Long?,                // 实际购买日期 (epoch millis)
    val createdAt: Long,                   // 创建时间
    val updatedAt: Long                    // 更新时间
)
```

### 4.2 ProductDao（核心查询）

```kotlin
@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY createdAt DESC")
    fun getAllProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :id")
    fun getProductById(id: String): Flow<ProductEntity?>

    @Query("SELECT * FROM products WHERE status = :status ORDER BY createdAt DESC")
    fun getProductsByStatus(status: String): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE category = :category ORDER BY createdAt DESC")
    fun getProductsByCategory(category: String): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE festivalTags LIKE '%' || :festivalId || '%' ORDER BY createdAt DESC")
    fun getProductsByFestival(festivalId: String): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE name LIKE '%' || :query || '%' OR note LIKE '%' || :query || '%' ORDER BY createdAt DESC")
    fun searchProducts(query: String): Flow<List<ProductEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity)

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Delete
    suspend fun deleteProduct(product: ProductEntity)
}
```

---

## 五、垂直切片实现计划

总共 8 个切片，每个切片的目标和产出如下。

### 切片 1：项目基础搭建

**目标**：跑通 Android Studio → Gradle 编译 → Hilt DI → 空页面显示

**任务**：
1. 创建 Android 项目（Empty Compose Activity + Hilt）
2. `build.gradle.kts` 引入所有依赖（Room, Hilt, Navigation, Coil, Notification）
3. 编写 `BuyLaterTheme`（覆盖 M3 默认值，注入 Apple 设计令牌）
4. 编写 `Color.kt` / `Type.kt` / `Shape.kt` / `AppDimens`
5. 创建 `AppDatabase` 骨架（空数据库，预留迁移策略）
6. 创建 `MainScaffold`（`Scaffold` + `BottomNavigation` 3 Tab + `FloatingActionButton`）
7. 3 个 Tab 页占位（`HomeScreen` / `WishlistScreen` / `FestivalPlanScreen` 骨架）
8. 验证编译通过，Hilt 注入正常，3 个 Tab 可切换

**产出**：空项目可运行，Tab 导航正常，Theme 生效

---

### 切片 2：商品添加闭环（第一个完整链路）

**目标**：FAB → BottomSheet 添加商品 → Room 写入 → 列表回显

**任务**：
1. `ProductEntity` + `ProductDao`（CRUD 方法）
2. `ProductRepository` 接口 + `ProductRepositoryImpl`（封装 DAO 调用）
3. `domain/model/Product.kt`（领域模型，Entity ↔ Domain 映射）
4. `domain/model/ProductStatus.kt` / `ProductCategory.kt` / `ShoppingFestival.kt`（枚举常量）
5. `DataModule.kt`（Hilt 绑定 Room DB / DAO / Repository）
6. `AddProductViewModel`（表单状态管理，保存逻辑）
7. `AddProductSheet.kt`（BottomSheet UI，参考原型 `bottomsheet`）
   - 商品名称输入框
   - 类型选择 4×2 网格（参考原型 `.category-grid`）
   - 状态快捷选择按钮（参考原型 `.quick-status-btn`）
   - 当前价格 / 目标价格行
   - 保存按钮
8. `WishlistScreen` 初版（`LazyColumn` 显示所有商品，从 Room 读取）
9. `WishlistViewModel`（持有 `allProducts: StateFlow`）
10. `ProductRow` 组件（类型图标 + 名称 + 状态 Chip + 价格）
11. 端到端验证：FAB 添加 → Room 写入 → 列表自动刷新

**产出**：可添加商品并在列表中实时看到

---

### 切片 3：想买清单页增强

**目标**：完整的筛选/搜索/排序功能

**任务**：
1. `SearchBar` 组件（参考原型 `.search-bar`，输入即过滤）
2. `FilterSection`（参考原型 `.filter-chips`：状态/类型/购物节三行横向 Chip 组）
3. `SortMenu`（参考原型排序 PopupMenu：最新/最早/价格高低/优先级）
4. `WishlistViewModel` 增强（搜索+筛选+排序组合逻辑）
5. `AppTag` 组件（参考原型 `.tag` 和 `.tag.festival`）
6. 空状态页面（`EmptyState` 组件 + 引导文案）

**产出**：清单页完整可用

---

### 切片 4：首页

**目标**：首页三模块全部展示真实数据

**任务**：
1. `HomeViewModel`（聚合状态统计/购物节倒计时/最近 5 条）
2. `StatusSummaryGrid`（参考原型 `.stats-grid`，4列，点击跳转到清单对应筛选）
3. `UpcomingFestivalSection`（参考原型 `.home-festival-card`，倒计时 + 商品统计）
4. `RecentItemsSection`（参考原型 `.recent-item`，最近 5 条商品行）
5. 首页作为 App 启动默认 Tab

**产出**：首页完整可用

---

### 切片 5：购物节计划页

**目标**：三种分组视图 + 预算进度条

**任务**：
1. `FestivalPlanViewModel`（支持三种分组模式切换）
2. `FestivalStatsUseCase`（计算每个节日/类型/状态下的统计）
3. `ViewToggleTabs`（参考原型 `.view-toggle`：按购物节/按类型/按状态）
4. `FestivalGroupCard`（参考原型 `.f-group-header` + `.f-items`，可展开/折叠）
5. `BudgetBar` 组件（参考原型 `.budget-bar`）
6. 每个组的统计信息（商品数量/当前总价/目标总价/预算使用率）

**产出**：购物节计划页完整可用

---

### 切片 6：商品详情与编辑

**目标**：详情展示 + 编辑模式 + 状态流转 + 删除确认

**任务**：
1. `ProductDetailViewModel`（加载单个商品，编辑/标记已购/标记放弃/删除）
2. `ProductDetailScreen`（参考原型结构）
   - `DetailHero`：大图 + 商品名 + 状态 Chip
   - `CoolingBadge`：冷静期倒计时（参考原型 `.cooling-badge`）
   - 基本信息区：类型/状态/优先级
   - 价格信息区：当前价/目标价/实际购买价 + 价格达标提示
   - 标签区：标签 + 购物节标签
   - 时间信息区：目标日期/发售日/系列
   - 备注区
   - 记录信息区：创建时间/最后修改
3. `EditSheet`（参考原型编辑模式，切换编辑/查看）
4. 操作栏（参考原型 `.action-bar`：标记已购买/标记已放弃/删除）
5. 删除确认弹窗（参考原型 `.modal-overlay`）

**产出**：详情页完整可用

---

### 切片 7：提醒系统

**目标**：购物节前提醒 + 冷静期到期提醒 + 目标日期提醒

**任务**：
1. `NotificationHelper`（创建通知渠道 `buy_later_reminders`）
2. `ReminderWorker`（`PeriodicWorkRequest`，每天检查一次需提醒的商品）
3. 提醒逻辑：
   - 购物节前 3 天：汇总提醒 "双11 快到了，你有 8 件商品正在等待"
   - 冷静期到期提醒：单商品提醒 "你 X 天前想买的 XX，现在还想买吗？"
   - 目标购买日期提醒：到期当天提醒
4. 通知点击跳转：购物节提醒 → FestivalPlanScreen，冷静期/目标日期 → ProductDetailScreen
5. 权限处理：Android 13+ 运行时通知权限请求

**产出**：三种提醒全部可用

---

### 切片 8：预算管理

**目标**：预算设置 + 超预算提醒

**任务**：
1. `BudgetEntity` + `BudgetDao`
2. `BudgetRepository` + Impl
3. 预算设置页（购物节预算/月度预算）
4. 预算进度条集成到首页和购物节计划页
5. 超预算提醒（预算使用率 > 80% 黄色，> 100% 红色）

**产出**：预算管理完整可用

---

## 六、前端原型到 Compose 的页面布局对照

### 6.1 首页布局（参考 `mobile-home.html`）

```
┌─────────────────────────────────┐
│  StatusBar (28dp)               │
├─────────────────────────────────┤
│  TopAppBar: "BuyLater"    [⚙️]  │  ← app-header
├─────────────────────────────────┤
│  Section: 我的购物计划 (共N件)    │
│  StatGrid (4×2 状态统计)         │  ← stats-grid + stat-item
│                                 │
│  Section: 即将到来的购物节        │
│  FestivalCard: 双11 8件 ¥2680  │  ← home-festival-card
│  FestivalCard: 618  4件 ¥1260  │
│                                 │
│  Section: 最近添加               │
│  ProductRow × 5                 │  ← recent-item
├─────────────────────────────────┤
│  BottomNav: 首页 | 清单 | 购物节  │  ← bottom-nav
├─────────────────────────────────┤
│         [ FAB ＋ ]              │  ← fab
└─────────────────────────────────┘
```

### 6.2 想买清单布局（参考 `mobile-wishlist.html`）

```
┌─────────────────────────────────┐
│  TopAppBar: "想买清单"  [排序▾]  │
├─────────────────────────────────┤
│  SearchBar                      │  ← search-bar
├─────────────────────────────────┤
│  Filter: 按状态 ──────────────   │  ← filter-chips
│  Filter: 按类型 ──────────────   │
│  Filter: 按购物节 ────────────   │
├─────────────────────────────────┤
│  共 N 件商品                     │
│  ProductRow ─────────────────   │
│  ProductRow ─────────────────   │
│  ...                            │
├─────────────────────────────────┤
│  BottomNav                      │
│         [ FAB ＋ ]              │
└─────────────────────────────────┘
```

### 6.3 购物节计划布局（参考 `mobile-festival.html`）

```
┌─────────────────────────────────┐
│  TopAppBar: "购物节计划"         │
├─────────────────────────────────┤
│  [按购物节] [按类型] [按状态]     │  ← view-toggle
├─────────────────────────────────┤
│  🎉 双11  8件 目标¥2450 [151天]  │  ← f-group-header
│    ▸ BudgetBar: ████░░░░ 80%    │  ← f-budget
│    ▸ 展开列表 ────────────────   │  ← f-items
│                                 │
│  🛍️ 618   4件 目标¥1260 [已结束] │
│                                 │
│  (或：按类型 / 按状态分组)        │
├─────────────────────────────────┤
│  BottomNav                      │
│         [ FAB ＋ ]              │
└─────────────────────────────────┘
```

### 6.4 商品详情布局（参考 `mobile-detail.html`）

```
┌─────────────────────────────────┐
│  ← 返回    商品详情    [编辑 ✏️]  │  ← back-header
├─────────────────────────────────┤
│  🎮  塞尔达传说：王国之泪        │  ← detail-hero
│      [想买]                      │
│                                 │
│  🧊 冷静期中 剩余 2 天 14 小时   │  ← cooling-badge
│                                 │
│  ── 基本信息 ────────────────── │
│  类型    🎮 游戏卡带              │
│  状态    [想买]                  │
│  优先级  ⭐⭐⭐⭐                 │
│                                 │
│  ── 价格信息 ────────────────── │
│  当前价格  ¥320                  │
│  目标价格  ¥280                  │
│  🎯 已达到目标价！               │  ← 价格达标提示
│                                 │
│  ── 标签 ───────────────────── │
│  [实体卡带] [Switch] [双11]     │
│                                 │
│  ── 时间信息 ────────────────── │
│  目标日期  未设置                 │
│  发售日    2023/05/12           │
│  系列      塞尔达系列            │
│                                 │
│  ── 备注 ───────────────────── │
│  等双11好价，不急                │
├─────────────────────────────────┤
│  [标记已购买] [标记已放弃] [删除] │  ← action-bar
└─────────────────────────────────┘
```

---

## 七、原型数据常量直接复用

`前端设计/js/data.js` 中的常量可直接转为 Kotlin 枚举/对象：

- **CATEGORIES** → `ProductCategory` 枚举（11 项，含 `id/name/icon`）
- **STATUSES** → `ProductStatus` 枚举（8 项，含 `id/name/color/cssClass`）
- **FESTIVALS** → `ShoppingFestival` 数据类列表（7 个，含 `id/name/date/icon/color`）
- **PRESET_TAGS** / **PLATFORM_TAGS** → `Tag` 数据类列表
- **SAMPLE_PRODUCTS** → `ProductRepository` 的预置数据（首次启动 `onCreate` 回调中插入 12 条示例数据）
- **SAMPLE_BUDGETS** → `BudgetRepository` 的预置数据（3 条示例预算）

---

## 八、开发前置检查清单

开始写代码前确认：

- [ ] Android Studio Hedgehog (2024.1+) 已安装
- [ ] JDK 17 已配置
- [ ] Kotlin 2.0+ 插件已更新
- [ ] 创建项目选择 "Empty Compose Activity + Hilt"
- [ ] `gradle.properties` 中启用 `android.useAndroidX=true`, `kotlin.code.style=official`
- [ ] `build.gradle.kts` 中 KSP 替代 kapt（Room + Hilt 代码生成）
- [ ] 最低 SDK 设为 26 (Android 8.0)
- [ ] Git 初始化 + `.gitignore`（含 `.superpowers/`）

---

## 九、关键验证节点

| 切片 | 验证方法 | 通过标准 |
|---|---|---|
| 切片 1 | 编译安装到模拟器 | 3 个 Tab 可切换，Theme 颜色正确 |
| 切片 2 | FAB → 添加商品 → 查看列表 | 添加后列表立即出现新商品，重启后数据保持 |
| 切片 3 | 搜索/筛选/排序各操作一遍 | 搜索结果正确，筛选组合生效，排序切换生效 |
| 切片 4 | 打开 App 看首页 | 统计数据与清单一致，购物节倒计时正确 |
| 切片 5 | 购物节页切换三个视图 | 分组正确，统计金额正确，展开/折叠正常 |
| 切片 6 | 详情页编辑+状态流转+删除 | 编辑保存正确，状态流转正确，删除有确认 |
| 切片 7 | 模拟时间触发提醒 | 通知弹出，点击跳转正确页面 |
| 切片 8 | 设置预算后添加商品 | 进度条变化，超预算时显示警告 |

---

*本文档基于以下产出的综合决策：BuyLater_最终项目设计文档.md（产品定义）、前端设计/（UI 原型）、coding.md（编码规范）、CLAUDE.md（项目上下文）。*
