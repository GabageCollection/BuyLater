# BuyLater 前端重设计对照与重构计划（2026-09）

> 分析对象：`前端设计/opendesign/` 下 6 个原型页 + `brand-spec.md`，对照现行 Compose 实现。
> 本文仅分析，不含任何代码改动。结论基于 AGENTS.md（架构分层 / 主题系统 / 核心 UI 组件 / 导航结构）与品牌规范逐页比对得出。
> ⚠️ 注意：AGENTS.md 把 `前端设计/mobile-*.html` 标注为"历史原型、不同步"，而 `opendesign/` 这套 HTML 的 CSS 注释自称"令牌取自 android/core/theme/Color.kt"、"对齐 MainScaffold/StatusChip/ProductRow"，是**较新的设计稿**——但其数据模型（分类体系、添加表单字段）仍是旧口径。哪些差异以原型为准、哪些以实现为准，文中逐条标注，需产品裁决。

## 0. 一页结论

- **颜色令牌 100% 对齐**：6 个原型的全部色值（含深色整套）与 `Color.kt` 逐一吻合，派生色（`--accent-soft` 10% / `--fg-soft` 5% / `--scrim` 34%）在 Compose 侧均有对应的 alpha 用法。颜色层不需要任何工作。
- **字体系统整体缺席**：原型的标志性排版「衬线 display 标题 + 无衬线正文 + 等宽数字」在 `Type.kt` 里完全没有对应——`AppTypography` 全部 18 档都是 `FontFamily.Default`，全项目零处 `FontFamily.Serif/Monospace`、零处 `tnum`。这是全项目级缺口，是"气质差距"的最大来源。
- **形状/尺寸令牌大体对齐，pill 语义分歧**：原型的选项 pill / chip / toast 全是 `999px` 正胶囊 + 描边浅底选中态；Compose 的 `SelectablePill` 是 14dp 圆角矩形 + 墨色实底反白选中——**选中态视觉语言相反**。另有一批原型自身越规的值（卡片 padding 18、按钮圆角 16、菜单项圆角 9），不应反向对齐。
- **首屏定义分歧（最大问题）**：`buylater-home.html` 的首屏是**决策仪表盘**（该做决定了 / 等待中 / 下一个购物节 / 最近记录 四分区，清单不出现），Compose 的 `lists` 首屏是**清单两列网格**。这不是样式差异，是产品形态分歧，必须先裁决。
- **Compose 侧超集**（骨架屏、共享元素过渡、按压反馈、筛选持久化、金额正反馈 Snackbar、添加表单防误关等）大多为合理增强，应保留。

## 1. 原型页 ↔ 路由 ↔ 实现目录对照

| 原型页 | 路由 | Compose 实现 |
|---|---|---|
| `buylater-home.html` | `lists`（首屏） | `ui/lists/ListsScreen.kt`、`ui/lists/components/ListsComponents.kt`、`ListsViewModel.kt`；dock/FAB 在 `ui/shared/navigation/MainScaffold.kt`，添加流程在 `ui/add/` |
| `buylater-list-detail.html` | `listDetail/{listId}` | `ui/lists/ListDetailScreen.kt`、`ListDetailViewModel.kt`、`ListFilterSheet.kt`、`AddEditListSheet.kt`、`ListColorOptions.kt` |
| `buylater-product-detail.html` | `detail/{productId}` | `ui/detail/ProductDetailScreen.kt`、`ProductDetailViewModel.kt`、`EditConditionsSheet.kt`、`components/DetailComponents.kt` |
| `buylater-products.html` | `products` | `ui/products/ProductsScreen.kt`、`ProductsViewModel.kt`、`ProductFilterPanel.kt` |
| `buylater-search.html` | `search` | `ui/search/SearchScreen.kt`、`SearchViewModel.kt`；搜索框在 `core/design/SearchBar.kt` |
| `buylater-settings.html` | `settings`（+ `about`） | `ui/settings/SettingsScreen.kt`、`SettingsViewModel.kt`、`ui/about/AboutScreen.kt` |
| `index.html` | —（仅跳转壳） | 无对应 |

