# BuyLater 商品状态与业务规则重构设计文档

**日期**：2026-07-04  
**状态**：已确认，待实施  
**目标**：梳理商品状态、智能分组、首页展示、详情页操作按钮之间的业务逻辑，消除“想买、冷静中、本周需决策、长期关注、最近犹豫、达目标价、已购、放弃、等购物节”等概念的混用。

---

## 1. 设计目标

1. 将商品主状态 `ProductStatus` 拆分为语义清晰的 8 个状态。
2. 明确状态转换规则，避免状态与分组混用。
3. 将智能分组改为基于规则计算，所有页面使用统一函数。
4. 调整首页、信息汇总页、详情页的数据来源与操作按钮。
5. 兼容旧数据，通过数据库迁移完成状态 id 重命名。

---

## 2. 商品主状态

### 2.1 新状态定义

| 新状态 | 旧状态 | 数据库 id | 含义 |
|---|---|---|---|
| `CAPTURED` | `WANT`（无冷静/等待条件） | `captured` | 刚记录，只是一个想法 |
| `COOLING` | `COOLING` | `cooling` | 冷静中 |
| `REVIEW_DUE` | `PENDING_DECISION` | `review_due` | 冷静期结束或提醒到期，需要复盘 |
| `WAITING_PRICE` | `WANT`（有 targetPrice 且未达成） | `waiting_price` | 等待降价 |
| `WAITING_FESTIVAL` | `WANT`（有 festivalId） | `waiting_festival` | 等待购物节 |
| `READY_TO_BUY` | 新增 | `ready_to_buy` | 用户确认已达购买条件 |
| `BOUGHT` | `PURCHASED` | `bought` | 已购买 |
| `ABANDONED` | `ABANDONED` | `abandoned` | 已放弃 |

### 2.2 旧数据迁移（MIGRATION_5_6）

- `want` 且 `coolingEndAt > now` → `cooling`
- `want` 且 `coolingEndAt <= now` 或 `reminderDate <= now` → `review_due`
- `want` 且 `targetPrice != null` 且未达成 → `waiting_price`
- `want` 且 `festivalId != null` → `waiting_festival`
- `want` 且无任何条件 → `captured`
- `pending` → `review_due`
- `purchased` → `bought`
- `abandoned` → `abandoned`
- `cooling` → `cooling`

迁移脚本见 `AppDatabase.kt` 的 `MIGRATION_5_6`。

---

## 3. 状态转换规则

### 3.1 新增商品

- 默认进入 `cooling`，冷静期 7 天。
- 用户在新增流程的“选项”步骤可修改冷静期天数或取消。
- 若用户同时设置了目标价/购物节/提醒日期：
  - 有 `targetPrice` 且当前价未达 → 保存为 `waiting_price`
  - 有 `festivalId` → 保存为 `waiting_festival`
  - 仅 `reminderDate` → 保存为 `captured`，提醒到期后在 UI 层显示为 `review_due`

### 3.2 各状态转换

```text
cooling
  ├─ coolingEndAt > now → 保持 cooling
  ├─ coolingEndAt <= now → 在 UI 层显示为 review_due（不自动写库）
  └─ 用户操作：继续等待 / 跳过冷静期

review_due
  ├─ 标记已购买 → bought
  ├─ 标记已放弃 → abandoned
  ├─ 再冷静 7 天 → cooling
  ├─ 等降价 → waiting_price（必须设置 targetPrice）
  ├─ 等购物节 → waiting_festival（必须选择 festivalId）
  └─ 继续等待 → captured

waiting_price
  ├─ currentPrice <= targetPrice → UI 提示“已达目标价”，用户手动 → ready_to_buy
  ├─ 更新当前价格 → 保持 waiting_price 或触发提示
  ├─ 继续等待 → 保持 waiting_price
  ├─ 改为等购物节 → waiting_festival
  └─ 放弃 → abandoned

waiting_festival
  ├─ 购物节到达 → UI 提示，用户手动 → ready_to_buy
  ├─ 继续等待 → 保持 waiting_festival
  ├─ 改为等降价 → waiting_price
  ├─ 提前购买 → ready_to_buy
  └─ 放弃 → abandoned

ready_to_buy
  ├─ 标记已购买 → bought
  ├─ 继续等待 → captured
  └─ 放弃 → abandoned

bought / abandoned
  └─ 终态，可“重新想买” → captured
```

