# BuyLater 编码规范

**项目**：BuyLater  
**技术栈**：Android 原生 (Kotlin + Jetpack Compose) + Room + Hilt + Navigation Compose  
**文档版本**：V2.1  
**生效日期**：2026-09-23

> 本文件只写编码规范。项目结构、依赖版本、架构约定以仓库根目录 `AGENTS.md` 为唯一事实来源，二者冲突时以 `AGENTS.md` 为准。

---

## 1. 技术栈版本

下表为仓库**当前实际使用**的版本（依据 `android/app/build.gradle.kts`、`android/build.gradle.kts` 与 `AGENTS.md`"依赖版本"节）。升级依赖时同步更新本表。

| 组件 | 选型 | 版本 |
|---|---|---|
| 语言 | Kotlin | 2.2.20（含 `kotlin.plugin.compose` / `kotlin.plugin.serialization` 两个编译器插件） |
| 构建 | Gradle (wrapper) / AGP | 9.1.0 / 8.13.0 |
| JDK | JDK 25（`jvmTarget` 仍为 17，产物字节码不变） | — |
| Android SDK | compileSdk 36 + buildTools 36.1.0 | minSdk 26 / targetSdk 36 |
| 框架 | Jetpack Compose | Compose BOM 2025.06.00（compose/foundation 1.8.2、material3 1.3.2） |
| 状态管理 | ViewModel + StateFlow | lifecycle-viewmodel-compose 2.8.7 |
| 数据库 | Room + KSP2 | room 2.8.5（KSP 2.2.20-2.0.4） |
| 导航 | Navigation Compose | 2.9.0（声明 2.8.5，被 hilt-navigation-compose 1.3.0 传递拉高） |
| 依赖注入 | Hilt | 2.57.2（androidx.hilt 1.3.0） |
| 本地通知 | NotificationCompat + WorkManager | work-runtime-ktx 2.9.0 |
| 序列化 | kotlinx.serialization | 1.6.3 |
| 偏好存储 | DataStore Preferences | 1.1.1 |
| 启动画面 | androidx.core:core-splashscreen | 1.0.1 |
| 测试 | JUnit 4.13.2 + MockK 1.14.9 + Turbine 1.1.0 + Compose UI Test | — |

---

## 2. 项目目录结构

```text
app/src/main/java/com/buylater/
│
├── BuyLaterApplication.kt          // @HiltAndroidApp + WorkManager 调度入口
├── MainActivity.kt                 // setContent { AppTheme { MainScaffold } }
│
├── core/
│   ├── theme/
│   │   ├── Theme.kt                // AppTheme + M3 ColorScheme + surfaceContainer 映射
│   │   ├── Color.kt                // AppColors 令牌（浅/深两套）+ App* getter
│   │   ├── Type.kt                 // AppTypography
│   │   └── Shape.kt                // AppShapes + CardCorner/SheetCorner/PillCorner/
│   │                               // SmallPillCorner/IconTileCorner/DockCorner
│   ├── design/                     // 可复用组件库（清单见 AGENTS.md"核心 UI 组件"）
│   │   ├── StatusChip.kt / ProductRow.kt / SearchBar.kt / SelectablePill.kt
│   │   ├── BudgetBar.kt / EmptyState.kt / SectionCard.kt / GroupHeader.kt
│   │   ├── CardChrome.kt / ColorHex.kt / AppBottomSheet.kt (统一底部弹窗外壳)
│   │   ├── Placeholder.kt / Skeletons.kt / SharedTransition.kt / Dimens.kt
│   │   └── animation/              // AnimationTokens / FabTransitions / Pressable(pressableClickable)
│   ├── notification/               // WorkManager：ReminderScheduler / ReminderWorker /
│   │                               // RefreshProductStatusWorker / NotificationHelper
│   └── util/                       // PriceFormatter / DateFormatter / CoolingCalculator
│
├── data/
│   ├── local/
│   │   ├── entity/                 // ProductEntity / ShoppingListEntity /
│   │   │                           // ProductListCrossRef / ProductWithLists / BudgetEntity(仅保表)
│   │   ├── dao/                    // ProductDao / ShoppingListDao
│   │   ├── AppDatabase.kt          // version=9 + 7 个迁移
│   │   ├── DefaultList.kt          // 默认清单的唯一定义点
│   │   └── FestivalDateStore.kt / FilterPreferences.kt / SearchHistoryStore.kt /
│   │                               // SettingsPreferences.kt
│   ├── repository/                 // ProductRepositoryImpl / ShoppingListRepositoryImpl /
│   │                               // FestivalRepositoryImpl / ProductMapper / CrossRefWriter
│   ├── backup/                     // BackupManager + BackupSerializer(@Serializable 直映实体)
│   └── di/DataModule.kt
│
├── domain/
│   ├── model/                      // Product / ProductStatus(+Rules) / Priority / ProductCategory /
│   │                               // ShoppingFestival / CustomFestivalEntry / ShoppingList(+ListSortRule) /
│   │                               // DecisionPartition / ProductActions / TimeExt
│   ├── repository/                 // ProductRepository / ShoppingListRepository / FestivalRepository
│   └── usecase/                    // 仅保留有真实逻辑的用例
│
├── ui/
│   ├── lists/                      // ListsScreen/ViewModel、ListDetailScreen/ViewModel、
│   │                               // AddEditListSheet、components/（首屏）
│   ├── products/                   // ProductsScreen/ViewModel、ProductFilterPanel、components/
│   ├── search/                     // SearchScreen/ViewModel
│   ├── detail/                     // ProductDetailScreen/ViewModel、EditConditionsSheet、components/
│   ├── add/                        // AddProductSheet/Steps/ViewModel、AddSheetComponents(表单组件)
│   ├── settings/ about/
│   └── shared/
│       ├── form/ProductFormFields.kt    // 添加流程与编辑弹窗共用的字段块
│       └── navigation/             // Screen.kt + MainScaffold.kt
│
└── (无 di/ViewModelModule.kt：@HiltViewModel 不需要显式绑定)
```

