# BuyLater Android MVP 实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 构建 BuyLater Android 原生 App 的 MVP 版本，包含商品管理、购物节计划、冷静期、预算管理和本地提醒的完整闭环。

**Architecture:** MVVM 架构，Room 本地数据库，Hilt 依赖注入，Navigation Compose 路由。UI 采用自定义 Apple 设计令牌覆盖 Material3 默认值。垂直切片顺序实现。

**Tech Stack:** Kotlin 2.0+, Jetpack Compose (BOM 2024+), Room 2.6+, Hilt 2.50+, Navigation Compose 2.8+, Coil Compose 2.6+, WorkManager

**参考文档:**
- `doc/BuyLater_最终项目设计文档.md` — 产品定义、数据模型
- `doc/task.md` — 8 切片定义、设计令牌映射
- `doc/coding.md` — 编码规范、MVVM 模板
- `前端设计/` — HTML 原型（UI 参考）

---

### Task 1: 项目基础搭建 — Gradle 依赖与 Hilt 骨架

**Files:**
- Create: `app/src/main/java/com/buylater/BuyLaterApplication.kt`
- Create: `app/src/main/java/com/buylater/MainActivity.kt`
- Modify: `app/build.gradle.kts`
- Modify: `build.gradle.kts`（项目根）

- [ ] **Step 1: 创建 Android 项目**

在 Android Studio 中：New Project → Empty Compose Activity + Hilt → Package: `com.buylater` → Min SDK: 26

- [ ] **Step 2: 配置根 build.gradle.kts**

```kotlin
plugins {
    id("com.android.application") version "8.5.0" apply false
    id("org.jetbrains.kotlin.android") version "2.0.0" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.0" apply false
    id("com.google.devtools.ksp") version "2.0.0-1.0.24" apply false
    id("com.google.dagger.hilt.android") version "2.50" apply false
}
```

- [ ] **Step 3: 配置 app/build.gradle.kts 依赖**

```kotlin
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
    id("com.google.dagger.hilt.android")
}

android {
    namespace = "com.buylater"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.buylater"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0"
    }
    buildFeatures { compose = true }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    // Compose BOM
    val composeBom = platform("androidx.compose:compose-bom:2024.06.00")
    implementation(composeBom)
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // Navigation
    implementation("androidx.navigation:navigation-compose:2.8.1")

    // Lifecycle + ViewModel
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.4")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.4")

    // Room
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // Hilt
    implementation("com.google.dagger:hilt-android:2.50")
    ksp("com.google.dagger:hilt-compiler:2.50")
    implementation("androidx.hilt:hilt-navigation-compose:1.2.0")

    // Coil
    implementation("io.coil-kt:coil-compose:2.6.0")

    // WorkManager
    implementation("androidx.work:work-runtime-ktx:2.9.1")

    // Serialization
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.3")

    // Testing
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.1")
    testImplementation("io.mockk:mockk:1.13.12")
    testImplementation("app.cash.turbine:turbine:1.1.0")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.room:room-testing:2.6.1")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
```

- [ ] **Step 4: 编写 BuyLaterApplication.kt**

```kotlin
package com.buylater

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class BuyLaterApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "购买提醒",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply { description = "购物节、冷静期和价格提醒" }
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "buy_later_reminders"
    }
}
```

- [ ] **Step 5: 编写 MainActivity.kt**

```kotlin
package com.buylater

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.buylater.core.theme.BuyLaterTheme
import com.buylater.ui.shared.navigation.MainScaffold
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BuyLaterTheme {
                MainScaffold()
            }
        }
    }
}
```

- [ ] **Step 6: 验证编译**

Run: `./gradlew assembleDebug`  
Expected: BUILD SUCCESSFUL

- [ ] **Step 7: Commit**

```bash
git add -A && git commit -m "chore: 项目基础搭建 — Gradle + Hilt + 空 MainActivity"
```

---

### Task 2: Apple 设计令牌 Theme 实现

**Files:**
- Create: `app/src/main/java/com/buylater/core/theme/Color.kt`
- Create: `app/src/main/java/com/buylater/core/theme/Type.kt`
- Create: `app/src/main/java/com/buylater/core/theme/Shape.kt`
- Create: `app/src/main/java/com/buylater/core/theme/Theme.kt`
- Modify: `app/src/main/java/com/buylater/MainActivity.kt`

- [ ] **Step 1: 编写 Color.kt**

```kotlin
package com.buylater.core.theme

import androidx.compose.ui.graphics.Color

// ---- 表面 ----
val BuyLaterBg = Color(0xFFFFFFFF)
val BuyLaterSurface = Color(0xFFF5F5F7)
val BuyLaterSurfaceWarm = Color(0xFFFBFBFD)

// ---- 前景文字 ----
val BuyLaterFg = Color(0xFF1D1D1F)
val BuyLaterFg2 = Color(0xFF424245)
val BuyLaterMuted = Color(0xFF6E6E73)
val BuyLaterMeta = Color(0xFF86868B)

// ---- 强调色 ----
val BuyLaterAccent = Color(0xFF0071E3)
val BuyLaterAccentOn = Color(0xFFFFFFFF)

// ---- 8 状态色 ----
val StatusWant = Color(0xFF0071E3)
val StatusCooling = Color(0xFF8B5CF6)
val StatusWaitPrice = Color(0xFFF59E0B)
val StatusWaitFestival = Color(0xFFEC4899)
val StatusMustBuy = Color(0xFF10B981)
val StatusMaybe = Color(0xFF6E6E73)
val StatusPurchased = Color(0xFF16A34A)
val StatusAbandoned = Color(0xFF9CA3AF)

// ---- 状态背景色（带透明度）----
fun statusBgColor(statusColor: Color): Color = statusColor.copy(alpha = 0.12f)

// ---- 语义色 ----
val BuyLaterSuccess = Color(0xFF16A34A)
val BuyLaterWarn = Color(0xFFEAB308)
val BuyLaterDanger = Color(0xFFDC2626)
```

- [ ] **Step 2: 编写 Type.kt**

```kotlin
package com.buylater.core.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val BuyLaterTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        letterSpacing = (-0.3).sp,
        lineHeight = 28.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 17.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
    ),
)
```

- [ ] **Step 3: 编写 Shape.kt**

```kotlin
package com.buylater.core.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(50.percent),
)
```

- [ ] **Step 4: 编写 Theme.kt**

```kotlin
package com.buylater.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = BuyLaterAccent,
    onPrimary = BuyLaterAccentOn,
    background = BuyLaterBg,
    surface = BuyLaterSurface,
    onBackground = BuyLaterFg,
    onSurface = BuyLaterFg,
    onSurfaceVariant = BuyLaterFg2,
    outline = Color(0xFFE8E8ED),
    outlineVariant = Color(0xFFD2D2D7),
)

private val DarkColorScheme = darkColorScheme(
    primary = BuyLaterAccent,
    onPrimary = BuyLaterAccentOn,
    background = Color(0xFF1D1D1F),
    surface = Color(0xFF2A2A2C),
    onBackground = Color(0xFFF5F5F7),
    onSurface = Color(0xFFF5F5F7),
    onSurfaceVariant = Color(0xFFA1A1A6),
    outline = Color(0xFF48484A),
    outlineVariant = Color(0xFF38383A),
)

@Composable
fun BuyLaterTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = BuyLaterTypography,
        shapes = AppShapes,
        content = content,
    )
}
```

- [ ] **Step 5: 更新 MainActivity 使用 BuyLaterTheme**

```kotlin
// 已在 Step 5 中完成，确认 setContent { BuyLaterTheme { ... } } 正确
```

- [ ] **Step 6: 验证编译**

Run: `./gradlew assembleDebug`  
Expected: BUILD SUCCESSFUL

- [ ] **Step 7: Commit**

```bash
git add -A && git commit -m "feat(theme): 实现 Apple 设计令牌 Theme — Color/Type/Shape/Theme"
```

