# BuyLater 项目 CLAUDE.md

## 项目概述

BuyLater 是一个个人购物计划管理 App，帮助用户记录"想买但暂时不买"的商品，在购物节、降价或合适时机重新提醒决策，并通过预算、冷静期和复盘机制减少冲动消费。

**一句话定位**：反购物车——不是帮你买得更划算，而是帮你判断该不该买。

## 参考文档

以下文档位于 `doc/` 目录，是项目权威参考：

- **[BuyLater_最终项目设计文档.md](BuyLater_最终项目设计文档.md)**：产品定位、竞品分析、目标用户、核心功能、页面结构、数据模型、MVP 范围、版本规划、风险应对、竞品对标
- **[coding.md](coding.md)**：技术栈版本、目录结构、命名规范、代码格式、Room 规范、ViewModel 规范、Compose UI 规范、测试规范、Git 提交规范
- **[task.md](task.md)**：垂直切片实现计划（8 个切片）、UI 设计令牌映射、前端原型对照、关键验证节点

所有开发工作必须以上述三份文档为准。

## 技术栈

| 组件 | 选型 |
|---|---|
| 语言 | Kotlin 2.0+ |
| 框架 | Android 原生 + Jetpack Compose |
| 状态管理 | ViewModel + StateFlow |
| 数据库 | Room 2.6+ (SQLite) |
| 导航 | Navigation Compose |
| 图片加载 | Coil Compose |
| 依赖注入 | Hilt |
| 序列化 | kotlinx.serialization |
| 本地通知 | NotificationCompat + WorkManager |
| 最低 SDK | Android 8.0 (API 26) |

## 架构

采用 MVVM 三层结构：

```text
com/buylater/
├── core/           # 基础层：主题（Theme/Color/Type/Shape）、组件库（design/）、工具
├── data/           # 数据层：Room Entity、DAO、Repository 实现
├── domain/         # 领域层：模型、枚举、UseCase
├── ui/             # 表现层：Screen、ViewModel、Composable 组件
└── di/             # Hilt 依赖注入模块
```

**依赖方向**：ui → domain ← data  
**核心原则**：domain 层纯 Kotlin，不依赖 Android SDK；data 层实现 domain 接口

## 编码约定

详见 [coding.md](coding.md)，以下为关键要点：

- **文件命名**：PascalCase（`HomeScreen.kt`、`ProductDao.kt`）
- **类/接口**：PascalCase（`ProductRepository`）
- **变量/方法**：camelCase（`currentPrice`）
- **常量**：UPPER_SNAKE_CASE（`DEFAULT_COOLING_DAYS`）
- **Composable 函数**：PascalCase（`@Composable fun ProductRow(...)`）
- **代码格式**：Kotlin 官方风格，单文件 ≤ 300 行，函数 ≤ 30 行
- **错误处理**：Repository 层返回 `Result<T>`，UI 层用统一 Error/Empty/Loading 组件
- **注释语言**：中文
- **Git 提交格式**：`<type>(<scope>): <描述>`，type 取 feat/fix/refactor/docs/test/chore

## 核心领域模型

商品状态流转（8 个状态，单选）：

```text
想买 → 冷静中 / 等降价 / 等购物节 / 必买 / 可买可不买 → 已购买 / 已放弃
```

主要枚举：`ProductStatus`、`ProductCategory`  
核心实体：`ProductEntity`（24 字段，Room 表）、`BudgetEntity`

## 开发注意事项

1. **V1 严格 MVP**：参照设计文档 9.2 节的不做清单，避免范围蔓延
2. **数据本地存储**：V1 不上传用户数据，所有数据存本地 Room 数据库
3. **手动价格记录**：V1 不做自动比价，价格由用户手动填写和更新
4. **冷静期是独立定时器**：可叠加在任何非终态商品上，不是状态的替代
5. **不引入社区/推荐**：不做内容推荐、不做商品发现、不做社交功能
6. **目标价格放显眼位置**：这是用户回访的核心驱动力
7. **必须设计 90 天未处理提醒**：防止清单变成"收藏夹垃圾场"
8. **权限克制**：V1 仅申请通知权限，不申请位置、通讯录等
9. **UI 参考前端原型**：所有页面布局参考 `前端设计/mobile-*.html`，设计令牌参考 `前端设计/css/tokens.css`
10. **垂直切片开发**：按 task.md 定义的 8 个切片顺序实现，每个切片完成后再进入下一个