---

## 3. 命名规范

### 3.1 文件命名

| 类型 | 规则 | 示例 |
|---|---|---|
| Screen 文件 | `{Feature}Screen.kt` | `ListsScreen.kt` |
| ViewModel 文件 | `{Feature}ViewModel.kt` | `ListsViewModel.kt` |
| 组件文件 | `{ComponentName}.kt` | `ProductRow.kt` |
| DAO 文件 | `{Domain}Dao.kt` | `ProductDao.kt` |
| Entity 文件 | `{Domain}Entity.kt` | `ProductEntity.kt` |
| Repository 文件 | `{Domain}Repository.kt` | `ProductRepository.kt` |
| Repository 实现 | `{Domain}RepositoryImpl.kt` | `ProductRepositoryImpl.kt` |
| 模型文件 | 单数名词 | `Product.kt` |
| 工具文件 | `{Name}Formatter.kt` 或 `{Name}Calculator.kt` | `PriceFormatter.kt` |

### 3.2 Kotlin 命名

| 类型 | 规则 | 示例 |
|---|---|---|
| 类/接口 | PascalCase | `ProductRepository` |
| 枚举 | PascalCase，常量 UPPER_SNAKE_CASE | `ProductStatus.CAPTURED` |
| 变量/参数/方法 | camelCase | `currentPrice`，`onSave()` |
| 常量（顶层/伴生对象） | UPPER_SNAKE_CASE | `DEFAULT_LIST_ID` |
| 私有成员 | 无前缀，与公有区分靠可见性修饰符 | `private val _state`（ViewModel 内部） |
| 文件命名 | PascalCase | `ProductDetailScreen.kt` |
| Composable 函数 | PascalCase，名词优先 | `@Composable fun ProductRow(...)` |
| 枚举持久化 id | 小写 + snake_case，与枚举名解耦 | `ProductStatus.REVIEW_DUE` 的 id 为 `"review_due"` |

### 3.3 Composable 命名

```kotlin
// Screen：{Feature}Screen，使用 Screen 后缀以区别于普通 Composable
@Composable
fun ListsScreen(
    onListClick: (String) -> Unit,
    onSettingsClick: () -> Unit,
    viewModel: ListsViewModel = hiltViewModel(),
) { ... }

// 可复用组件：描述性名称，必填参数在前、带默认值的 Modifier 放其后
@Composable
fun ProductRow(
    product: Product,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showStatusChip: Boolean = true,
) { ... }

// 私有子组件：无特殊前缀
@Composable
private fun PriceSection(currentPrice: Double?, targetPrice: Double?) { ... }
```

---

## 4. 代码格式

遵循 Kotlin 官方代码风格。