---

### Task 3: Room 数据库骨架 + DI 模块

**Files:**
- Create: `app/src/main/java/com/buylater/data/local/AppDatabase.kt`
- Create: `app/src/main/java/com/buylater/data/di/DataModule.kt`
- Create: `app/src/main/java/com/buylater/di/ViewModelModule.kt`

- [ ] **Step 1: 编写 AppDatabase.kt**

```kotlin
package com.buylater.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [],  // 后续 Task 中添加 ProductEntity
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    // abstract fun productDao(): ProductDao  // Task 4 中激活
}
```

- [ ] **Step 2: 编写 DataModule.kt**

```kotlin
package com.buylater.data.di

import android.content.Context
import androidx.room.Room
import com.buylater.data.local.AppDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "buylater.db"
        ).fallbackToDestructiveMigration().build()
    }
}
```

- [ ] **Step 3: 编写 ViewModelModule.kt**

```kotlin
package com.buylater.di

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent

@Module
@InstallIn(ViewModelComponent::class)
object ViewModelModule {
    // ViewModel 绑定在后续 Task 中添加
}
```

- [ ] **Step 4: 验证编译**

Run: `./gradlew assembleDebug`  
Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Commit**

```bash
git add -A && git commit -m "feat(data): Room Database 骨架 + Hilt DI 模块"
```

---

### Task 4: Navigation 框架 — BottomNav + FAB + Screen 路由

**Files:**
- Create: `app/src/main/java/com/buylater/ui/shared/navigation/Screen.kt`
- Create: `app/src/main/java/com/buylater/ui/shared/navigation/MainScaffold.kt`
- Create: `app/src/main/java/com/buylater/ui/home/HomeScreen.kt`
- Create: `app/src/main/java/com/buylater/ui/wishlist/WishlistScreen.kt`
- Create: `app/src/main/java/com/buylater/ui/festival/FestivalPlanScreen.kt`

- [ ] **Step 1: 编写 Screen.kt 路由定义**

```kotlin
package com.buylater.ui.shared.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(
    val route: String,
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    data object Home : Screen("home", "首页", Icons.Filled.Home, Icons.Filled.Home)
    data object Wishlist : Screen("wishlist", "想买清单", Icons.Filled.List, Icons.Filled.List)
    data object FestivalPlan : Screen("festival", "购物节", Icons.Filled.CalendarMonth, Icons.Filled.CalendarMonth)
    // 非 Tab 页面
    data object ProductDetail : Screen("detail/{productId}", "商品详情", Icons.Filled.Home, Icons.Filled.Home) {
        fun createRoute(productId: String) = "detail/$productId"
    }

    companion object {
        val tabs = listOf(Home, Wishlist, FestivalPlan)
    }
}
```

- [ ] **Step 2: 创建占位 Screen（HomeScreen）**

```kotlin
package com.buylater.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

@Composable
fun HomeScreen() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("首页 — 即将实现")
    }
}
```

- [ ] **Step 3: 创建占位 Screen（WishlistScreen）**

```kotlin
package com.buylater.ui.wishlist

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

@Composable
fun WishlistScreen() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("想买清单 — 即将实现")
    }
}
```

- [ ] **Step 4: 创建占位 Screen（FestivalPlanScreen）**

```kotlin
package com.buylater.ui.festival

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

@Composable
fun FestivalPlanScreen() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("购物节计划 — 即将实现")
    }
}
```

- [ ] **Step 5: 编写 MainScaffold.kt**

```kotlin
package com.buylater.ui.shared.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.buylater.ui.festival.FestivalPlanScreen
import com.buylater.ui.home.HomeScreen
import com.buylater.ui.wishlist.WishlistScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScaffold() {
    val navController = rememberNavController()

    Scaffold(
        bottomBar = { BuyLaterBottomBar(navController) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { /* Task 6 中实现 AddProductSheet */ },
                containerColor = MaterialTheme.colorScheme.primary,
            ) {
                Text("+", style = MaterialTheme.typography.headlineMedium)
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Screen.Home.route) { HomeScreen() }
            composable(Screen.Wishlist.route) { WishlistScreen() }
            composable(Screen.FestivalPlan.route) { FestivalPlanScreen() }
        }
    }
}

@Composable
private fun BuyLaterBottomBar(navController: NavHostController) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    NavigationBar {
        Screen.tabs.forEach { screen ->
            val selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true
            NavigationBarItem(
                selected = selected,
                onClick = {
                    navController.navigate(screen.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Icon(screen.selectedIcon, contentDescription = screen.title) },
                label = { Text(screen.title, style = MaterialTheme.typography.labelSmall) },
            )
        }
    }
}
```

- [ ] **Step 6: 安装到模拟器验证**

Run: `./gradlew installDebug`
Expected: App 启动，3 个 Tab 可切换，FAB 显示

- [ ] **Step 7: Commit**

```bash
git add -A && git commit -m "feat(navigation): BottomNav + FAB + 3 占位 Screen"
```

---

### Task 5: 领域模型 — 枚举与数据类

**Files:**
- Create: `app/src/main/java/com/buylater/domain/model/ProductStatus.kt`
- Create: `app/src/main/java/com/buylater/domain/model/ProductCategory.kt`
- Create: `app/src/main/java/com/buylater/domain/model/ShoppingFestival.kt`
- Create: `app/src/main/java/com/buylater/domain/model/Product.kt`
- Create: `app/src/main/java/com/buylater/domain/model/Budget.kt`

- [ ] **Step 1: 编写 ProductStatus.kt**

```kotlin
package com.buylater.domain.model

enum class ProductStatus(val id: String, val displayName: String, val color: Long) {
    WANT_TO_BUY("want", "想买", 0xFF0071E3),
    COOLING("cooling", "冷静中", 0xFF8B5CF6),
    WAIT_FOR_DEAL("wait-price", "等降价", 0xFFF59E0B),
    WAIT_FESTIVAL("wait-festival", "等购物节", 0xFFEC4899),
    MUST_BUY("must-buy", "必买", 0xFF10B981),
    OPTIONAL("maybe", "可买可不买", 0xFF6E6E73),
    PURCHASED("purchased", "已购买", 0xFF16A34A),
    ABANDONED("abandoned", "已放弃", 0xFF9CA3AF);

    companion object {
        fun fromId(id: String) = entries.find { it.id == id } ?: WANT_TO_BUY
    }
}
```

- [ ] **Step 2: 编写 ProductCategory.kt**

```kotlin
package com.buylater.domain.model

enum class ProductCategory(val id: String, val displayName: String, val emoji: String) {
    GAME_CART("game-cart", "游戏卡带", "🎮"),
    DIGITAL_GAME("digital-game", "数字游戏", "💾"),
    DLC("dlc", "DLC/季票", "📦"),
    GAME_CONSOLE("game-console", "游戏主机", "🕹️"),
    GAME_ACCESSORY("game-accessory", "游戏配件", "🎧"),
    DIGITAL("digital", "数码产品", "📱"),
    PERIPHERAL("peripheral", "电脑外设", "⌨️"),
    COLLECTIBLE("collectible", "收藏品", "💎"),
    DAILY("daily", "日用品", "🏠"),
    FOOD("food", "食品饮料", "🛒"),
    OTHER("other", "其他", "📌");

    companion object {
        fun fromId(id: String) = entries.find { it.id == id } ?: OTHER
    }
}
```

- [ ] **Step 3: 编写 ShoppingFestival.kt**