### 3.3 自动转换原则

- `cooling` → `review_due` 的转换**不自动写库**，由 `getProductStatus(product)` 在展示时计算。
- `waiting_price` 达到目标价、购物节到达、提醒日期到达时，**不自动改变状态**，仅在 UI 高亮提示。
- 只有用户主动操作才修改数据库中的 `status`。

---

## 4. 智能分组规则

所有页面使用 `SmartGroup` 统一规则，不再混用状态名称。

| 分组 | 规则 |
|---|---|
| `IN_COOLING` 冷静期中 | `status == cooling` 且 `coolingEndAt > now` |
| `THIS_WEEK_REVIEW` 本周待复盘 | `status == cooling` 且 `coolingEndAt` 在未来 7 天内；或 `status == review_due` |
| `THIS_WEEK_DECISION` 本周需决策 | `status == review_due` 或 `status == ready_to_buy` |
| `LONG_TERM` 长期关注 | `status` 为 `captured`/`waiting_price`/`waiting_festival`，且未在 7 天内触发提醒，且非终态 |
| `RECENT` 最近记录的 | 非终态，按 `updatedAt` 倒序，取最近 7 天 |
| `PRICE_REACHED` 已达目标价 | `targetPrice != null && currentPrice != null && currentPrice <= targetPrice`，非终态 |

---

## 5. 首页逻辑

### 5.1 顶部主文案

- 有 `THIS_WEEK_DECISION` 商品 → “有 N 件东西等你复盘”
- 有 `THIS_WEEK_REVIEW` 商品 → “本周有 N 件东西值得再想想”
- 都没有 → “暂时没有需要处理的想法”

### 5.2 首页分组

| 分组 | 数据来源 |
|---|---|
| 本周待复盘 | `THIS_WEEK_REVIEW` |
| 本周需决策 | `THIS_WEEK_DECISION` |
| 冷静期中 | `IN_COOLING` |
| 快到了的购物节 | 未来 7 天内且有绑定商品的购物节 |
| 决策复盘 | 已购/放弃/达目标价统计 |
| 最近记录的 | `RECENT` |

### 5.3 商品卡片原因标签

- “冷静期还剩 N 天”
- “提醒日期在 7 天内”
- “已达到目标价”
- “购物节快到了”

---

## 6. 信息汇总页逻辑

### 6.1 统计区拆分

**决策复盘**
- 已购：`status == bought`
- 放弃：`status == abandoned`
- 继续等待：`status` 为 `captured`/`waiting_price`/`waiting_festival`/`cooling`

**机会提醒**
- 达目标价：`PRICE_REACHED` 规则
- 冷静期结束：`coolingEndAt <= now` 或 7 天内
- 购物节临近：未来 7 天内

### 6.2 购物节时间线

- 所有购物节都显示（包括无商品的）。
- 无商品显示“暂无商品”。
- 有商品显示数量和商品摘要。
- 展开后显示该购物节下的商品列表。

### 6.3 省下金额

- 只统计 `abandoned` 且有 `currentPrice` 的商品，累加 `currentPrice`。
- 没有 `currentPrice` 的不参与统计。
- 不要把目标价差额当成省钱金额。

---

## 7. 详情页操作按钮

| 状态 | 主按钮 | 次按钮 |
|---|---|---|
| `cooling` | 继续等待 | 跳过冷静期、编辑条件 |
| `review_due` | 标记已购买 | 标记已放弃、再冷静 7 天、等降价、等购物节、继续等待 |
| `waiting_price` | 更新当前价格 | 继续等待、放弃、改为等购物节 |
| `waiting_festival` | 继续等待购物节 | 改为等降价、提前购买、放弃 |
| `ready_to_buy` | 标记已购买 | 继续等待、放弃 |
| `bought` / `abandoned` | 不显示购买决策按钮 | 重新想买、删除商品；显示复盘信息 |