共享组件（`core/design/`）被各页复用：`ProductRow`、`GroupHeader`、`EmptyState`、`StatusChip`、`SelectablePill`、`FilterCountBadge`、`SectionCard`、`AppBottomSheet`、`BudgetBar`、`cardChrome()`。

## 2. 逐页差异

### 2.1 清单首页 `buylater-home.html` → `lists`

**结构级（页面主体完全不同构）**

1. **首屏形态分歧**：原型 = 四分区决策仪表盘（①该做决定了 ②等待中 ③下一个购物节 ④最近记录），清单实体在首页**完全不渲染**；Compose = 清单两列网格（`ListsView`/`ListCard`），无商品行、无分区、无购物节。原型里的分区语义在 Compose 侧分散在 `products` 页（决策分组）和清单详情页（预算条）。
2. **决策卡就地操作**：原型 `.dcard` 内有「再等等 / 买了」双按钮直接改状态；Compose 的就地决策只在详情页（`ProductActions`），任何列表都没有卡片内操作。
3. **购物节倒计时大卡**：衬线 60px 倒计时数字 + "已收藏 N 件等它" + 预算条；Compose 无对应（`BudgetBar` 组件存在但首页不用）。
4. **顶栏 eyebrow**：原型有动态副标题「M月D日 · 周X · 共 N 件」（等宽 12px）；Compose 只有干标题「清单」，ViewModel 不算总数。
5. **主题切换入口**：原型顶栏有日/月切换按钮；Compose 在设置页（可视为有意，但原型明确放顶栏）。
6. **空态指向不同**：原型空态引导"记下第一件想买的东西"（加商品），Compose 引导"创建一个清单"（建清单）。

**组件级**

7. 商品行右侧等宽日期 `M/D`（`.prow-date`）——Compose `ProductRow` 无日期列（清单首页根本不出现 ProductRow）。
8. 决策理由行（"冷静了 N 天…"/"已到目标价…"）——`calculateCooling` 存在但无 UI 渲染。
9. 决策卡 chip 用完整文案「可购买/待复盘」vs `StatusChip` 三档简化文案（AGENTS.md 约定对外用简化文案，原型此处相反）。
10. Toast 反馈机制（墨色胶囊）——Compose 无全局 toast，添加成功走 `SaveSuccessContent`。
11. 添加弹窗结构不同：原型 = 名称 → 分类 4 列图标网格 → **状态四档 pill** → 当前价+目标价双列；Compose = 名称 → 目标价 → 动机 → 类型 → 优先级 → 提醒日期 → 加入清单，且先经 `AddChooserSheet`（原型无此层）。**原型能选初始状态，Compose 不能；Compose 的动机/优先级/提醒/清单归属原型没有。**
12. 分类体系不同源：原型 11 个通用电商分类 + monoline SVG 图标；Compose 游戏向 11 枚举 + emoji（AGENTS.md 注明以实现为准）。

**样式级**：dock 水平留白 16 vs 20dp；瓦片 46px 不在显式令牌集；FAB/dock/icon-btn 规格基本一致。

### 2.2 清单详情页 `buylater-list-detail.html` → `listDetail/{listId}`

**结构级**

1. **分区头形态**：原型是无卡片裸文本行（衬线 21px 标题 + 等宽计数同 baseline + 内联 chevron）；Compose `GroupHeader` 是 cardChrome 卡片（16sp sans 标题 + 换行"N 件" + 右侧 chevron）。`GroupHeader` 与商品概览页共用，属有意统一，但与原型相反。
2. **决策分区口径**：原型只看 `review_due`/`ready_to_buy`（ready_to_buy 优先 + createdAt 升序）；Compose `partitionDecisionDue` 更宽（含提醒 7 天内 / 已到目标价 / 购物节 7 天内），按 updatedAt 倒序。
3. **空态**：原型是描边卡片（衬线标题 + 副文案两级）；Compose `EmptyState` 是裸居中 emoji + 单行文案。
4. **筛选面板**：原型底部有「清空 + 完成」双按钮；Compose 只有右上「重置」，无完成按钮（下滑关闭）。分类选项原型铺全部 11 类、Compose 只铺清单内已有类型（后者为有意设计）。
5. **行 meta 口径**：原型用三档简化文案 + 目标价提示（"已到目标价/目标 ¥X"）；Compose `buildProductMeta` 用 8 状态全称 `displayName` 且无目标价——**与 AGENTS.md 自己的约定（对外用 simpleDisplayName）相悖，疑似遗留偏差**。
6. 保存/添加后无 toast 反馈（编辑清单保存后静默）。