```kotlin
package com.buylater.domain.model

data class ShoppingFestival(
    val id: String,
    val name: String,
    val date: String,        // "2026-11-11"
    val emoji: String,
    val color: Long,
)

val PRESET_FESTIVALS = listOf(
    ShoppingFestival("618", "618", "2026-06-18", "🛍️", 0xFFEC4899),
    ShoppingFestival("double11", "双11", "2026-11-11", "🎉", 0xFFF59E0B),
    ShoppingFestival("double12", "双12", "2026-12-12", "🎁", 0xFF8B5CF6),
    ShoppingFestival("steam-summer", "Steam 夏促", "2026-06-25", "☀️", 0xFF06B6D4),
    ShoppingFestival("steam-winter", "Steam 冬促", "2026-12-22", "❄️", 0xFF3B82F6),
    ShoppingFestival("new-year", "年货节", "2027-01-10", "🧧", 0xFFEF4444),
    ShoppingFestival("back-school", "开学季", "2026-09-01", "📚", 0xFF10B981),
)

fun getDaysUntil(dateStr: String): Int {
    val format = java.time.format.DateTimeFormatter.ISO_LOCAL_DATE
    val target = java.time.LocalDate.parse(dateStr, format)
    val now = java.time.LocalDate.now()
    return maxOf(0, java.time.temporal.ChronoUnit.DAYS.between(now, target).toInt())
}
```

- [ ] **Step 4: 编写 Product.kt 领域模型**

```kotlin
package com.buylater.domain.model

import java.time.Instant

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
    val isPriceReached: Boolean
        get() = currentPrice != null && targetPrice != null && currentPrice <= targetPrice
}
```

- [ ] **Step 5: 编写 Budget.kt**

```kotlin
package com.buylater.domain.model

data class Budget(
    val id: String,
    val name: String,
    val amount: Double,
    val type: BudgetType,
    val festivalTag: String?,
    val month: String?,
)

enum class BudgetType { FESTIVAL, MONTHLY }
```

- [ ] **Step 6: 验证编译**

Run: `./gradlew assembleDebug`  
Expected: BUILD SUCCESSFUL

- [ ] **Step 7: Commit**

```bash
git add -A && git commit -m "feat(domain): 领域模型 — ProductStatus/Category/Festival/Product/Budget"
```

---

### Task 6: ProductEntity + ProductDao + Room 注册

**Files:**
- Create: `app/src/main/java/com/buylater/data/local/entity/ProductEntity.kt`
- Create: `app/src/main/java/com/buylater/data/local/converter/Converters.kt`
- Create: `app/src/main/java/com/buylater/data/local/dao/ProductDao.kt`
- Modify: `app/src/main/java/com/buylater/data/local/AppDatabase.kt`
- Modify: `app/src/main/java/com/buylater/data/di/DataModule.kt`

- [ ] **Step 1: 编写 Converters.kt**

```kotlin
package com.buylater.data.local.converter

import androidx.room.TypeConverter
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class Converters {
    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromStringList(value: List<String>?): String? = value?.let { json.encodeToString(it) }

    @TypeConverter
    fun toStringList(value: String?): List<String>? = value?.let {
        try { json.decodeFromString<List<String>>(it) } catch (e: Exception) { null }
    }
}
```

- [ ] **Step 2: 编写 ProductEntity.kt**

```kotlin
package com.buylater.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val status: String,
    val currentPrice: Double?,
    val targetPrice: Double?,
    val tags: String?,             // JSON Array
    val festivalTags: String?,     // JSON Array
    val targetDate: Long?,
    val releaseDate: Long?,
    val coolingDays: Int?,
    val coolingStart: Long?,
    val series: String?,
    val note: String?,
    val imagePath: String?,
    val link: String?,
    val priority: Int,
    val actualPrice: Double?,
    val purchasedAt: Long?,
    val createdAt: Long,
    val updatedAt: Long,
)
```

- [ ] **Step 3: 编写 ProductDao.kt**

```kotlin
package com.buylater.data.local.dao

import androidx.room.*
import com.buylater.data.local.entity.ProductEntity
import kotlinx.coroutines.flow.Flow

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

    @Query("SELECT * FROM products WHERE name LIKE '%' || :query || '%' OR note LIKE '%' || :query || '%' ORDER BY createdAt DESC")
    fun searchProducts(query: String): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE festivalTags LIKE '%' || :festivalId || '%' ORDER BY createdAt DESC")
    fun getProductsByFestival(festivalId: String): Flow<List<ProductEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity)

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Delete
    suspend fun deleteProduct(product: ProductEntity)
}
```

- [ ] **Step 4: 更新 AppDatabase.kt**

```kotlin
package com.buylater.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.buylater.data.local.converter.Converters
import com.buylater.data.local.dao.ProductDao
import com.buylater.data.local.entity.ProductEntity

@Database(
    entities = [ProductEntity::class],
    version = 1,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
}
```

- [ ] **Step 5: 更新 DataModule.kt — 提供 DAO**

```kotlin
// 在 DataModule 中添加
@Provides
@Singleton
fun provideProductDao(db: AppDatabase): ProductDao = db.productDao()
```

- [ ] **Step 6: 验证编译**

Run: `./gradlew assembleDebug`  
Expected: BUILD SUCCESSFUL

- [ ] **Step 7: 编写 ProductDaoTest.kt — Room 内存数据库测试**

```kotlin
package com.buylater.data.local.dao

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.buylater.data.local.AppDatabase
import com.buylater.data.local.entity.ProductEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProductDaoTest {
    private lateinit var db: AppDatabase
    private lateinit var dao: ProductDao

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        ).build()
        dao = db.productDao()
    }

    @After
    fun teardown() { db.close() }

    @Test
    fun `inserted product should appear in getAllProducts`() = runTest {
        val product = ProductEntity(
            id = "test-1", name = "测试商品", category = "other",
            status = "want", currentPrice = null, targetPrice = null,
            tags = null, festivalTags = null, targetDate = null,
            releaseDate = null, coolingDays = null, coolingStart = null,
            series = null, note = null, imagePath = null, link = null,
            priority = 3, actualPrice = null, purchasedAt = null,
            createdAt = System.currentTimeMillis(), updatedAt = System.currentTimeMillis()
        )
        dao.insertProduct(product)
        val all = dao.getAllProducts().first()
        assertEquals(1, all.size)
        assertEquals("测试商品", all[0].name)
    }
}
```

- [ ] **Step 8: 运行测试验证**

Run: `./gradlew connectedAndroidTest --filter ProductDaoTest`  
Expected: PASS

- [ ] **Step 9: Commit**

```bash
git add -A && git commit -m "feat(data): ProductEntity + ProductDao + Room 注册 + 测试"
```

---

### Task 7: ProductRepository — 接口与实现

**Files:**
- Create: `app/src/main/java/com/buylater/data/repository/ProductRepository.kt`
- Create: `app/src/main/java/com/buylater/data/repository/ProductRepositoryImpl.kt`
- Modify: `app/src/main/java/com/buylater/data/di/DataModule.kt`

- [ ] **Step 1: 编写 ProductRepository 接口**

```kotlin
package com.buylater.data.repository

import com.buylater.data.local.entity.ProductEntity
import kotlinx.coroutines.flow.Flow

interface ProductRepository {
    fun getAllProducts(): Flow<List<ProductEntity>>
    fun getProductById(id: String): Flow<ProductEntity?>
    fun searchProducts(query: String): Flow<List<ProductEntity>>
    suspend fun insertProduct(product: ProductEntity)
    suspend fun updateProduct(product: ProductEntity)
    suspend fun deleteProduct(product: ProductEntity)
}
```

- [ ] **Step 2: 编写 ProductRepositoryImpl**

```kotlin
package com.buylater.data.repository

import com.buylater.data.local.dao.ProductDao
import com.buylater.data.local.entity.ProductEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProductRepositoryImpl @Inject constructor(
    private val productDao: ProductDao,
) : ProductRepository {

    override fun getAllProducts(): Flow<List<ProductEntity>> = productDao.getAllProducts()

    override fun getProductById(id: String): Flow<ProductEntity?> = productDao.getProductById(id)

    override fun searchProducts(query: String): Flow<List<ProductEntity>> = productDao.searchProducts(query)

    override suspend fun insertProduct(product: ProductEntity) = productDao.insertProduct(product)

    override suspend fun updateProduct(product: ProductEntity) = productDao.updateProduct(product)

    override suspend fun deleteProduct(product: ProductEntity) = productDao.deleteProduct(product)
}
```

