# BuyLater 编码规范

**项目**：BuyLater  
**技术栈**：Android 原生 (Kotlin + Jetpack Compose) + Room + Hilt + Navigation Compose  
**文档版本**：V2.0  
**生效日期**：2026-06-13

---

## 1. 技术栈版本

| 组件 | 选型 | 最低版本 |
|---|---|---|
| 语言 | Kotlin | 2.0+ |
| 框架 | Android SDK + Jetpack Compose | Compose BOM 2024+ |
| 状态管理 | ViewModel + StateFlow | lifecycle-viewmodel-compose 2.8+ |
| 数据库 | Room + KSP | room 2.6+ |
| 导航 | Navigation Compose | navigation-compose 2.8+ |
| 依赖注入 | Hilt | hilt 2.50+ |
| 图片加载 | Coil Compose | coil-compose 2.6+ |
| 本地通知 | NotificationCompat + WorkManager | — |
| 序列化 | kotlinx.serialization | 1.6+ |
| 最低 SDK | Android 8.0 (API 26) | — |
| 测试 | JUnit + MockK + Compose Testing | — |

---

## 2. 项目目录结构

```text
app/src/main/java/com/buylater/
│
├── BuyLaterApplication.kt          // @HiltAndroidApp
├── MainActivity.kt                 // setContent { BuyLaterTheme { NavHost } }
│
├── core/
│   ├── theme/
│   │   ├── Theme.kt                // BuyLaterTheme
│   │   ├── Color.kt                // 状态色、语义色
│   │   ├── Type.kt                 // 字体定义
│   │   └── Shape.kt                // 圆角体系
│   ├── design/                     // Apple 风格组件库
│   │   ├── StatusChip.kt
│   │   ├── AppTag.kt
│   │   ├── FilterChipRow.kt
│   │   ├── StatGrid.kt
│   │   ├── FestivalCard.kt
│   │   ├── ProductRow.kt
│   │   ├── BottomSheet.kt
│   │   ├── BudgetBar.kt
│   │   ├── EmptyState.kt
│   │   └── SearchBar.kt
│   └── util/
│       ├── PriceFormatter.kt
│       ├── DateFormatter.kt
│       └── CoolingCalculator.kt
│
├── data/
│   ├── local/
│   │   ├── entity/
│   │   │   ├── ProductEntity.kt
│   │   │   └── BudgetEntity.kt
│   │   ├── dao/
│   │   │   ├── ProductDao.kt
│   │   │   └── BudgetDao.kt
│   │   ├── converter/
│   │   │   └── Converters.kt       // List<String> ↔ JSON
│   │   └── AppDatabase.kt
│   ├── repository/
│   │   ├── ProductRepository.kt
│   │   ├── ProductRepositoryImpl.kt
│   │   ├── BudgetRepository.kt
│   │   └── BudgetRepositoryImpl.kt
│   └── di/
│       └── DataModule.kt
│
├── domain/
│   ├── model/
│   │   ├── Product.kt
│   │   ├── ProductStatus.kt
│   │   ├── ProductCategory.kt
│   │   ├── ShoppingFestival.kt
│   │   └── Budget.kt
│   └── usecase/
│       └── FestivalStatsUseCase.kt
│
├── ui/
│   ├── home/
│   │   ├── HomeScreen.kt
│   │   ├── HomeViewModel.kt
│   │   └── components/
│   │       ├── StatusSummaryGrid.kt
│   │       ├── UpcomingFestivalSection.kt
│   │       └── RecentItemsSection.kt
│   ├── wishlist/
│   │   ├── WishlistScreen.kt
│   │   ├── WishlistViewModel.kt
│   │   └── components/
│   │       ├── FilterSection.kt
│   │       └── SortMenu.kt
│   ├── festival/
│   │   ├── FestivalPlanScreen.kt
│   │   ├── FestivalPlanViewModel.kt
│   │   └── components/
│   │       ├── ViewToggleTabs.kt
│   │       └── FestivalGroupCard.kt
│   ├── detail/
│   │   ├── ProductDetailScreen.kt
│   │   ├── ProductDetailViewModel.kt
│   │   └── components/
│   │       ├── DetailHero.kt
│   │       ├── DetailSection.kt
│   │       ├── CoolingBadge.kt
│   │       └── EditSheet.kt
│   ├── add/
│   │   ├── AddProductSheet.kt
│   │   └── AddProductViewModel.kt
│   └── shared/
│       └── navigation/
│           ├── Screen.kt
│           └── MainScaffold.kt
│
└── di/
    └── ViewModelModule.kt
```