### 4.1 代码风格配置

仓库**没有** `.editorconfig`，也没有配置 ktlint；风格由 `android/gradle.properties` 的 `kotlin.code.style=official` 指定，即 Kotlin 官方代码风格。以下约定按官方风格执行：

- 缩进：4 空格
- 行宽：120 字符
- 尾随逗号：多行参数/实参列表启用
- 无行尾空格

> 说明：现有代码中部分文件使用通配符 import（如 `androidx.compose.material3.*`、`kotlinx.coroutines.flow.*`），属历史遗留；新增代码请逐个列出 import。

### 4.2 Composable 结构

```kotlin
// 正确：必填参数在前，带默认值的 Modifier 紧随其后，语义分组
@Composable
fun ProductRow(
    product: Product,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showStatusChip: Boolean = true,
) {
    // 卡片/列表项等主要可点击元素用 pressableClickable，不直接写裸 clickable
    Row(
        modifier = modifier
            .fillMaxWidth()
            .pressableClickable(onClick = onClick, haptic = false)
            .padding(horizontal = Dimens.CardPadding, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CategoryIcon(categoryId = product.categoryId)
        ProductInfo(title = product.title, status = product.status)
        PriceSection(currentPrice = product.currentPrice, targetPrice = product.targetPrice)
    }
}
```

### 4.3 其他格式规则

- 表达式超过 2 个条件时拆分为 when 或 if-else 块，不写嵌套三目
- 函数超过 30 行必须拆分
- 文件超过 300 行必须拆分
- CompositionLocal 用于主题令牌注入
- 使用 `@Stable` 标注不可变数据类

---

## 5. ViewModel 与 StateFlow 使用规范

### 5.1 ViewModel 结构模板

```kotlin
data class ListsUiState(
    val lists: List<ShoppingList> = emptyList(),
    val isLoading: Boolean = true,
)

@HiltViewModel
class ListsViewModel @Inject constructor(
    private val shoppingListRepository: ShoppingListRepository,
) : ViewModel() {

    // Flow → 热流统一用 stateIn；不要手写 MutableStateFlow + collect { _state.value = it }
    val uiState: StateFlow<ListsUiState> = shoppingListRepository.getAllLists()
        .map { lists -> ListsUiState(lists = lists, isLoading = false) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ListsUiState(),
        )

    fun onSearch(query: String) { ... }

    fun onStatusFilter(status: ProductStatus?) { ... }
}
```

**例外**：需要在数据更新时保留瞬态 UI 字段（弹窗开关、编辑中的草稿等）时，沿用 `ListsViewModel` / `ProductsViewModel` 的 `combine { ... _uiState.value.copy(...) }.collect` 模式：

```kotlin
private val _uiState = MutableStateFlow(ProductsUiState())
val uiState: StateFlow<ProductsUiState> = _uiState.asStateFlow()

init {
    viewModelScope.launch {
        combine(listRepo.getAllLists(), productRepo.getAllProducts()) { lists, products ->
            _uiState.value.copy(lists = lists, allProducts = products, isLoading = false)
        }.collect { _uiState.value = it }
    }
}
```

其他约定：

- 派生数据（过滤/分组/统计）在 ViewModel 里算一次存进 UiState，不要在 Compose 重组期间重复计算
- use case 只在**有真实逻辑**时保留（`ExecuteProductActionUseCase` / `SaveProductUseCase` / `CreateListUseCase`）；一行转发的薄封装不要新增，ViewModel 直接注入 Repository
- 时间来源尽量通过参数注入（默认 `Instant.now()`），便于测试

### 5.2 Compose 收集 StateFlow

```kotlin
@Composable
fun ListsScreen(
    onListClick: (String) -> Unit,
    viewModel: ListsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ListContent(
        uiState = uiState,
        onListClick = onListClick,
    )
}
```

### 5.3 不允许的操作

- 不在 Composable 中执行副作用（数据库写入等），副作用放 ViewModel 的 `viewModelScope`
- 不在 ViewModel 中持有 Activity Context 或 View 引用；确需 Context 时按 `SettingsViewModel` 的做法注入 `@ApplicationContext`
- ViewModel 不暴露可变对象（`MutableStateFlow` 私有，对外只给 `StateFlow`）

---

## 6. Room 数据库规范

### 6.1 Entity 定义