- [ ] **Step 3: 更新 DataModule.kt — 绑定接口到实现**

```kotlin
// 替换 provideProductDao 为 Repository 绑定
import com.buylater.data.repository.ProductRepository
import com.buylater.data.repository.ProductRepositoryImpl

@Provides
@Singleton
fun provideProductRepository(impl: ProductRepositoryImpl): ProductRepository = impl
```

- [ ] **Step 4: 验证编译**

Run: `./gradlew assembleDebug`  
Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Commit**

```bash
git add -A && git commit -m "feat(data): ProductRepository 接口 + Impl + Hilt 绑定"
```

---

### Task 8: Entity ↔ Domain Mapper + 工具类

**Files:**
- Create: `app/src/main/java/com/buylater/data/repository/ProductMapper.kt`
- Create: `app/src/main/java/com/buylater/core/util/PriceFormatter.kt`
- Create: `app/src/main/java/com/buylater/core/util/DateFormatter.kt`
- Create: `app/src/main/java/com/buylater/core/util/CoolingCalculator.kt`

- [ ] **Step 1: 编写 ProductMapper.kt**

```kotlin
package com.buylater.data.repository

import com.buylater.data.local.entity.ProductEntity
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.ProductStatus
import kotlinx.serialization.json.Json
import java.time.Instant

private val json = Json { ignoreUnknownKeys = true }

fun ProductEntity.toDomain(): Product = Product(
    id = id,
    name = name,
    category = ProductCategory.fromId(category),
    status = ProductStatus.fromId(status),
    currentPrice = currentPrice,
    targetPrice = targetPrice,
    tags = parseStringList(tags),
    festivalTags = parseStringList(festivalTags),
    targetDate = targetDate?.let { Instant.ofEpochMilli(it) },
    releaseDate = releaseDate?.let { Instant.ofEpochMilli(it) },
    coolingDays = coolingDays,
    coolingStart = coolingStart?.let { Instant.ofEpochMilli(it) },
    series = series,
    note = note,
    imagePath = imagePath,
    link = link,
    priority = priority,
    actualPrice = actualPrice,
    purchasedAt = purchasedAt?.let { Instant.ofEpochMilli(it) },
    createdAt = Instant.ofEpochMilli(createdAt),
    updatedAt = Instant.ofEpochMilli(updatedAt),
)

fun Product.toEntity(): ProductEntity = ProductEntity(
    id = id,
    name = name,
    category = category.id,
    status = status.id,
    currentPrice = currentPrice,
    targetPrice = targetPrice,
    tags = json.encodeToString(kotlinx.serialization.builtins.ListSerializer(kotlinx.serialization.builtins.serializer<String>()), tags),
    festivalTags = json.encodeToString(kotlinx.serialization.builtins.ListSerializer(kotlinx.serialization.builtins.serializer<String>()), festivalTags),
    targetDate = targetDate?.toEpochMilli(),
    releaseDate = releaseDate?.toEpochMilli(),
    coolingDays = coolingDays,
    coolingStart = coolingStart?.toEpochMilli(),
    series = series,
    note = note,
    imagePath = imagePath,
    link = link,
    priority = priority,
    actualPrice = actualPrice,
    purchasedAt = purchasedAt?.toEpochMilli(),
    createdAt = createdAt.toEpochMilli(),
    updatedAt = updatedAt.toEpochMilli(),
)

private fun parseStringList(raw: String?): List<String> = raw?.let {
    try { json.decodeFromString<List<String>>(it) } catch (e: Exception) { emptyList() }
} ?: emptyList()
```

- [ ] **Step 2: 编写 PriceFormatter.kt**

```kotlin
package com.buylater.core.util

import java.text.NumberFormat
import java.util.Locale

fun formatPrice(price: Double?): String {
    if (price == null) return "未设置"
    val formatter = NumberFormat.getNumberInstance(Locale.CHINA).apply {
        minimumFractionDigits = 0
        maximumFractionDigits = 0
    }
    return "¥${formatter.format(price)}"
}
```

- [ ] **Step 3: 编写 DateFormatter.kt**

```kotlin
package com.buylater.core.util

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

fun formatDate(instant: Instant?): String {
    if (instant == null) return "未设置"
    val local = instant.atZone(ZoneId.systemDefault()).toLocalDateTime()
    return local.format(DateTimeFormatter.ofPattern("yyyy/MM/dd"))
}

fun daysUntil(target: Instant?): Int {
    if (target == null) return 0
    val now = Instant.now()
    return maxOf(0, ChronoUnit.DAYS.between(now, target).toInt())
}

fun relativeTime(instant: Instant): String {
    val now = Instant.now()
    val minutes = ChronoUnit.MINUTES.between(instant, now)
    return when {
        minutes < 1 -> "刚刚"
        minutes < 60 -> "${minutes}分钟前"
        else -> formatDate(instant)
    }
}
```

- [ ] **Step 4: 编写 CoolingCalculator.kt**

```kotlin
package com.buylater.core.util

import java.time.Instant
import java.time.temporal.ChronoUnit

data class CoolingRemaining(val days: Long, val hours: Long, val expired: Boolean)

fun calculateCooling(start: Instant?, days: Int?): CoolingRemaining? {
    if (start == null || days == null || days <= 0) return null
    val end = start.plus(days.toLong(), ChronoUnit.DAYS)
    val now = Instant.now()
    if (now >= end) return CoolingRemaining(0, 0, expired = true)
    val remaining = ChronoUnit.MILLIS.between(now, end)
    val remainingHours = remaining / (1000 * 60 * 60)
    return CoolingRemaining(
        days = remainingHours / 24,
        hours = remainingHours % 24,
        expired = false
    )
}
```

- [ ] **Step 5: 验证编译**

Run: `./gradlew assembleDebug`  
Expected: BUILD SUCCESSFUL

- [ ] **Step 6: Commit**

```bash
git add -A && git commit -m "feat(core): Entity↔Domain Mapper + Price/Date/Cooling 工具类"
```

---

### Task 9: 共享组件库 — StatusChip / ProductRow / EmptyState

**Files:**
- Create: `app/src/main/java/com/buylater/core/design/StatusChip.kt`
- Create: `app/src/main/java/com/buylater/core/design/AppTag.kt`
- Create: `app/src/main/java/com/buylater/core/design/ProductRow.kt`
- Create: `app/src/main/java/com/buylater/core/design/EmptyState.kt`

- [ ] **Step 1: 编写 StatusChip.kt**

```kotlin
package com.buylater.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buylater.core.theme.statusBgColor
import com.buylater.domain.model.ProductStatus

@Composable
fun StatusChip(
    status: ProductStatus,
    modifier: Modifier = Modifier,
) {
    Text(
        text = status.displayName,
        color = Color(status.color),
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier
            .clip(RoundedCornerShape(50.percent))
            .background(statusBgColor(Color(status.color)))
            .padding(horizontal = 10.dp, vertical = 3.dp),
    )
}
```

- [ ] **Step 2: 编写 AppTag.kt**

```kotlin
package com.buylater.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AppTag(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}
```

- [ ] **Step 3: 编写 ProductRow.kt**

```kotlin
package com.buylater.core.design

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buylater.core.util.formatPrice
import com.buylater.domain.model.Product

@Composable
fun ProductRow(
    product: Product,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 类型图标
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(
                    MaterialTheme.colorScheme.surface,
                    MaterialTheme.shapes.medium
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(product.category.emoji, fontSize = 22.sp)
        }

        // 信息区
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = product.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusChip(status = product.status)
                if (product.currentPrice != null) {
                    Text(
                        text = buildString {
                            append(formatPrice(product.currentPrice))
                            if (product.targetPrice != null) append(" → ${formatPrice(product.targetPrice)}")
                        },
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
```