---

## 3. 命名规范

### 3.1 文件命名

| 类型 | 规则 | 示例 |
|---|---|---|
| Screen 文件 | `{Feature}Screen.kt` | `HomeScreen.kt` |
| ViewModel 文件 | `{Feature}ViewModel.kt` | `HomeViewModel.kt` |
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
| 枚举 | PascalCase，常量 UPPER_SNAKE_CASE | `ProductStatus.WANT_TO_BUY` |
| 变量/参数/方法 | camelCase | `currentPrice`，`onSave()` |
| 常量（顶层/伴生对象） | UPPER_SNAKE_CASE | `DEFAULT_COOLING_DAYS` |
| 私有成员 | 无前缀，与公有区分靠可见性修饰符 | `private val _state`（ViewModel 内部） |
| 文件命名 | PascalCase | `ProductDetailScreen.kt` |
| Composable 函数 | PascalCase，名词优先 | `@Composable fun ProductRow(...)` |

### 3.3 Composable 命名

```kotlin
// Screen：{Feature}Screen，使用 Screen 后缀以区别于普通 Composable
@Composable
fun HomeScreen(viewModel: HomeViewModel = hiltViewModel()) { ... }

// 可复用组件：描述性名称
@Composable
fun ProductRow(product: Product, onClick: () -> Unit) { ... }

// 私有子组件：无特殊前缀
@Composable
private fun PriceSection(currentPrice: Double?, targetPrice: Double?) { ... }
```

---

## 4. 代码格式

遵循 Kotlin 官方代码风格。

### 4.1 ktlint / .editorconfig

```kotlin
// 缩进：4 空格
// 行宽：120 字符
// 尾随逗号：启用
// import：不使用通配符
```

```properties
# .editorconfig
[*.kt]
indent_size = 4
max_line_length = 120
ij_kotlin_allow_trailing_comma = true
ij_kotlin_allow_trailing_comma_on_call_site = true
```

### 4.2 Composable 结构

```kotlin
// 正确：参数集中，Modifier 排第一位，语义分组
@Composable
fun ProductRow(
    modifier: Modifier = Modifier,
    product: Product,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CategoryIcon(category = product.category)
        ProductInfo(name = product.name, status = product.status)
        PriceDisplay(current = product.currentPrice, target = product.targetPrice)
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
// 使用 sealed class 定义 UI 状态
data class WishlistUiState(
    val products: List<Product> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val searchQuery: String = "",
    val activeStatusFilter: ProductStatus? = null,
    val activeCategoryFilter: ProductCategory? = null,
    val activeFestivalFilter: String? = null,
    val sortOption: SortOption = SortOption.NEWEST,
)

@HiltViewModel
class WishlistViewModel @Inject constructor(
    private val productRepository: ProductRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(WishlistUiState())
    val uiState: StateFlow<WishlistUiState> = _uiState.asStateFlow()

    fun onSearch(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onStatusFilter(status: ProductStatus?) {
        _uiState.update { it.copy(activeStatusFilter = status) }
    }
}
```

### 5.2 Compose 收集 StateFlow

```kotlin
@Composable
fun WishlistScreen(viewModel: WishlistViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    WishlistContent(
        products = uiState.products,
        onSearch = viewModel::onSearch,
        onStatusFilter = viewModel::onStatusFilter,
    )
}
```

### 5.3 不允许的操作

- 不在 Composable 中执行副作用（网络请求、数据库写入）
- 不在 ViewModel 中持有 Context 或 View 引用
- ViewModel 不暴露可变对象（始终通过 `update {}` 返回新状态）

---

## 6. Room 数据库规范

### 6.1 Entity 定义

```kotlin
// ProductEntity.kt
@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,          // UUID
    val name: String,                    // 商品名称
    val category: String,                // 类型 ID
    val status: String,                  // 状态 ID，默认 "want"
    val currentPrice: Double?,           // 当前价格
    val targetPrice: Double?,            // 目标价格
    val tags: String?,                   // JSON Array
    val festivalTags: String?,           // JSON Array
    val targetDate: Long?,               // epoch millis
    val releaseDate: Long?,
    val coolingDays: Int?,
    val coolingStart: Long?,
    val series: String?,
    val note: String?,
    val imagePath: String?,
    val link: String?,
    val priority: Int,                   // 1-5，默认 3
    val actualPrice: Double?,
    val purchasedAt: Long?,
    val createdAt: Long,
    val updatedAt: Long,
)
```

