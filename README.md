# BuyLater — 购物计划管理 App

**"不要急着买，先记下来。"**

BuyLater 是一款 Android 购物计划管理应用，帮助用户记录"想买但暂时不买"的商品，在购物节、降价或合适时机重新提醒决策，并通过冷静期和复盘机制减少冲动消费。

**一句话定位**：反购物车——不是帮你买得更划算，而是帮你判断该不该买。

---

## 核心功能

| 功能 | 说明 |
|------|------|
| **快速添加** | 全局 FAB + 底部弹窗，一步记录商品名称与动机，价格/购物节/提醒等条件渐进展开 |
| **购物清单** | 自定义清单网格展示（首屏），支持新建 / 编辑 / 删除与清单内排序规则 |
| **商品概览** | 筛选面板（清单 / 状态 / 优先级 / 价格区间 / 购物节）+ "本周需决策 / 其余"两层列表 |
| **全局搜索** | 搜索商品（名称 / 备注 / 动机）与清单，支持最近搜索历史 |
| **商品详情** | 完整信息展示 + 状态操作 + 编辑删除 |
| **8 种状态** | 已记录 / 冷静中 / 待复盘 / 等降价 / 等购物节 / 可购买 / 已购买 / 已放弃，由规则自动流转 |
| **冷静期** | 延迟购买决策，到期自动提醒 |
| **购物节计划** | 内置 618、双11、Steam 促销等节点，日期自动滚年到下一次发生 |
| **价格管理** | 当前价 / 目标价手动记录 |
| **本地提醒** | 购物节 / 冷静期 / 提醒日期通知（WorkManager 调度） |
| **11 种商品类型** | 游戏卡带、数字游戏、DLC、游戏主机、游戏配件、数码、外设、收藏品、日用品、食品、其他 |
| **数据备份** | JSON 全量导出 / 恢复（含商品、清单、购物节与设置） |
| **深色主题** | 跟随系统 / 浅色 / 深色手动切换，陶土暖色系自然主义设计 |

---

## 技术架构

```
UI 层 (Compose Screen + ViewModel)
    ↕ StateFlow
领域层 (Model + UseCase + Repository 接口，纯 Kotlin)
    ↕ Repository 接口
数据层 (Room + Repository 实现 + Hilt DI)
```

- **UI**：Jetpack Compose + Material3（自定义陶土暖色系令牌，浅/深双主题）
- **架构**：MVVM + Hilt DI，依赖方向 `ui → domain ← data`
- **数据库**：Room（本地离线），version 9 完整迁移链 + 迁移测试
- **状态管理**：StateFlow + collectAsStateWithLifecycle
- **通知**：WorkManager + Hilt Worker 本地通知
- **导航**：Navigation Compose（底部三 Tab：清单 / 商品 / 搜索）

---

## 构建运行

### 环境要求

- JDK 25（Android Studio 自带 jbr 即可，无需另装；`jvmTarget` 仍为 17）
- Android SDK：compileSdk 36 + buildTools 36.1.0，在 `android/local.properties` 配置 `sdk.dir`
- Gradle wrapper 已内置，无需本地安装 Gradle

### 步骤

```bash
# 克隆仓库
git clone https://github.com/GabageCollection/BuyLater.git
cd BuyLater/android

# 构建 Debug APK（项目无 gradlew 脚本，直接用 wrapper jar）
java -jar gradle/wrapper/gradle-wrapper.jar assembleDebug

# 运行单元测试
java -jar gradle/wrapper/gradle-wrapper.jar testDebugUnitTest

# 安装到设备
adb install -r app/build/outputs/apk/debug/app-debug.apk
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
│   │   ├── design/        # 共用 UI 组件 + 动画令牌
│   │   ├── notification/  # 提醒系统（WorkManager）
│   │   ├── theme/         # 陶土暖色系主题（浅/深两套令牌）
│   │   └── util/          # 工具函数
│   ├── data/
│   │   ├── backup/        # JSON 备份导出/恢复
│   │   ├── di/            # Hilt 数据模块
│   │   ├── local/         # Room 数据库/DAO/实体 + 本地存储
│   │   └── repository/    # 仓库实现
│   ├── di/                # Hilt 模块
│   ├── domain/
│   │   ├── model/         # 领域模型与状态规则（纯 Kotlin）
│   │   ├── repository/    # 仓库接口
│   │   └── usecase/       # 业务用例
│   └── ui/
│       ├── lists/         # 购物清单（首屏）
│       ├── products/      # 商品概览
│       ├── search/        # 全局搜索
│       ├── detail/        # 商品详情
│       ├── add/           # 添加商品流程
│       ├── settings/      # 设置
│       ├── about/         # 关于
│       └── shared/        # 导航与共享表单
├── pic/                   # 图标素材
└── docs/                  # 设计文档
前端设计/                   # 页面原型（HTML/CSS）
doc/                       # 产品设计文档与编码规范
```

---

## License

MIT License