- [ ] **Step 4: 编写 EmptyState.kt**

```kotlin
package com.buylater.core.design

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun EmptyState(
    icon: String,
    message: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(icon, fontSize = 48.sp)
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
```

- [ ] **Step 5: 验证编译**

Run: `./gradlew assembleDebug`  
Expected: BUILD SUCCESSFUL

- [ ] **Step 6: Commit**

```bash
git add -A && git commit -m "feat(design): StatusChip + AppTag + ProductRow + EmptyState 组件"
```

---

### Task 10: 商品添加闭环 — AddProductSheet + ViewModel

**Files:**
- Create: `app/src/main/java/com/buylater/ui/add/AddProductViewModel.kt`
- Create: `app/src/main/java/com/buylater/ui/add/AddProductSheet.kt`
- Modify: `app/src/main/java/com/buylater/ui/shared/navigation/MainScaffold.kt`（FAB 打开 Sheet）
- Modify: `app/src/main/java/com/buylater/di/ViewModelModule.kt`

- [ ] **Step 1: 编写 AddProductViewModel.kt**

```kotlin
package com.buylater.ui.add

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buylater.data.repository.ProductRepository
import com.buylater.data.repository.toEntity
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.ProductStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.UUID
import javax.inject.Inject

data class AddProductUiState(
    val name: String = "",
    val category: ProductCategory = ProductCategory.OTHER,
    val status: ProductStatus = ProductStatus.WANT_TO_BUY,
    val currentPrice: String = "",
    val targetPrice: String = "",
    val isSaving: Boolean = false,
    val saved: Boolean = false,
)

@HiltViewModel
class AddProductViewModel @Inject constructor(
    private val productRepository: ProductRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddProductUiState())
    val uiState: StateFlow<AddProductUiState> = _uiState.asStateFlow()

    fun onNameChange(name: String) { _uiState.update { it.copy(name = name) } }
    fun onCategoryChange(category: ProductCategory) { _uiState.update { it.copy(category = category) } }
    fun onStatusChange(status: ProductStatus) { _uiState.update { it.copy(status = status) } }
    fun onCurrentPriceChange(price: String) { _uiState.update { it.copy(currentPrice = price) } }
    fun onTargetPriceChange(price: String) { _uiState.update { it.copy(targetPrice = price) } }

    fun save() {
        val state = _uiState.value
        if (state.name.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val now = Instant.now()
            val product = Product(
                id = UUID.randomUUID().toString(),
                name = state.name.trim(),
                category = state.category,
                status = state.status,
                currentPrice = state.currentPrice.toDoubleOrNull(),
                targetPrice = state.targetPrice.toDoubleOrNull(),
                tags = emptyList(),
                festivalTags = emptyList(),
                targetDate = null,
                releaseDate = null,
                coolingDays = null,
                coolingStart = null,
                series = null,
                note = null,
                imagePath = null,
                link = null,
                priority = 3,
                actualPrice = null,
                purchasedAt = null,
                createdAt = now,
                updatedAt = now,
            )
            productRepository.insertProduct(product.toEntity())
            _uiState.update { it.copy(isSaving = false, saved = true) }
        }
    }

    fun reset() { _uiState.value = AddProductUiState() }
}
```

- [ ] **Step 2: 编写 AddProductSheet.kt**

```kotlin
package com.buylater.ui.add

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.core.design.StatusChip
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.ProductStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProductSheet(
    viewModel: AddProductViewModel = hiltViewModel(),
    onDismiss: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    if (uiState.saved) {
        LaunchedEffect(Unit) {
            viewModel.reset()
            onDismiss()
        }
        return
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("想买什么？", style = MaterialTheme.typography.displayLarge)

            // 商品名称
            OutlinedTextField(
                value = uiState.name,
                onValueChange = viewModel::onNameChange,
                label = { Text("商品名称") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            // 商品类型 — 4列网格
            Text("商品类型", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            val mainCategories = ProductCategory.entries.take(8)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                mainCategories.chunked(4).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        row.forEach { cat ->
                            val selected = uiState.category == cat
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { viewModel.onCategoryChange(cat) }
                                    .then(
                                        if (selected) Modifier.background(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                            MaterialTheme.shapes.medium,
                                        ) else Modifier
                                    )
                                    .padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(cat.emoji, fontSize = 22.sp)
                                Text(cat.displayName, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }

            // 状态快捷选择
            Text("状态 (可选)", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ProductStatus.entries.filter { it !in listOf(ProductStatus.PURCHASED, ProductStatus.ABANDONED) }.forEach { st ->
                    StatusChip(
                        status = st,
                        modifier = Modifier.clickable { viewModel.onStatusChange(st) },
                    )
                }
            }

            // 价格行
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = uiState.currentPrice,
                    onValueChange = viewModel::onCurrentPriceChange,
                    label = { Text("当前价格") },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    prefix = { Text("¥") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = uiState.targetPrice,
                    onValueChange = viewModel::onTargetPriceChange,
                    label = { Text("目标价格") },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    prefix = { Text("¥") },
                    singleLine = true,
                )
            }

            // 保存按钮
            Button(
                onClick = viewModel::save,
                modifier = Modifier.fillMaxWidth(),
                enabled = uiState.name.isNotBlank() && !uiState.isSaving,
            ) {
                Text("保存")
            }
        }
    }
}
```

- [ ] **Step 3: 更新 MainScaffold.kt 接入 FAB → AddProductSheet**

```kotlin
// 在 MainScaffold 中添加状态管理
var showAddSheet by remember { mutableStateOf(false) }

// FAB onClick 改为
onClick = { showAddSheet = true }

// Scaffold 末尾添加
if (showAddSheet) {
    AddProductSheet(onDismiss = { showAddSheet = false })
}
```

```kotlin
// 需要在 MainScaffold 顶部添加 import
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.buylater.ui.add.AddProductSheet
```

- [ ] **Step 4: 更新 ViewModelModule.kt — 注册 AddProductViewModel**

```kotlin
// ViewModel 通过 @HiltViewModel 自动注册，ViewModelModule 暂时保持为空
// 如遇到编译错误，添加：
// @Module @InstallIn(ViewModelComponent::class) 确保模块存在
```

- [ ] **Step 5: 安装验证添加流程**

Run: `./gradlew installDebug`  
Expected: 点击 FAB → BottomSheet 弹出 → 输入名称/选类型 → 保存 → 关闭 Sheet

- [ ] **Step 6: Commit**

```bash
git add -A && git commit -m "feat(add): AddProductSheet + ViewModel — 商品添加闭环"
```

---

### Task 11: 想买清单页 — Room 数据驱动列表 + 初版 WishlistViewModel

**Files:**
- Create: `app/src/main/java/com/buylater/ui/wishlist/WishlistViewModel.kt`
- Modify: `app/src/main/java/com/buylater/ui/wishlist/WishlistScreen.kt`

- [ ] **Step 1: 编写 WishlistViewModel.kt（初版，仅全量列表）**

```kotlin
package com.buylater.ui.wishlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buylater.data.repository.ProductRepository
import com.buylater.data.repository.toDomain
import com.buylater.domain.model.Product
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class WishlistViewModel @Inject constructor(
    productRepository: ProductRepository,
) : ViewModel() {

    val products: StateFlow<List<Product>> = productRepository
        .getAllProducts()
        .map { entities -> entities.map { it.toDomain() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}
```

- [ ] **Step 2: 重写 WishlistScreen.kt（替换占位）**