---

## 8. 优先级文案调整

| 旧文案 | 新文案 |
|---|---|
| 必买 | 高优先级 |
| 可选 | 想要 |
| 随缘 | 只是看看 |

保持 3 级，只改显示文案，避免“必买”直接等同于最终购买决策。

---

## 9. 新增入口

| 入口 | 行为 |
|---|---|
| 首页输入框 + 快速记录 | 只输入商品名，默认 `cooling`（7天），默认放入默认清单 |
| 右下角 FAB “记下一个想法” | 打开完整 AddProductSheet，可设置原因/价格/目标价/冷静期/清单/购物节 |
| 清单详情页 FAB | 在当前清单中新增商品，默认 `listId` 为当前清单 |

清单列表页（`WishlistScreen`）右上角 `+` 保持“新建清单”。

---

## 10. 数据兼容

1. 新增 `lastActionAt: Long?` 字段到 `ProductEntity` 和 `Product`，默认 `null`。
2. `MIGRATION_5_6` 添加 `lastActionAt` 列并重命名状态 id。
3. `FilterPreferences` 中保存的旧 `ProductStatus.name` 通过兼容映射恢复，避免 `valueOf` 崩溃。
4. `SeedData` 中的示例数据更新为新状态 id。
5. 所有状态判断统一走 `ProductStatusRules.kt` 和 `SmartGroups.kt`，各页面不再各写一套逻辑。

---

## 11. 关键文件清单

### 11.1 新增文件

- `domain/model/ProductStatusRules.kt`：状态计算与转换规则
- `domain/model/SmartGroups.kt`：智能分组规则
- `domain/model/ProductActions.kt`：详情页可用操作

### 11.2 修改文件

- `domain/model/ProductStatus.kt`：扩展为 8 个状态
- `domain/model/Priority.kt`：调整显示文案
- `domain/model/Product.kt`：新增 `lastActionAt` 字段
- `domain/model/Urgency.kt`：废弃或改为基于 SmartGroups
- `data/local/entity/ProductEntity.kt`：新增 `lastActionAt` 列
- `data/local/AppDatabase.kt`：新增 `MIGRATION_5_6`
- `data/local/SeedData.kt`：更新示例数据状态 id
- `data/local/FilterPreferences.kt`：状态兼容映射
- `ui/add/AddProductViewModel.kt`：默认 7 天冷静期，状态初始化逻辑
- `ui/home/HomeViewModel.kt`：使用 SmartGroups 重新计算分组
- `ui/home/HomeScreen.kt`：文案与卡片原因标签
- `ui/wishlist/WishlistViewModel.kt`：分组规则替换
- `ui/wishlist/ListDetailScreen.kt`：添加 FAB 在当前清单新增商品
- `ui/detail/ProductDetailViewModel.kt`：状态相关操作
- `ui/detail/ProductDetailScreen.kt`：动态操作按钮
- `ui/festival/FestivalPlanViewModel.kt`：复盘统计与购物节联动
- `ui/festival/FestivalPlanScreen.kt`：统计区拆分

---

## 12. 待办与风险

- [ ] 验证 `MIGRATION_5_6` 在已有数据设备上的行为。
- [ ] 验证 `FilterPreferences` 旧状态值恢复不会崩溃。
- [ ] 跑通 `lintDebug` 和 `testDebugUnitTest`。
- [ ] 后续可引入行为日志，将 `lastActionAt` 真正使用起来。

---

## 13. 决策记录

- **状态重命名方式**：选择彻底重命名 + `MIGRATION_5_6`，保持语义清晰。
- **默认冷静期**：新增商品默认 7 天 `cooling`。
- **ready_to_buy 触发**：不自动跳转，仅用户手动确认。
- **首页分组**：拆为“本周待复盘”和“本周需决策”。
- **最近犹豫**：先改为“最近记录的”，预留 `lastActionAt` 字段。
- **清单页入口**：列表页右上角 `+` 保持新建清单，详情页新增 FAB 添加商品。
- **省钱统计**：只统计 `abandoned` 且有 `currentPrice` 的商品。