**组件级**

7. **筛选徽标配色**：原型墨色底 `--fg`（刻意避开 accent，注释：accent 仅"注意力"语义）；Compose `FilterCountBadge` 用 `AppAccent` 陶土底。
8. pill 选中态：原型描边加深 + 5% 淡墨底（轻）；Compose 实心墨色反白（重）。
9. 输入框：原型高 46 / 圆角 12 / 页面底色；Compose `AppTextField` min 64 / 22dp / 卡片底色。
10. 主按钮：原型高 50 / 圆角 14；Compose `PrimaryButton` 56 / 20。删除按钮：原型普通 border 描边；Compose `AppAccentStrong` 描边。
11. 色块选中态：原型 34px 圆 + 双环 box-shadow 无对勾；Compose 32dp + 描边 + 白 ✓。
12. 次级文字色整页弱一档：原型普遍 `--fg-2`（#7C736A），Compose 多用 `AppFgMuted`（#9A9188）。
13. 瓦片底色浓度：原型清单色 14% mix；Compose 0.12 alpha（预览卡 0.15，三处不统一）。

**Compose 独有增强**（保留）：实时预览卡、用途描述字段、防误关守卫、骨架屏、animateItem。排序规则 7 条与调色板 9 色两边完全一致。

### 2.3 商品详情页 `buylater-product-detail.html` → `detail/{productId}`

**结构级**

1. **清单胶囊不可点击**：原型 `.dchip` 点击跳清单详情；Compose `DetailChip` 是纯 Text，跳转入口丢失。
2. **错误态**：原型有居中衬线标题 + 描边"返回"按钮；Compose `EmptyState` 无返回按钮。
3. **"更多"菜单方向**：原型从按钮上方弹出；Compose `DropdownMenu` 向下弹，底部操作栏里可能顶到屏幕下沿。
4. Compose 超集：「提醒日期」「商品链接」行与编辑字段、骨架屏、共享元素、InfoRow 值动画、金额正反馈 Snackbar（均保留）。
5. 顶栏"编辑"在编辑中变"完成"但只关弹层不保存，语义有歧义（Compose 侧问题）。

**组件级**

6. pill 选中态相反（同 2.2）；`DetailChip` 999 胶囊 vs 14dp 圆角矩形。
7. 操作栏按钮：原型主/次/更多统一 52px 高 16px 圆角；Compose 56/48/默认三档高度 + 20dp 圆角。
8. 确认弹窗：原型 20px 圆角带描边卡片；Compose M3 `AlertDialog`（28dp 圆角、无描边、surfaceContainerHigh 容器）。
9. 信息行值：原型一律等宽 + tabular-nums；Compose `labelLarge` 常规字体。
10. 卡标题 13px vs 12sp；头部名称 22px vs 20sp。

**原型越规（不应对齐）**：卡片 padding 18px、按钮圆角 16px、菜单项圆角 9px。

### 2.4 商品概览页 `buylater-products.html` → `products`

**结构级**