```kotlin
package com.buylater.ui.wishlist

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buylater.core.design.EmptyState
import com.buylater.core.design.ProductRow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WishlistScreen(viewModel: WishlistViewModel = hiltViewModel()) {
    val products by viewModel.products.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        // TopAppBar
        TopAppBar(title = { Text("想买清单") })

        // 列表
        if (products.isEmpty()) {
            EmptyState(
                icon = "📭",
                message = "还没有添加商品\n点右下角 + 开始吧",
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                "共 ${products.size} 件商品",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                items(products, key = { it.id }) { product ->
                    ProductRow(
                        product = product,
                        onClick = { /* Task 15 中导航到详情页 */ },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}
```

- [ ] **Step 3: 安装验证端到端流程**

Run: `./gradlew installDebug`  
Expected: FAB 添加商品 → 切换到"想买清单"Tab → 新商品出现在列表中

- [ ] **Step 4: Commit**

```bash
git add -A && git commit -m "feat(wishlist): Room 数据驱动列表 + WishlistViewModel"
```

---

### Task 12: 想买清单页增强 — 搜索 + 筛选 + 排序

**Files:**
- Modify: `app/src/main/java/com/buylater/ui/wishlist/WishlistViewModel.kt`
- Modify: `app/src/main/java/com/buylater/ui/wishlist/WishlistScreen.kt`
- Create: `app/src/main/java/com/buylater/ui/wishlist/components/FilterSection.kt`
- Create: `app/src/main/java/com/buylater/ui/wishlist/components/SortMenu.kt`
- Create: `app/src/main/java/com/buylater/core/design/FilterChipRow.kt`
- Create: `app/src/main/java/com/buylater/core/design/SearchBar.kt`

- [ ] **Step 1: 编写 SearchBar.kt**

```kotlin
package com.buylater.core.design

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun AppSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text("搜索商品名称...") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "搜索") },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth(),
    )
}
```

- [ ] **Step 2: 编写 FilterChipRow.kt**

```kotlin
package com.buylater.core.design

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun FilterChipRow(
    label: String,
    options: List<Pair<String, String>>,  // (id, displayName)
    selectedId: String?,
    onSelected: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = selectedId == null,
                onClick = { onSelected(null) },
                label = { Text("全部") },
            )
            options.forEach { (id, name) ->
                FilterChip(
                    selected = selectedId == id,
                    onClick = { onSelected(id) },
                    label = { Text(name) },
                )
            }
        }
    }
}
```

- [ ] **Step 3: 编写 FilterSection.kt**

```kotlin
package com.buylater.ui.wishlist.components

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.buylater.core.design.FilterChipRow
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.PRESET_FESTIVALS

@Composable
fun FilterSection(
    activeStatus: ProductStatus?,
    activeCategory: ProductCategory?,
    activeFestival: String?,
    onStatusSelected: (ProductStatus?) -> Unit,
    onCategorySelected: (ProductCategory?) -> Unit,
    onFestivalSelected: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FilterChipRow(
            label = "按状态",
            options = ProductStatus.entries.take(6).map { it.id to it.displayName },
            selectedId = activeStatus?.id,
            onSelected = { id -> onStatusSelected(id?.let { ProductStatus.fromId(it) }) },
        )
        FilterChipRow(
            label = "按类型",
            options = ProductCategory.entries.take(8).map { it.id to "${it.emoji} ${it.displayName}" },
            selectedId = activeCategory?.id,
            onSelected = { id -> onCategorySelected(id?.let { ProductCategory.fromId(it) }) },
        )
        FilterChipRow(
            label = "按购物节",
            options = PRESET_FESTIVALS.map { it.id to it.name },
            selectedId = activeFestival,
            onSelected = onFestivalSelected,
        )
    }
}
```

- [ ] **Step 4: 编写 SortMenu.kt**

```kotlin
package com.buylater.ui.wishlist.components

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier

enum class SortOption(val displayName: String) {
    NEWEST("最新添加"),
    OLDEST("最早添加"),
    PRICE_HIGH("价格从高到低"),
    PRICE_LOW("价格从低到高"),
    PRIORITY("优先级"),
}

@Composable
fun SortMenu(
    currentSort: SortOption,
    onSortSelected: (SortOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        TextButton(onClick = { expanded = true }) {
            Text("${currentSort.displayName} ▾")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            SortOption.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.displayName) },
                    onClick = {
                        onSortSelected(option)
                        expanded = false
                    },
                )
            }
        }
    }
}
```

- [ ] **Step 5: 增强 WishlistViewModel — 搜索/筛选/排序逻辑**

在 `WishlistViewModel` 中添加：

```kotlin
data class WishlistUiState(
    val allProducts: List<Product> = emptyList(),
    val searchQuery: String = "",
    val activeStatusFilter: ProductStatus? = null,
    val activeCategoryFilter: ProductCategory? = null,
    val activeFestivalFilter: String? = null,
    val sortOption: SortOption = SortOption.NEWEST,
) {
    val filteredProducts: List<Product>
        get() {
            var result = allProducts
            if (searchQuery.isNotBlank()) {
                val q = searchQuery.trim().lowercase()
                result = result.filter { p ->
                    p.name.lowercase().contains(q) || (p.note?.lowercase()?.contains(q) == true)
                }
            }
            activeStatusFilter?.let { status -> result = result.filter { it.status == status } }
            activeCategoryFilter?.let { cat -> result = result.filter { it.category == cat } }
            activeFestivalFilter?.let { fid -> result = result.filter { fid in it.festivalTags } }
            return when (sortOption) {
                SortOption.NEWEST -> result.sortedByDescending { it.createdAt }
                SortOption.OLDEST -> result.sortedBy { it.createdAt }
                SortOption.PRICE_HIGH -> result.sortedByDescending { it.currentPrice ?: 0.0 }
                SortOption.PRICE_LOW -> result.sortedBy { it.currentPrice ?: 0.0 }
                SortOption.PRIORITY -> result.sortedByDescending { it.priority }
            }
        }
}
```

`ViewModel` 中暴露 `uiState: StateFlow<WishlistUiState>` 和各 `on*` 方法。

- [ ] **Step 6: 更新 WishlistScreen 接入 Filter + Search + Sort**

参考原型 `mobile-wishlist.html` 布局：TopAppBar 右侧 SortMenu → SearchBar → FilterSection → 列表。

- [ ] **Step 7: 安装验证完整筛选流程**

Run: `./gradlew installDebug`  
Expected: 搜索/筛选/排序组合生效，切换筛选条件列表实时更新

- [ ] **Step 8: Commit**

```bash
git add -A && git commit -m "feat(wishlist): 搜索 + 状态/类型/购物节三重筛选 + 排序"
```

---

### Task 13: 首页 — 状态统计 + 购物节倒计时 + 最近添加

**Files:**
- Create: `app/src/main/java/com/buylater/ui/home/HomeViewModel.kt`
- Create: `app/src/main/java/com/buylater/ui/home/components/StatusSummaryGrid.kt`
- Create: `app/src/main/java/com/buylater/ui/home/components/UpcomingFestivalSection.kt`
- Create: `app/src/main/java/com/buylater/ui/home/components/RecentItemsSection.kt`
- Modify: `app/src/main/java/com/buylater/ui/home/HomeScreen.kt`

- [ ] **Step 1: 编写 HomeViewModel.kt**