### 6.2 DAO 规范

```kotlin
@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY createdAt DESC")
    fun getAllProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :id")
    fun getProductById(id: String): Flow<ProductEntity?>

    @Query("SELECT * FROM products WHERE name LIKE '%' || :query || '%'")
    fun searchProducts(query: String): Flow<List<ProductEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity)

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Delete
    suspend fun deleteProduct(product: ProductEntity)
}
```

### 6.3 数据库规范

- 所有查询返回 `Flow<T>`（监听数据变化）或 `suspend fun`（一次性操作）
- 复杂标签筛选在 Kotlin 层做（`Flow.map {}` 二次过滤），不在 SQL 做 JSON 解析
- 不在 UI 层直接操作 DAO，必须通过 Repository
- 数据库升级使用 `Migration` + `fallbackToDestructiveMigration`（V1 开发阶段）

---

## 7. 领域模型规范

### 7.1 枚举与数据类

```kotlin
// 领域模型通常是 data class
// Entity ↔ Domain 的映射放在 Repository 层或 Mapper 中

enum class ProductStatus(val id: String, val displayName: String) {
    WANT_TO_BUY("want", "想买"),
    COOLING("cooling", "冷静中"),
    WAIT_FOR_DEAL("wait-price", "等降价"),
    WAIT_FESTIVAL("wait-festival", "等购物节"),
    MUST_BUY("must-buy", "必买"),
    OPTIONAL("maybe", "可买可不买"),
    PURCHASED("purchased", "已购买"),
    ABANDONED("abandoned", "已放弃");

    companion object {
        fun fromId(id: String) = entries.find { it.id == id } ?: WANT_TO_BUY
    }
}

data class Product(
    val id: String,
    val name: String,
    val category: ProductCategory,
    val status: ProductStatus,
    val currentPrice: Double?,
    val targetPrice: Double?,
    val tags: List<String>,
    val festivalTags: List<String>,
    val targetDate: Instant?,
    val releaseDate: Instant?,
    val coolingDays: Int?,
    val coolingStart: Instant?,
    val series: String?,
    val note: String?,
    val imagePath: String?,
    val link: String?,
    val priority: Int,
    val actualPrice: Double?,
    val purchasedAt: Instant?,
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    // 派生属性
    val isPriceReached: Boolean
        get() = currentPrice != null && targetPrice != null && currentPrice <= targetPrice
}
```

### 7.2 模型设计原则

- 领域模型使用 `data class`，不可变（`val`），使用 `copy()` 修改
- 枚举全部使用中文 `displayName` 标注
- 价格使用 `Double?`，展示时统一格式化为 `"¥XXX"`
- 标签以 `List<String>` 存储，数据库层通过 `Converters` 以 JSON 序列化
- 时间使用 `java.time.Instant`（避免 `java.util.Date`），Room 中以 `Long` (epoch millis) 存储

---

## 8. Compose UI 编码规范

### 8.1 Screen 结构模板

```kotlin
@Composable
fun HomeScreen(viewModel: HomeViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    HomeContent(
        statusCounts = uiState.statusCounts,
        upcomingFestivals = uiState.upcomingFestivals,
        recentProducts = uiState.recentProducts,
        onStatusClick = viewModel::onStatusClick,
        onFestivalClick = viewModel::onFestivalClick,
        onProductClick = viewModel::onProductClick,
    )
}

@Composable
private fun HomeContent(
    statusCounts: Map<ProductStatus, Int>,
    upcomingFestivals: List<FestivalSummary>,
    recentProducts: List<Product>,
    onStatusClick: (ProductStatus) -> Unit,
    onFestivalClick: (String) -> Unit,
    onProductClick: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { StatusSummaryGrid(statusCounts, onStatusClick) }
        item { UpcomingFestivalSection(upcomingFestivals, onFestivalClick) }
        item { RecentItemsSection(recentProducts, onProductClick) }
    }
}
```

### 8.2 Composable 编写原则