1. **终态商品不可见（能力缺失）**：原型列表含全部状态、筛选器有「已购买/已放弃」pill；Compose `ProductsViewModel.computeFilteredProducts` 硬性剔除 BOUGHT/ABANDONED，`StatusGroupFilter` 只有 3 组。
2. 决策分区口径与排序不同（同 2.2 第 2 条）。
3. **缺 eyebrow 统计行**：「共 N 件 · N 件待决策」（等宽）；`ProductsUiState` 没有这两个计数。
4. **筛选面板重排**：原型四组平铺（状态→价格→购物节→清单）+ 底部「清除全部/完成」；Compose 清单→状态→更多筛选（折叠优先级+价格）→购物节，无完成按钮，多出优先级筛选。价格分档也不同：原型 500/2000 三档 vs Compose 100/500/1000 四档。
5. 空态卡片化 vs 裸 emoji（同 2.2）。

**组件级**：GroupHeader 卡片化、pill 实心化、徽标陶土色、行 meta 全称无目标价（均同 2.2，共享组件层面的一致偏差）；原型 tile 内 monoline SVG vs Compose emoji。

**Compose 独有增强**：骨架屏、筛选持久化（DataStore）、animateItem。

### 2.5 搜索页 `buylater-search.html` → `search`

**结构级**

1. **搜索框无清空按钮**：原型有圆形 `.search-clear`；`AppSearchBar` 无 trailingIcon。
2. **匹配范围更窄**：原型匹配分类名/tags/platform；Compose 只匹配 title/note/reason。清单侧 Compose 多匹配 description。原型结果按 createdAt 倒序，Compose 不排序。
3. **历史记录时机**：原型回车即记录；Compose 只在点击结果时记录（AGENTS.md 注明为现行约定，需确认是否维持）。
4. 键盘行为相反：原型进页自动聚焦；Compose 有意不自动弹键盘（保留）。
5. 空态卡片化 + 副文案（"换个关键词试试"）缺失。

**组件级**：清单结果行缺 chevron `>`；分区标题原型是衬线 21px + 等宽计数两段式，Compose 压成单行 `"清单 · 2"`；历史 pill 原型为描边全胶囊、Compose 为弱底 14dp pill。

### 2.6 设置页 `buylater-settings.html` → `settings`（对齐度最高的一页）

**结构级**

1. **「关于」形态**：原型是设置页内底部弹层（logo 瓦片衬线"买" + 名称 + 等宽版本号 + 全宽完成按钮）；Compose 是独立 `about` 路由整页，多了开源许可入口和页脚，少了 logo 瓦片/完成按钮。信息架构分歧，需裁决。
2. 恢复确认弹窗：原型自绘 20px 圆角带描边卡片；Compose M3 `AlertDialog`。Compose 文案含自定义购物节数量（有意增强，保留）。
3. Toast vs Snackbar（AGENTS.md 注明有意，保留）。

**组件级**：主题选择 pill 差异明显（原型 999 全胶囊 + 透明底描边未选中态 + 44px 高；Compose `SelectablePill` 14dp + subtle 实底无描边）；设置行 padding 18 vs 16（原型越规）；开关自绘 46×28 vs M3 Switch（配色已对齐）。

## 3. 品牌规范令牌 ↔ core/theme 对照

### 3.1 颜色（`Color.kt`）——全部对上 ✅

| 品牌令牌 | `AppColors` 字段 | 浅色值 | 状态 |
|---|---|---|---|
| `--bg` | `warmBg` | `#FAF7F0` | ✅ |
| `--surface` | `cardBg` | `#FFFDF8` | ✅ |
| `--fg` | `fg` | `#2F2A24` | ✅ |
| `--muted` | `fgSecondary` | `#7C736A` | ✅ |
| `--border` | `border` | `#E5DCD2` | ✅ |
| `--accent` | `accent` | `#C65F3A` | ✅ |
| `--subtle` | `subtleBg` | `#F1E7DC` | ✅ |
| `--disabled` | `disabledBg` | `#E8DED4` | ✅ |
| `--fg-muted` | `fgMuted` | `#9A9188` | ✅ |
| `--accent-strong` | `accentStrong` | `#B85C3B` | ✅ |
| `--border-subtle` | `borderSubtle` | `#D8CEC2` | ✅ |
| `--dot` | `statusDot` | `#B8ADA2` | ✅ |