```kotlin
// ProductEntity.kt
@Serializable
@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val title: String,
    val reason: String? = null,
    val categoryId: String = "other",
    val status: String = "captured",
    val priority: String = "casual",
    val purchaseStrategy: String? = null,      // 已废弃：领域层不再使用，仅为兼容 schema 保留
    val tags: String? = null,                  // JSON Array
    val currentPrice: Double? = null,
    val targetPrice: Double? = null,
    val platform: String? = null,
    val url: String? = null,
    val festivalId: String? = null,
    val reminderDate: Long? = null,            // epoch millis
    val coolingStartAt: Long? = null,
    val coolingEndAt: Long? = null,
    val seriesName: String? = null,
    val budgetGroupId: String? = null,         // 同上：仅为兼容 schema 保留
    val note: String? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val purchasedAt: Long? = null,
    val purchasedPrice: Double? = null,
    val abandonedReason: String? = null,
    val lastActionAt: Long? = null,
)
```

实体同时用于 JSON 备份，因此**新增字段必须给默认值**，否则旧备份反序列化会失败。

### 6.2 DAO 规范

```kotlin
@Dao
interface ProductDao {
    // 商品与其清单关联一起读，用 @Transaction + ProductWithLists
    @Transaction
    @Query("SELECT * FROM products ORDER BY createdAt DESC")
    fun getAllProducts(): Flow<List<ProductWithLists>>

    /** 一次性读取（后台任务用）：不做清单关联，避免多余的 JOIN 与 Flow 订阅 */
    @Query("SELECT * FROM products ORDER BY createdAt DESC")
    suspend fun getAllProductsOnce(): List<ProductEntity>

    @Transaction
    @Query("SELECT * FROM products WHERE id = :id")
    fun getProductById(id: String): Flow<ProductWithLists?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity)

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Delete
    suspend fun deleteProduct(product: ProductEntity)

    /** 仅更新状态（后台每日刷新用），不触碰 updatedAt，避免污染"最近编辑"排序 */
    @Query("UPDATE products SET status = :status, lastActionAt = :lastActionAt WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, lastActionAt: Long?)
}
```

按清单查商品用 SQL JOIN + `@Transaction`（`getProductsByListId`），不要在 Kotlin 层做 N+1 查询。备份恢复需要的批量插入/清空（`insertProducts` / `deleteAllProducts`）也放在 DAO 上。

### 6.3 数据库规范

- 所有查询返回 `Flow<T>`（监听数据变化）或 `suspend fun`（一次性操作）
- 复杂标签筛选在 Kotlin 层做（`Flow.map {}` 二次过滤），不在 SQL 做 JSON 解析
- 不在 UI 层直接操作 DAO，必须通过 Repository
- 数据库升级**必须**新增 `Migration` 对象并加入 `AppDatabase.build()` 的 `addMigrations(...)`；**不使用** `fallbackToDestructiveMigration`。当前 `version = 9`，迁移链 `MIGRATION_2_3` → `3_4` → `4_5` → `5_6` → `6_7` → `7_8` → `8_9` 必须连续（均在 `AppDatabase.kt` 内）
- 每新增一个迁移，同步在 `AppDatabaseMigrationTest` 中补测试（用 `JdbcSupportSQLiteDatabase` 包装 sqlite-jdbc 连接，执行**真实的 Migration 对象**）

---

## 7. 领域模型规范

### 7.1 枚举与数据类