- 每个 `@Composable` 函数 ≤ 150 行
- Screen 只做状态收集和参数分发，Content 函数负责布局
- 条件渲染统一使用 `when` 或 `if-else`，不用嵌套三目
- 价格展示统一使用 `PriceDisplay` 组件
- 状态标签统一使用 `StatusChip` 组件
- 空状态、加载态、错误态都有对应的统一组件

### 8.3 样式规范

```kotlin
// 颜色：全部通过 BuyLaterTheme 获取，不硬编码
color = BuyLaterTheme.colors.accent

// Modifier 链：fillMaxWidth 在前，padding 在后
Modifier
    .fillMaxWidth()
    .padding(horizontal = 16.dp)

// 间距：使用 AppDimens 对象
Arrangement.spacedBy(AppDimens.space2)
```

### 8.4 Apple 风格组件覆盖规则

由于选用 Apple 设计风格，以下 M3 默认值需要在 Theme.kt 中覆盖：

| M3 默认 | 覆盖为 Apple 风格 |
|---|---|
| `Shapes.small` (4.dp) | `AppShapes.sm` (8.dp) |
| `Shapes.medium` (12.dp) | `AppShapes.md` (12.dp) |
| `Shapes.large` (16.dp) | `AppShapes.lg` (18.dp) |
| `ColorScheme.primary` | `BuyLaterAccent` (#0071E3) |
| `Typography.titleLarge` | 22sp, SemiBold, letterSpacing -0.3 |
| `FloatingActionButton` 形状 | `AppShapes.sm` (8dp 圆角方形) vs 默认圆形 |
| `BottomNavigation` 背景 | `BuyLaterBg` (#FFFFFF) + top border |

---

## 9. 错误处理规范

### 9.1 基本原则

- 数据库操作不抛异常给 UI 层，由 Repository 捕获并转为 `Result<T>` 类型
- UI 层只处理两类状态：成功（展示数据）和失败（展示错误提示 + 重试按钮）
- 所有错误消息使用中文

### 9.2 Result 类型

```kotlin
// core/util/Result.kt
sealed class Result<out T> {
    data class Success<T>(val data: T) : Result<T>()
    data class Error(val message: String) : Result<Nothing>()
}
```

---

## 10. 测试规范

### 10.1 测试目录结构

```text
app/src/test/java/com/buylater/         # 单元测试（JUnit）
├── data/
│   ├── dao/
│   │   └── ProductDaoTest.kt
│   └── repository/
│       └── ProductRepositoryImplTest.kt
├── domain/
│   └── usecase/
│       └── FestivalStatsUseCaseTest.kt
└── ui/
    └── home/
        └── HomeViewModelTest.kt

app/src/androidTest/java/com/buylater/  # 仪器化测试
├── data/
│   └── local/
│       └── AppDatabaseTest.kt
└── ui/
    └── AddProductTest.kt
```

### 10.2 测试编写原则

- 领域模型和 UseCase 100% 单元测试覆盖
- DAO 使用 Room 内存数据库测试（`Room.inMemoryDatabaseBuilder`）
- ViewModel 使用 `kotlinx.coroutines.test` + `Turbine` 测试 StateFlow
- Compose UI 使用 `createComposeRule()` + `onNodeWithText()` 测试核心交互
- 仪器化测试覆盖完整用户流程（添加商品 → 清单显示）

### 10.3 测试命名

```kotlin
// 方法名：should_{期望行为}_when_{条件}
@Test
fun `should return products filtered by status when status filter is set`() { ... }

// 使用 backtick 包围中文描述
@Test
fun `添加商品后 列表应自动刷新显示新商品`() { ... }
```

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
- 公共 API（repository 接口、领域模型）写单行文档注释
- 不写冗余注释（`// 设置名称` 在 `name = xxx` 前面不写）

### 12.2 文档注释示例

```kotlin
/**
 * 商品状态枚举，每个商品有且仅有一个主状态。
 *
 * [PURCHASED] 和 [ABANDONED] 为终态。
 */
enum class ProductStatus(val id: String, val displayName: String) { ... }

/**
 * 将商品原始文本解析为结构化数据。
 *
 * 提取规则：第一行为商品名，包含 ¥ 的为价格，包含"双11/618"的为购物节标记。
 */
fun parseProductFromText(text: String): Product { ... }
```

---