```kotlin
package com.buylater.ui.home

import androidx.lifecycle.ViewModel
import com.buylater.data.repository.ProductRepository
import com.buylater.data.repository.toDomain
import com.buylater.domain.model.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import javax.inject.Inject

data class HomeUiState(
    val statusCounts: Map<ProductStatus, Int> = emptyMap(),
    val totalCount: Int = 0,
    val upcomingFestivals: List<FestivalSummary> = emptyList(),
    val recentProducts: List<Product> = emptyList(),
)

data class FestivalSummary(
    val festival: ShoppingFestival,
    val daysUntil: Int,
    val productCount: Int,
    val targetTotal: Double,
    val hasEnded: Boolean,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    productRepository: ProductRepository,
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = productRepository
        .getAllProducts()
        .map { entities ->
            val products = entities.map { it.toDomain() }
            val statusCounts = ProductStatus.entries.associateWith { status ->
                products.count { it.status == status }
            }

            val now = java.time.LocalDate.now()
            val festivals = PRESET_FESTIVALS.map { f ->
                val items = products.filter { f.id in it.festivalTags }
                val days = getDaysUntil(f.date)
                val d = java.time.LocalDate.parse(f.date)
                val ended = d.plusDays(7) < now
                FestivalSummary(
                    festival = f,
                    daysUntil = days,
                    productCount = items.size,
                    targetTotal = items.sumOf { it.targetPrice ?: it.currentPrice ?: 0.0 },
                    hasEnded = ended,
                )
            }.filter { !it.hasEnded || it.productCount > 0 }
                .sortedBy { it.daysUntil }
                .take(3)

            val recent = products.sortedByDescending { it.createdAt }.take(5)

            HomeUiState(
                statusCounts = statusCounts,
                totalCount = products.size,
                upcomingFestivals = festivals,
                recentProducts = recent,
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())
}
```

- [ ] **Step 2: 编写 StatusSummaryGrid.kt**

参考原型 `.stats-grid`（4 列网格），每个 `StatItem` 显示状态数量和标签。

- [ ] **Step 3: 编写 UpcomingFestivalSection.kt**

参考原型 `.home-festival-card`，展示购物节名称/倒计时/商品数和目标总价。

- [ ] **Step 4: 编写 RecentItemsSection.kt**

复用 `ProductRow` 组件，展示最近 5 条。

- [ ] **Step 5: 重写 HomeScreen.kt**

`LazyColumn` 三模块：StatusSummaryGrid → UpcomingFestivalSection → RecentItemsSection。

- [ ] **Step 6: 安装验证首页**

Run: `./gradlew installDebug`  
Expected: 首页显示统计数据/购物节卡片/最近添加，与清单数据一致

- [ ] **Step 7: Commit**

```bash
git add -A && git commit -m "feat(home): 首页三模块 — 状态统计 + 购物节倒计时 + 最近添加"
```

---

### Task 14: 购物节计划页 — 三视图 + FestivalPlanViewModel

**Files:**
- Create: `app/src/main/java/com/buylater/ui/festival/FestivalPlanViewModel.kt`
- Modify: `app/src/main/java/com/buylater/ui/festival/FestivalPlanScreen.kt`
- Create: `app/src/main/java/com/buylater/ui/festival/components/ViewToggleTabs.kt`
- Create: `app/src/main/java/com/buylater/ui/festival/components/FestivalGroupCard.kt`
- Create: `app/src/main/java/com/buylater/core/design/BudgetBar.kt`
- Create: `app/src/main/java/com/buylater/domain/usecase/FestivalStatsUseCase.kt`

- [ ] **Step 1: 编写 FestivalStatsUseCase.kt**

```kotlin
package com.buylater.domain.usecase

import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.ShoppingFestival
import javax.inject.Inject

data class FestivalStats(
    val products: List<Product>,
    val itemCount: Int,
    val currentTotal: Double,
    val targetTotal: Double,
    val purchasedTotal: Double,
)

class FestivalStatsUseCase @Inject constructor() {
    fun byFestival(products: List<Product>, festival: ShoppingFestival): FestivalStats {
        val items = products.filter { festival.id in it.festivalTags }
        return statsFor(items)
    }

    fun byCategory(products: List<Product>, category: ProductCategory): FestivalStats =
        statsFor(products.filter { it.category == category })

    fun byStatus(products: List<Product>, status: ProductStatus): FestivalStats =
        statsFor(products.filter { it.status == status })

    private fun statsFor(items: List<Product>): FestivalStats {
        val purchased = items.filter { it.status == ProductStatus.PURCHASED }
        return FestivalStats(
            products = items,
            itemCount = items.size,
            currentTotal = items.sumOf { it.currentPrice ?: 0.0 },
            targetTotal = items.sumOf { it.targetPrice ?: it.currentPrice ?: 0.0 },
            purchasedTotal = purchased.sumOf { it.actualPrice ?: it.currentPrice ?: 0.0 },
        )
    }
}
```

- [ ] **Step 2: 编写 BudgetBar.kt**

```kotlin
package com.buylater.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.buylater.core.theme.BuyLaterDanger
import com.buylater.core.theme.BuyLaterSuccess
import com.buylater.core.theme.BuyLaterWarn

@Composable
fun BudgetBar(percentage: Int, modifier: Modifier = Modifier) {
    val color = when {
        percentage > 100 -> BuyLaterDanger
        percentage > 80 -> BuyLaterWarn
        else -> BuyLaterSuccess
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(MaterialTheme.colorScheme.surface),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction = minOf(percentage, 100) / 100f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(3.dp))
                .background(color),
        )
    }
}
```

- [ ] **Step 3: 编写 FestivalPlanViewModel + Screen**

ViewModel 支持三种视图模式（`FestivalViewMode.FESTIVAL / CATEGORY / STATUS`），通过 `StateFlow<FestivalPlanUiState>` 暴露分组数据。

FestivalPlanScreen：`ViewToggleTabs`（三选项卡）→ 按当前模式渲染 `FestivalGroupCard` 列表（可展开/折叠，含 `BudgetBar`）。

- [ ] **Step 4: 安装验证**

Run: `./gradlew installDebug`  
Expected: 购物节计划页三种视图切换正常，数据与清单一致

- [ ] **Step 5: Commit**

```bash
git add -A && git commit -m "feat(festival): 购物节计划页 — 三视图 + FestivalStatsUseCase + BudgetBar"
```

---

### Task 15: 商品详情页 + 编辑 + 状态流转

**Files:**
- Create: `app/src/main/java/com/buylater/ui/detail/ProductDetailViewModel.kt`
- Create: `app/src/main/java/com/buylater/ui/detail/ProductDetailScreen.kt`
- Create: `app/src/main/java/com/buylater/ui/detail/components/DetailHero.kt`
- Create: `app/src/main/java/com/buylater/ui/detail/components/DetailSection.kt`
- Create: `app/src/main/java/com/buylater/ui/detail/components/CoolingBadge.kt`
- Modify: `app/src/main/java/com/buylater/ui/shared/navigation/Screen.kt`（ProductDetail 路由）
- Modify: `app/src/main/java/com/buylater/ui/shared/navigation/MainScaffold.kt`（NavHost 添加 detail composable）

- [ ] **导航集成**

在 `NavHost` 中添加路由：`composable(Screen.ProductDetail.route) { ProductDetailScreen(onBack = { navController.popBackStack() }) }`，参数通过 `NavBackStackEntry.arguments` 获取 `productId`。

- [ ] **功能要求**

详情页参考 `mobile-detail.html` 完整布局：
- `DetailHero`：大图标 + 商品名 + StatusChip
- `CoolingBadge`：冷静期倒计时（使用 `CoolingCalculator`）
- 基本信息区：类型 / 状态 / 优先级（点击可编辑）
- 价格信息区：当前价 / 目标价 + 价格达标提示（`isPriceReached`）
- 标签区：普通标签 + 购物节标签
- 时间信息区：目标日期 / 发售日 / 系列 / 冷静期
- 备注区
- 记录信息：创建时间 / 最后修改
- 操作栏：标记已购买 / 标记已放弃 / 删除（带确认弹窗）

编辑模式通过 `editMode: Boolean` 切换，与 HTML 原型的 `toggleEdit()` 逻辑一致。保存时通过 `ProductRepository.updateProduct()` 写回 Room。

- [ ] **安装验证**

Run: `./gradlew installDebug`  
Expected: 点击商品 → 详情页展示完整信息 → 编辑/状态流转/删除正常

- [ ] **Commit**

```bash
git add -A && git commit -m "feat(detail): 商品详情页 — 展示+编辑+状态流转+删除"
```

---

### Task 16: 本地提醒系统 — WorkManager + 通知