```kotlin
// 领域模型通常是 data class
// Entity ↔ Domain 的映射放在 data/repository/ProductMapper.kt

enum class ProductStatus(
    val id: String,
    val displayName: String,
    /** 对外简化展示的三档文案；StatusChip 用它，筛选面板等仍用 displayName */
    val simpleDisplayName: String,
) {
    CAPTURED("captured", "已记录", "记录中"),
    COOLING("cooling", "冷静中", "等待中"),
    REVIEW_DUE("review_due", "待复盘", "该做决定了"),
    WAITING_PRICE("waiting_price", "等降价", "等待中"),
    WAITING_FESTIVAL("waiting_festival", "等购物节", "等待中"),
    READY_TO_BUY("ready_to_buy", "可购买", "该做决定了"),
    BOUGHT("bought", "已购买", "已购买"),
    ABANDONED("abandoned", "已放弃", "已放弃");

    companion object {
        /** 兼容旧持久化 id（want/pending/purchased）；未知 id 回退 CAPTURED */
        fun fromId(id: String): ProductStatus = fromIdOrNull(id) ?: CAPTURED

        /** 同上，但未知 id 返回 null（"无筛选"等可空语义） */
        fun fromIdOrNull(id: String): ProductStatus? = ...
    }
}

// Product 除 id/title/createdAt/updatedAt 外，其余字段都有默认值
data class Product(
    val id: String,
    val title: String,
    val createdAt: Instant,
    val updatedAt: Instant,
    val reason: String? = null,
    val categoryId: String = ProductCategory.OTHER.id,  // 自定义类型以字符串 id 保留
    val status: ProductStatus = ProductStatus.CAPTURED,
    val priority: Priority = Priority.OPTIONAL,
    val tags: List<String> = emptyList(),
    val currentPrice: Double? = null,
    val targetPrice: Double? = null,
    val platform: String? = null,
    val url: String? = null,
    val festivalId: String? = null,
    val reminderDate: Instant? = null,
    val coolingStartAt: Instant? = null,
    val coolingEndAt: Instant? = null,
    val seriesName: String? = null,
    val listIds: List<String> = emptyList(),
    val note: String? = null,
    val purchasedAt: Instant? = null,
    val purchasedPrice: Double? = null,
    val abandonedReason: String? = null,
) {
    // 派生属性
    val isPriceReached: Boolean
        get() = currentPrice != null && targetPrice != null && currentPrice <= targetPrice
}
```

`Priority` 是枚举（`MUST_BUY`/`OPTIONAL`/`CASUAL`，对应 5/3/1 星），不是 Int；`ProductCategory` 是枚举但 `Product.categoryId` 存 `String`，以便保留用户自定义类型。

### 7.2 模型设计原则

- 领域模型使用 `data class`，不可变（`val`），使用 `copy()` 修改
- `domain/` 层是纯 Kotlin，**不依赖任何 Android SDK**（不 import `android.*`）
- 枚举全部带中文 `displayName`；状态与规则的纯函数放 `domain/model/`，接受 `now: Instant` 与 `festivals: List<ShoppingFestival>` 参数，调用时必须传入**合并后的节日列表**（含自定义节与改过日期的内置节）
- 价格使用 `Double?`，展示时统一用 `core/util/PriceFormatter.kt` 的 `formatPrice()` 格式化为 `"¥XXX"`
- 标签以 `List<String>` 存储，`ProductMapper` 用 kotlinx.serialization 转 JSON 字符串列
- 时间使用 `java.time.Instant`（避免 `java.util.Date`），Room 中以 `Long` (epoch millis) 存储

---

## 8. Compose UI 编码规范

### 8.1 Screen 结构模板

```kotlin
@Composable
fun ListsScreen(
    onListClick: (String) -> Unit,
    onSettingsClick: () -> Unit,
    viewModel: ListsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize().background(AppWarmBg)) {
        // 页面标题栏（displaySmall + AppFg）
        ListContent(
            uiState = uiState,
            onListClick = onListClick,
        )
    }
}

@Composable
private fun ListContent(
    uiState: ListsUiState,
    onListClick: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        items(uiState.lists, key = { it.id }) { list ->
            ListCard(list = list, onClick = { onListClick(list.id) })
        }
    }
}
```

顶层页面的滚动内容要在底部留出 `Dimens.BottomDockClearance`，保证最后一项能完整滚出悬浮 dock 的遮挡区。

### 8.2 Composable 编写原则

- 每个 `@Composable` 函数 ≤ 150 行
- Screen 只做状态收集和参数分发，Content 函数负责布局
- 条件渲染统一使用 `when` 或 `if-else`，不用嵌套三目
- 状态标签统一使用 `StatusChip` 组件
- 可选 pill 统一使用 `core/design/SelectablePill`，不要新写 FilterChip / TagChip
- 卡片外壳统一用 `Modifier.cardChrome()`；底部弹窗统一用 `AppBottomSheet`，不要手写 `ModalBottomSheet` 的 chrome
- 空状态、加载态用统一组件（`EmptyState` / `Skeletons` / `Placeholder`）
- 卡片、胶囊等主要可点击元素用 `pressableClickable`（列表项传 `haptic = false`）

### 8.3 样式规范

