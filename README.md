# BuyLater — 购物计划管理 App

**"不要急着买，先记下来。"**

BuyLater 是一款 Android 购物计划管理应用，帮助用户记录"想买但暂时不买"的商品，在购物节、降价或合适时机重新提醒决策，并通过预算、冷静期和复盘机制减少冲动消费。

---

## 核心功能

| 功能 | 说明 |
|------|------|
| **快速添加** | FAB + BottomSheet，5 秒记录商品名称 + 类型 |
| **首页仪表盘** | 状态统计、即将到来的购物节、最近添加 |
| **想买清单** | 搜索 + 状态/类型/购物节筛选 + 排序 |
| **信息汇总** | 按购物节 / 类型 / 状态分组，预算进度 |
| **商品详情** | 完整信息展示 + 状态管理 + 编辑删除 |
| **8 种状态** | 已记录 / 冷静中 / 待复盘 / 等降价 / 等购物节 / 可购买 / 已购买 / 已放弃 |
| **冷静期** | 延迟购买决策，到期自动提醒 |
| **购物节计划** | 内置 618、双11、Steam 促销等节点 |
| **价格管理** | 当前价格 / 目标价格手动记录，达到目标价自动提示 |
| **预算控制** | 清单预算上限 + 购物节目标总价进度，超预算提醒 |
| **本地提醒** | 购物节 / 冷静期 / 发售日 / 目标日期通知 |
| **12 种商品类型** | 游戏卡带、数码产品、收藏品、日用品等 |
| **数据备份** | JSON 全量导出 / 恢复（含商品、清单、购物节与设置） |
| **深色主题** | 跟随系统 / 浅色 / 深色手动切换 |

---

## 技术架构

```
UI 层 (Compose)
    ↕ StateFlow + ViewModel
领域层 (UseCase + Model)
    ↕ Repository 接口
数据层 (Room + DAO)
```

- **UI**：Jetpack Compose + Material3
- **架构**：MVVM + Hilt DI
- **数据库**：Room（本地离线）
- **状态管理**：Kotlin StateFlow + collectAsStateWithLifecycle
- **通知**：WorkManager + Hilt Worker 本地通知
- **导航**：Navigation Compose（底部三 Tab）

---

## 构建运行

### 环境要求

- Android Studio Hedgehog (2023.1.1) 或更新
- JDK 17
- Gradle 8.4+

### 步骤

```bash
# 克隆仓库
git clone https://github.com/GabageCollection/BuyLater.git
cd BuyLater/android

# 构建 Debug APK
./gradlew assembleDebug

# 安装到设备
adb install app/build/outputs/apk/debug/app-debug.apk
```

或在 Android Studio 中直接打开 `android/` 目录运行。

---

## 下载

最新 APK：https://github.com/GabageCollection/BuyLater/releases/latest

---

## 项目结构

```
android/
├── app/src/main/java/com/buylater/
│   ├── core/
│   │   ├── design/        # 共用 UI 组件
│   │   ├── notification/  # 提醒系统
│   │   ├── theme/         # Material3 主题
│   │   └── util/          # 工具函数
│   ├── data/
│   │   ├── di/            # Hilt 数据模块
│   │   ├── local/         # Room 数据库/DAO/实体
│   │   └── repository/    # 仓库实现
│   ├── di/                # Hilt ViewModel 模块
│   ├── domain/
│   │   ├── model/         # 领域模型
│   │   └── usecase/       # 业务用例
│   └── ui/
│       ├── add/           # 添加商品
│       ├── detail/        # 商品详情
│       ├── festival/      # 信息汇总
│       ├── home/          # 首页
│       ├── shared/        # 导航
│       └── wishlist/      # 想买清单
├── pic/                   # 图标素材
└── 前端设计/              # 前端设计原型 (HTML/CSS)
```

---

## License

MIT License