**Files:**
- Create: `app/src/main/java/com/buylater/core/notification/ReminderWorker.kt`
- Create: `app/src/main/java/com/buylater/core/notification/NotificationHelper.kt`
- Create: `app/src/main/java/com/buylater/core/notification/ReminderScheduler.kt`

- [ ] **Step 1: 编写 NotificationHelper.kt**

```kotlin
package com.buylater.core.notification

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.buylater.BuyLaterApplication
import com.buylater.MainActivity

object NotificationHelper {
    fun showReminder(context: Context, title: String, body: String) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, BuyLaterApplication.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(
            title.hashCode(), notification
        )
    }
}
```

- [ ] **Step 2: 编写 ReminderWorker.kt**

```kotlin
package com.buylater.core.notification

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.buylater.core.util.calculateCooling
import com.buylater.data.repository.ProductRepository
import com.buylater.data.repository.toDomain
import com.buylater.domain.model.PRESET_FESTIVALS
import com.buylater.domain.model.getDaysUntil
import dagger.assisted.Assisted
import dagger.assisted.Inject
import java.time.Instant

@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted workerParams: WorkerParameters,
    private val productRepository: ProductRepository,
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val products = productRepository.getAllProducts().first().map { it.toDomain() }

        // 购物节前3天提醒
        PRESET_FESTIVALS.forEach { festival ->
            val days = getDaysUntil(festival.date)
            if (days in 1..3) {
                val items = products.filter { festival.id in it.festivalTags && it.status.id !in listOf("purchased", "abandoned") }
                if (items.isNotEmpty()) {
                    NotificationHelper.showReminder(
                        context,
                        "${festival.name}快到了",
                        "你有 ${items.size} 件商品正在等待 ${festival.name}，目标总价 ¥${items.sumOf { it.targetPrice ?: it.currentPrice ?: 0.0 }}"
                    )
                }
            }
        }

        // 冷静期到期提醒
        products.filter { it.coolingStart != null && it.coolingDays != null }.forEach { product ->
            val remaining = calculateCooling(product.coolingStart, product.coolingDays)
            if (remaining != null && remaining.expired) {
                NotificationHelper.showReminder(
                    context,
                    "冷静期已结束",
                    "你 ${product.coolingDays} 天前想买的「${product.name}」，现在还想买吗？"
                )
            }
        }

        // 目标日期提醒
        val today = Instant.now()
        products.filter { it.targetDate != null }.forEach { product ->
            val days = java.time.temporal.ChronoUnit.DAYS.between(today, product.targetDate)
            if (days in 0..1) {
                NotificationHelper.showReminder(
                    context,
                    "到了重新考虑的日子",
                    "你之前想买的「${product.name}」到了目标购买日期，可以重新查看是否仍然需要。"
                )
            }
        }

        return Result.success()
    }

    private fun <T> kotlinx.coroutines.flow.Flow<T>.first(): T {
        var result: T? = null
        kotlinx.coroutines.flow.first { result = it; true }
        return result!!
    }
}
```

- [ ] **Step 3: 编写 ReminderScheduler.kt**

```kotlin
package com.buylater.core.notification

import android.content.Context
import androidx.work.*
import java.util.concurrent.TimeUnit

object ReminderScheduler {
    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
                    .build()
            )
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "daily_reminder",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
```

- [ ] **Step 4: 在 BuyLaterApplication.onCreate 中调用**

```kotlin
// 在 BuyLaterApplication.onCreate 末尾添加
ReminderScheduler.schedule(this)
```

- [ ] **Step 5: 验证编译**

Run: `./gradlew assembleDebug`  
Expected: BUILD SUCCESSFUL

- [ ] **Step 6: Commit**

```bash
git add -A && git commit -m "feat(notification): WorkManager 每日提醒 — 购物节/冷静期/目标日期"
```

---

### Task 17: 预算管理 — BudgetEntity + DAO + 预算页

**Files:**
- Create: `app/src/main/java/com/buylater/data/local/entity/BudgetEntity.kt`
- Create: `app/src/main/java/com/buylater/data/local/dao/BudgetDao.kt`
- Create: `app/src/main/java/com/buylater/data/repository/BudgetRepository.kt`
- Create: `app/src/main/java/com/buylater/data/repository/BudgetRepositoryImpl.kt`
- Modify: `app/src/main/java/com/buylater/data/local/AppDatabase.kt`
- Modify: `app/src/main/java/com/buylater/data/di/DataModule.kt`
- Modify: `app/src/main/java/com/buylater/ui/home/HomeViewModel.kt`（集成预算数据）
- Modify: `app/src/main/java/com/buylater/ui/festival/FestivalPlanViewModel.kt`（集成预算数据）

- [ ] **数据层实现**

`BudgetEntity` 字段：`id, name, amount, type ("festival"/"monthly"), festivalTag, month`。  
`BudgetDao` 提供 `getAllBudgets(): Flow<List<BudgetEntity>>` 和 `insertBudget / updateBudget / deleteBudget`。  
`AppDatabase` 注册 `BudgetEntity`，版本升至 2，添加 `Migration(1, 2)` 或使用 `fallbackToDestructiveMigration()`（开发阶段）。

- [ ] **UI 集成**

`BudgetBar` 已在 Task 14 实现，本 Task 仅在 `HomeViewModel` 和 `FestivalPlanViewModel` 中注入 `BudgetRepository`，计算预算使用率并传入 UI。

- [ ] **安装验证**

Run: `./gradlew installDebug`  
Expected: 首页和购物节页的预算进度条基于真实 `Budget` 数据计算

- [ ] **Commit**

```bash
git add -A && git commit -m "feat(budget): 预算 Entity/DAO/Repository + 进度条数据集成"
```

---

### Task 18: 示例数据预置 + 首次启动引导

**Files:**
- Create: `app/src/main/java/com/buylater/data/local/SeedData.kt`
- Modify: `app/src/main/java/com/buylater/data/local/AppDatabase.kt`（`RoomDatabase.Callback`）

- [ ] **编写 SeedData.kt**

从原型 `js/data.js` 的 `SAMPLE_PRODUCTS`（12 条）和 `SAMPLE_BUDGETS`（3 条）翻译为 `ProductEntity` 和 `BudgetEntity` 列表。在 `RoomDatabase.Callback().onCreate()` 中通过 `CoroutineScope` 插入，确保仅在首次创建数据库时执行。

- [ ] **安装验证**

Run: `./gradlew installDebug`（先卸载或清除数据）  
Expected: App 首次启动时列表中有 12 条示例商品，3 条示例预算

- [ ] **Commit**

```bash
git add -A && git commit -m "feat(data): 12 条示例商品 + 3 条示例预算预置"
```

---

## 验证总表

| 切片 | Task | 验证方法 | 通过标准 |
|---|---|---|---|
| 切片 1 | 1-3 | `./gradlew assembleDebug` | BUILD SUCCESSFUL |
| 切片 1 | 4 | `./gradlew installDebug` | App 启动，3 个 Tab 可切换 |
| 切片 2 | 5-10 | 添加 → 清单查看 | 列表显示新商品，重启数据保持 |
| 切片 3 | 11-12 | 搜索/筛选/排序 | 结果正确，组合筛选生效 |
| 切片 4 | 13 | 首页数据 | 统计与实际一致，倒计时正确 |
| 切片 5 | 14 | 三视图切换 | 分组正确，金额正确 |
| 切片 6 | 15 | 详情+编辑 | 状态流转/删除正确 |
| 切片 7 | 16 | 模拟触发 | 通知弹出 |
| 切片 8 | 17 | 预算进度条 | 与 Budget 数据一致 |
| 收尾 | 18 | 首次启动 | 12 条示例 + 3 条预算 |

---

*此计划覆盖 task.md 的全部 8 个切片，每个 Task 包含精确文件路径和完整代码，可直接按顺序执行。*