```kotlin
// 颜色：全部通过 App* 令牌获取，不硬编码
color = AppAccent

// Modifier 链：fillMaxWidth 在前，padding 在后
Modifier
    .fillMaxWidth()
    .padding(horizontal = 20.dp)

// 布局尺寸：使用 core/design/Dimens.kt 的令牌
padding(Dimens.CardPadding)
Modifier.size(Dimens.TopActionSize)

// 圆角：使用 core/theme/Shape.kt 的令牌（CardCorner / SheetCorner / PillCorner /
// SmallPillCorner / IconTileCorner / DockCorner），不要在业务文件里定义圆角别名或硬编码数值
Modifier.cardChrome()
```

### 8.4 M3 主题槽位映射

设计系统为**陶土暖色系（自然主义）**，`AppTheme`（`core/theme/Theme.kt`）负责把 M3 槽位映射到 `AppColors` 令牌。业务代码只读 `App*` 令牌，不直接读 M3 的 `surface*`：

| M3 槽位 | 映射为 |
|---|---|
| `Shapes.extraSmall / small / medium / large / extraLarge` | `AppShapes`：8 / 12 / 18 / 20 / 24 dp |
| `ColorScheme.background` / `surface` / `surfaceVariant` | `AppWarmBg` / `AppCardBg` / `AppSubtleBg` |
| `ColorScheme.surfaceContainerLow/High/Highest` | 暖白/暖灰层级，供 M3 组件自身（`AlertDialog`、`DatePicker`）取容器色 |
| `ColorScheme.primary` / `onPrimary` | `AppFg`（主文字色，M3 组件的主色槽用文字色） |
| `ColorScheme.tertiary` / `tertiaryContainer` | `AppAccent`（浅色 `0xFFC65F3A` / 深色 `0xFFE08F72`）及其 12%（浅）/28%（深）透明容器 |
| `ColorScheme.outline` | `AppBorder` |
| `ColorScheme.error` | `AppAccentStrong`（`destructive`） |
| `Typography` | `AppTypography`：`displaySmall` 22sp（页面标题）、`headlineMedium` 20sp Medium（区块标题）、`titleLarge` 17sp Medium、`bodyLarge` 17sp、`bodyMedium` 15sp |
| FAB | `CircleShape` + `AppFg` 容器 / `AppCardBg` 内容色，44dp，elevation 0 |
| 底部导航 dock | 悬浮 `Surface(shape = RoundedCornerShape(DockCorner), color = AppCardBg, border = 1.dp AppBorder)`，无背板、无毛玻璃；选中态为图标回弹缩放 + 着色，**无选中指示条** |

状态色不做深浅两套映射：`StatusChip` 按"是否需要关注"使用 `AppAccentStrong` / `AppFgMuted` 两种呈现（`StatusColors.kt` 与 `ProductStatus.color` 已删除，不要再引入第二套状态色）。

---

## 9. 错误处理规范

### 9.1 基本原则

- `domain/` 与 `data/` 层不吞异常：Repository 直接抛出（或让底层异常透出），**不做**统一包裹
- 失败在离用户最近的边界处理：ViewModel 用 `runCatching` / `try-catch` 兜底，把结果转成 UiState 字段或一次性提示事件（`MutableSharedFlow<String>` + Snackbar）
- 可恢复的业务校验失败用专用异常表达，如备份的 `BackupFormatException`（`data/backup/`）
- 所有面向用户的错误消息使用中文

参考实现：`SettingsViewModel` 的备份导出/恢复（`runCatching { backupManager... }` + `_events` 一次性提示）。

> 注意：项目**没有** `core/util/Result.kt` 之类的自定义 `Result` 密封类，不要引入；需要"成功/失败"二元语义时用 Kotlin 标准库的 `Result<T>`（`runCatching`）或自定义异常。

---

## 10. 测试规范

### 10.1 测试目录结构

