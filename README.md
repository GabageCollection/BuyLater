# BuyLater — 个人消费清单 App

**"先分清「需要买」和「再想想」，刚需不遗漏，冲动缓一缓。"**

BuyLater 是一款本地优先的 Android 个人消费清单应用，用双轨消费意图把日常刚需补货与愿望种草清晰分开：刚需一键记录与勾选采购；愿望交给冷静期、目标价、购物节或提醒日期，在合适的时机再做理性决定。

---

## 核心功能

| 功能 | 说明 |
|------|------|
| **双轨清单（首屏）** | 顶部双轨汇总切换卡（「需要买」深松绿 ｜ 「再想想」暖琥珀）+ 单行场景清单胶囊；刚需支持圆形勾选一键标已买并 Snackbar 撤销，愿望展示紧凑购物节横幅、到期决策卡与倒计时 |
| **渐进式快记** | 点击 `+` 直接弹出贴键盘半屏表单，默认跟随当前轨道；刚需 2 秒录完，愿望默认附带 7 天冷静期，动机、链接、提醒、分类、优先级按需展开 |
| **系统分享快速录入** | 支持从淘宝、天猫、京东、拼多多、Steam、小红书等 App 分享文本至 BuyLater，自动解析平台、合法链接与清洗后的标题并预填表单 |
| **记录与理性复盘** | 独立「记录」Tab 展示「理性消费复盘」卡片（放弃省下金额、冷静后放弃率、买下花费金额，未知价单独列示）与已买下 / 已放弃历史列表 |
| **原地搜索** | 清单页与记录页顶栏原地展开搜索，无需跳转独立搜索页 |
| **9 种状态自动流转** | 记录中 / 冷静中 / 待复盘 / 等降价 / 等购物节 / 待提醒 / 可购买 / 已购买 / 已放弃，由纯函数规则统一计算 |
| **购物节管理** | 内置 618、双11、Steam 促销等节点（自动滚年），支持在设置中自定义日期、新增或移除购物节 |
| **快捷改价与详情操作** | 详情页支持快捷更新当前价、编辑条件、切换消费轨道、调整冷静期及记录购买/放弃 |
| **本地提醒** | 购物节临近、冷静期到期、提醒日期到期本地通知（WorkManager + 精确调度兜底，点击直达商品详情） |
| **数据备份（v4）** | JSON 全量导出 / 恢复（含商品、清单、购物节与设置），向下兼容 v1–v3 备份 |
| **深色主题** | 跟随系统 / 浅色 / 深色手动切换，清爽瑞士工具风（Calm Utility）设计系统 |

---

## 技术架构

```
UI 层 (Compose Screen + ViewModel)
    ↕ StateFlow
领域层 (Model + UseCase + Repository 接口，纯 Kotlin)
    ↕ Repository 接口
数据层 (Room + Repository 实现 + Hilt DI)
```

- **UI**：Jetpack Compose + Material3（清爽瑞士工具风设计令牌，浅/深双主题，等宽数字排布）
- **架构**：MVVM + Hilt DI，依赖方向 `ui → domain ← data`
- **数据库**：Room（本地离线，`buylater_v2.db` version 1）
- **状态管理**：StateFlow + `collectAsStateWithLifecycle`
- **通知**：WorkManager + Hilt Worker 本地提醒与每日状态刷新
- **导航**：Navigation Compose（底部双 Tab：清单 / 记录）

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

# 静态检查与 Release R8 构建
java -jar gradle/wrapper/gradle-wrapper.jar lintDebug
java -jar gradle/wrapper/gradle-wrapper.jar assembleRelease

# 安装到设备
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

或在 Android Studio 中直接打开 `android/` 目录运行。

---

## 下载

最新 APK：https://github.com/GabageCollection/BuyLater/releases/latest

> **从 v2.x 升级提示**：v3.0.0 重置了本地数据库结构（`buylater_v2.db`）。如果你正在使用 v2.6.0 或更早版本，请先在旧版「设置 → 导出备份」保存 JSON 文件，安装 v3.0.0 后再从「设置 → 从备份恢复」导入（v4 备份格式向下兼容 v1–v3）。

---

## 项目结构

```
android/
├── app/src/main/java/com/buylater/
│   ├── core/
│   │   ├── design/        # 共用 UI 组件、瑞士风列表行与动画令牌
│   │   ├── notification/  # 提醒系统与状态刷新（WorkManager）
│   │   ├── theme/         # 瑞士工具风设计令牌（浅/深双主题）
│   │   └── util/          # 价格/日期/冷静期/分享文本解析工具
│   ├── data/
│   │   ├── backup/        # JSON 备份序列化与 SAF 读写
│   │   ├── di/            # Hilt 数据模块
│   │   ├── local/         # Room 数据库/DAO/实体 + DataStore/Prefs
│   │   └── repository/    # 仓库实现与映射器
│   ├── di/                # Hilt 模块
│   ├── domain/
│   │   ├── model/         # 领域模型、双轨意图与状态规则（纯 Kotlin）
│   │   ├── repository/    # 仓库接口
│   │   └── usecase/       # 业务用例
│   └── ui/
│       ├── lists/         # 双轨清单首屏与清单详情
│       ├── products/      # 记录与理性消费复盘
│       ├── detail/        # 商品详情与编辑表单
│       ├── add/           # 渐进式快记半屏表单
│       ├── settings/      # 设置、购物节管理与备份恢复
│       └── shared/        # 导航骨架与共享表单块
├── pic/                   # 图标素材
└── docs/                  # 设计文档
前端设计/                   # 设计稿与页面原型
doc/                       # 产品设计文档与编码规范
```

---

## License

MIT License