深色 12 值同样逐一吻合。派生色 `--accent-soft`/`--fg-soft`/`--scrim` 为 color-mix 透明度派生，Compose 侧用 `alpha` 等价实现，无需新令牌。**但注意语义偏差**：`FilterCountBadge` 用了 `AppAccent`（陶土），原型坚持徽标用墨色 `--fg`——accent 的"仅注意力语义"规则在 Compose 侧有这一处违例。

### 3.2 字体（`Type.kt`）——两套字族整体缺失 ❌（最大缺口）

| 品牌规范 | `Type.kt` 现状 | 缺口 |
|---|---|---|
| Display 衬线（Iowan Old Style / Songti SC / Noto Serif SC / serif）：页面 h1 32px/600、分区 h2 21px/600、弹窗标题 22px/600、空态标题 18px、购物节名 24px、倒计时 60px | 全部 `FontFamily.Default`（无衬线）；字号梯度最大 28sp，h1 实落 22sp（displaySmall），分区标题 16sp | **无衬线字族；无 32/60 档大字** |
| Body 无衬线（PingFang SC / system-ui） | `FontFamily.Default` | ✅ 等价 |
| Mono 等宽数字（ui-monospace + tabular-nums）：eyebrow、分区计数、行日期、筛选徽标、价格/日期信息行值、预算标签、版本号 | 无 `FontFamily.Monospace`、无 `fontFeatureSettings="tnum"`，全项目零引用 | **无等宽数字样式** |

需要新增（建议）：`FontFamily.Serif` 派生的 display 字族（中文回落系统宋体需实测真机效果，或评估引入 Noto Serif SC 字体的包体积代价）、一个 `monoNum` 样式（`FontFamily.Monospace` + `tnum`）、以及 display 字号扩展档（32sp 页面标题；60sp 倒计时若首屏改造立项再做）。

### 3.3 圆角（`Shape.kt`）——基本对上，pill 语义分歧 ⚠️

| 品牌规范 | Shape.kt | 状态 |
|---|---|---|
| 卡片 20 / 弹窗 28 / 胶囊 22 / 图标瓦片 14 / dock 32 | `CardCorner`/`SheetCorner`/`PillCorner`/`IconTileCorner`/`DockCorner` | ✅ |
| 原型 pill/chip/toast 实际用 **999px 正胶囊** | `SelectablePill`/`DetailChip` 用 `SmallPillCorner` 14dp（圆角矩形） | ⚠️ 形状语言分歧，需裁决 |
| 原型输入框圆角 12 | Compose `AppTextField` 用 22dp | ⚠️（`AppShapes.small`=12 存在但未用于输入框） |
| 原型按钮圆角 14/16、菜单项 9、对话框按钮 10 | Compose 统一 20（CardCorner） | 原型越规或各自为政，建议规范为令牌内取值 |

### 3.4 尺寸（`Dimens.kt`）——对上，但有未覆盖项 ⚠️

| 品牌规范 | Dimens | 状态 |
|---|---|---|
| dock 高 64 / 浮起 14 | `DockHeight`/`DockBottomOffset` | ✅ |
| 卡片内边距 16 | `CardPadding` | ✅（原型的 18px 卡片/设置行 padding 为原型越规） |
| 触控目标 ≥44 | `TopActionSize`/`TouchTarget` | ✅ |
| 预算条 4px | `BudgetBar` 实现 | ✅ |

未覆盖/不一致：商品行 padding（原型 12/14 vs Compose 16）、行间距（原型 12 vs Compose 14）、dock 水平留白（原型 16 vs Compose 20）、组件高度令牌（pill 44 / 输入框 46 / 主按钮 50-56 均无令牌且两边不一致）、瓦片尺寸（46 vs 44 混用）、FAB 尺寸（主 Scaffold 44dp vs 清单详情 M3 默认 56dp——Compose 内部就不统一）。

## 4. 建议重构顺序与风险等级