```text
app/src/test/java/com/buylater/         # 单元测试（JUnit 4，241 用例）
├── core/notification/
│   └── ReminderRulesTest.kt
├── data/
│   ├── backup/BackupSerializerTest.kt
│   ├── local/
│   │   ├── AppDatabaseMigrationTest.kt
│   │   ├── JdbcSupportSQLiteDatabase.kt      # 测试基建：把 sqlite-jdbc 连接包装成 SupportSQLiteDatabase
│   │   └── SearchHistoryTest.kt
│   └── repository/
│       ├── ProductMapperTest.kt / ShoppingListRepositoryTest.kt / FestivalRepositoryTest.kt
├── domain/
│   ├── model/                                # 规则纯函数：ProductStatusRules / DecisionPartition /
│   │                                         # ProductActions / ShoppingFestival / Priority ...
│   └── usecase/ExecuteProductActionUseCaseTest.kt
├── testing/                                  # 测试夹具（复用，勿新建）
│   ├── TestFixtures.kt
│   └── MainDispatcherRule.kt
└── ui/                                       # 各 ViewModel 测试
    ├── add/AddProductViewModelTest.kt
    ├── detail/ProductDetailViewModelTest.kt
    ├── lists/{ListsViewModelTest, ListDetailViewModelTest}.kt
    ├── products/ProductsViewModelTest.kt
    ├── search/SearchViewModelTest.kt
    └── settings/SettingsViewModelTest.kt

app/src/androidTest/java/com/buylater/  # 仪器化测试
├── core/design/DesignComponentsTest.kt       # Compose UI 测试（createComposeRule）
└── data/local/Migration7To8Test.kt
```

### 10.2 测试编写原则

- 领域模型和 UseCase 100% 单元测试覆盖
- 优先复用 `testing/TestFixtures.kt`（`product(...)` / `productEntity(...)` / `shoppingList(...)` / `festival(...)`，默认值齐全）与 `testing/MainDispatcherRule`，**不要新建测试夹具**
- ViewModel：MockK mock Repository → 创建 ViewModel → `advanceUntilIdle()` 后断言 `uiState`；Flow 用 `Turbine` 测试
- 数据库迁移用 `sqlite-jdbc`（`JdbcSupportSQLiteDatabase` 把 JDBC 连接包装成 `SupportSQLiteDatabase`）执行**真实的 Migration 对象**（如 `MIGRATION_7_8`），不要用 `Room.inMemoryDatabaseBuilder` 代替
- Compose UI 测试放 `androidTest`，用 `createComposeRule()` + `onNodeWithText()` 测试核心交互（组件不依赖 Hilt / ViewModel 时可直接 `setContent`）

### 10.3 测试命名

```kotlin
// 方法名用反引号包围的中文行为描述（现有测试统一如此，不要用 should_xx_when_xx 的英文式）
@Test
fun `状态分组筛选按组内状态过滤`() = runTest { ... }

@Test
fun `价格区间边界值只命中一个区间`() = runTest { ... }
```

测试类名统一为 `{被测对象}Test`（`ProductsViewModelTest` / `ProductStatusRulesTest` / `AppDatabaseMigrationTest`）。

---

## 11. Git 提交规范

### 11.1 提交消息格式

```text
<type>(<scope>): <简短描述>

<详细说明（可选）>
```

### 11.2 Type 类型

| Type | 用途 |
|---|---|
| `feat` | 新功能 |
| `fix` | Bug 修复 |
| `refactor` | 重构（不改变功能） |
| `style` | 代码格式（空格、缩进等） |
| `docs` | 文档变更 |
| `test` | 新增/修改测试 |
| `chore` | 构建/依赖/工具变更 |
| `perf` | 性能优化 |

### 11.3 示例

```text
feat(product): 实现商品添加 BottomSheet + Room 存储

fix(notification): 修复冷静期提醒到期不触发的问题

refactor(database): 将标签从关联表改为 JSON 字段存储
```

---

## 12. 文档与注释规范

### 12.1 注释原则

- 代码使用中文注释
- 注释写"为什么这样做"而非"做了什么"
- 公共 API（repository 接口、领域模型、DAO）写 KDoc 文档注释（单行即可，需要时用多行块）
- 不写冗余注释（`// 设置名称` 在 `name = xxx` 前面不写）

### 12.2 文档注释示例

```kotlin
/**
 * 商品状态。表现层颜色不进 domain；UI 的状态展示见 core/design/StatusChip。
 */
enum class ProductStatus(
    val id: String,
    val displayName: String,
    /** 对外简化展示的三档文案（记录中 / 等待中 / 该做决定了，外加终态）；StatusChip 用它，筛选面板等仍用 displayName */
    val simpleDisplayName: String,
) { ... }

/**
 * 将两个 Instant 之间的剩余时间折算为天数与小时。
 *
 * 返回 null 表示未设置冷静期；[CoolingRemaining.expired] 为 true 时天/小时均为 0。
 */
fun calculateCooling(startAt: Instant?, endAt: Instant?): CoolingRemaining? { ... }
```

---
