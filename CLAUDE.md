# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## 项目定位

BuyLater — 个人购物计划管理 Android App。帮助用户记录"想买但暂时不买"的商品，在购物节、降价时提醒决策。定位为"反购物车"：不是帮你买得更划算，而是帮你判断该不该买。

## 构建命令

```bash
# 构建 Debug APK（项目无 gradlew，用 wrapper jar）
cd android
java -jar gradle/wrapper/gradle-wrapper.jar assembleDebug

# 编译验证
java -jar gradle/wrapper/gradle-wrapper.jar compileDebugKotlin

# 安装到手机（adb 路径根据本机 SDK 调整）
D:/androidsdk/platform-tools/adb.exe install -r app/build/outputs/apk/debug/app-debug.apk

# 构建 Release AAB
java -jar gradle/wrapper/gradle-wrapper.jar bundleRelease

# 运行单元测试（Android Studio 中可以 ✓，CI 不可用）
java -jar gradle/wrapper/gradle-wrapper.jar testDebugUnitTest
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
- ViewModel 通过 `@HiltViewModel @Inject constructor(Repository)` 注入
- `StateFlow.stateIn(viewModelScope, WhileSubscribed(5000), initialValue)` 用于将 Flow 转为热流
- 第一个 awaitItem() 拿到的是 initialValue，测试需跳过
- `ProductMapper.kt` 中 `ProductEntity.toDomain()` 和 `Product.toEntity()` 做映射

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
- `NavHost`：四个路由（`home`/`wishlist`/`festival`/`detail/{productId}`）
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
- `Product` — 商品（title, categoryId, status, priority, currentPrice, targetPrice, festivalId, coolingStartAt, coolingEndAt, seriesName, note, purchasedPrice, purchasedAt, abandonedReason）
- `ProductStatus` — 枚举：WANT/COOLING/PENDING_DECISION/PURCHASED/ABANDONED
- `Priority` — 枚举：MUST_BUY/OPTIONAL/CASUAL（对应 5/3/1 星）
- `ShoppingFestival` — 购物节（name, date, isCustom）
- `Budget` — 预算（month, amount, spent）
- `ProductCategory` — 枚举：GAME_CART/DIGITAL_GAME/DLC/GAME_CONSOLE/GAME_ACCESSORY/DIGITAL/PERIPHERAL/COLLECTIBLE/DAILY/FOOD/OTHER

Room 实体在 `data/local/entity/`，通过 `ProductMapper.kt` 的扩展函数与 domain 模型互转。

数据库版本迁移：当前 version=1，如需升级在 `AppDatabase.kt` 中添加 migration 并更新 version。

## 测试

单元测试在 `app/src/test/`，使用：
- JUnit 4 + Coroutines Test
- MockK（mock Repository）
- Turbine（测试 Flow）

运行单个测试类：
```bash
java -jar gradle/wrapper/gradle-wrapper.jar testDebugUnitTest --tests "com.buylater.ui.wishlist.WishlistViewModelTest"
```

ViewModel 测试模式：mock Repository → 创建 ViewModel → 用 Turbine 的 `test {}` 收集 StateFlow → 验证发射的值。

## 依赖版本

- Kotlin: 1.9.24
- Compose BOM: 2024.06.00
- Room: 2.6.1
- Hilt: 2.50
- Navigation Compose: 2.7.7
- Coil: 2.6.0（图片加载）
- WorkManager: 2.9.0（提醒调度）

## 设计参考

- 全部页面原型：`前端设计/mobile-*.html`
- 产品设计文档：`前端设计/mqbu58pq-BuyLater_最终项目设计文档.md`（竞品分析、MVP 范围、版本规划）
- 编码规范：`doc/coding.md`