**前置裁决（动手前必须定）**：
- A. 首屏形态：以原型的"决策仪表盘"为准改造 `lists`，还是维持清单网格并把原型标记过期？（影响面最大）
- B. pill 选中态与形状：全胶囊+描边浅底（原型）vs 14dp 圆角矩形+实底反白（现状）——改 `SelectablePill` 影响全项目所有表单/筛选。
- C. 分类图标与类目体系：维持游戏向枚举+emoji（AGENTS.md 现行），还是回原型通用类目+SVG？（建议维持现状）
- D. 搜索历史时机、主题切换入口位置、「关于」弹层 vs 独立页。

| 顺序 | 工作项 | 涉及面 | 风险 |
|---|---|---|---|
| 1 | **字体系统接入**：`Type.kt` 加衬线 display 字族 + 等宽数字样式 + 大字档；页面标题/分区标题/弹窗标题切衬线，计数/日期/价格/版本号切等宽 | `core/theme` + 全部页面调用点 | **低-中**：纯样式层、不动逻辑，但全项目触及面广；中文衬线真机效果需验证 |
| 2 | **共享组件对齐**：`ProductRow` meta 改 `simpleDisplayName` + 补目标价提示；`FilterCountBadge` 改墨色底；`EmptyState` 加卡片化变体；次级文字色从 `AppFgMuted` 回调 `AppFgSecondary` 的点位梳理 | `core/design`（4 个组件） | **中**：`ProductRow`/`EmptyState` 被 5+ 页面共用，需逐页验收 |
| 3 | **设置页**：主题 pill 样式裁决后落地；版本号等宽；「关于」形态裁决 | `ui/settings`、`ui/about` | **低**：对齐度已最高，改动少 |
| 4 | **搜索页**：搜索框清空按钮、匹配范围扩字段、结果排序、分区标题两段式、空态副文案 | `ui/search`、`core/design/SearchBar.kt` | **低-中**：含 ViewModel 逻辑改动（匹配/排序），有单测可护 |
| 5 | **商品详情页**：清单胶囊接跳转、错误态返回按钮、"更多"菜单弹出方向、操作栏按钮规格统一 | `ui/detail` | **低**：结构已高度对齐，都是点状修复 |
| 6 | **商品概览页**：eyebrow 统计、终态商品可见性（筛选器加已购买/已放弃组）、决策口径裁决、筛选面板底部按钮 | `ui/products`、`ProductsViewModel`、`DecisionPartition` | **中**：终态可见性与决策口径涉及 domain 规则改动，需同步单测 |
| 7 | **清单详情页**：分区头形态（`GroupHeader` 去卡片化裁决）、筛选面板底部按钮、决策组行状态点显示策略、保存反馈 | `ui/lists`、`core/design/GroupHeader` | **中**：`GroupHeader` 与概览页共用，一处改两页变 |
| 8 | **清单首页**（依赖裁决 A）：若按原型改造 = 决策仪表盘四分区 + 决策卡就地操作 + 购物节倒计时卡 + eyebrow，等于该页重写 + `ListsViewModel` 数据面大幅扩展（商品流、节日流、状态统计） | `ui/lists` 整页 + domain 复用 | **高**：结构级重写，工作量约等于其他页总和；且就地决策操作会改变"操作只在详情页"的现行交互约定 |
| 9 | **添加表单对齐**（依赖裁决，可选）：原型支持选初始状态/当前价，Compose 有意不暴露；分类网格 vs pill 流 | `ui/add` | **中**：AGENTS.md 多处明确现行表单是有意迭代结果，默认不动 |

**不建议动的**：颜色令牌（已对齐）、原型自身的越规值（18px 卡片 padding、16px 按钮圆角、9px 菜单项圆角）、分类体系与 emoji（AGENTS.md 明确以 domain 枚举为准）、Snackbar 替代 Toast、添加表单的防误关守卫与字段集、骨架屏/共享元素/按压反馈等 Compose 独有增强。

---

*本计划等待审阅，确认裁决项 A–D 后再按上述顺序动手。*
