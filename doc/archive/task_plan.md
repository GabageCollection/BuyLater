# 任务规划：BuyLater Claude 式 UI 重塑 - 阶段 9、10

## 目标
阶段 9：统一全局组件并清理 UI 层残留的旧 `BuyLater*` 设计系统。
阶段 10：补齐核心 ViewModel 测试、添加设置页/关于页、完成设计系统收尾。

## 改造步骤

### 阶段 9：全局组件统一与旧系统清理
1. [x] 改造 `MainScaffold.kt`：
   - 重命名 `BuyLaterBottomBar` → `ClaudeBottomBar`
   - 移除底部栏背景色
   - 导航颜色 `BuyLaterAccent`/`BuyLaterMuted` → `ClaudeFg`/`ClaudeFgMuted`
   - FAB 从圆形 "+" 改为深灰胶囊 "记录一个想法"
2. [x] 改造 `ProductFilterPanel.kt`：
   - 所有 `BuyLater*` 颜色替换为 `Claude*`
   - 状态/优先级/价格/购物节 chip 统一为灰阶+深灰选中态，不再使用原始状态色
3. [x] 改造 `AddEditListSheet.kt`：
   - 所有 `BuyLater*` 颜色替换为 `Claude*`
   - 保存按钮改为 `ClaudeFg`
   - 删除按钮/弹窗改为 `ClaudeAccent`
   - `parseColorHex` 默认兜底改为 `ClaudeFg`
4. [x] 改造 `ProductDetailScreen.kt`：
   - `BuyLaterDestructive` → `ClaudeAccent`
   - 决策总结卡片状态色降级为 `ClaudeFg`/`ClaudeFgSecondary`/`ClaudeFgMuted`
5. [x] 改造 `CoolingBadge.kt`：`BuyLater*`/`StatusCooling` → `Claude*`
6. [x] 编译验证
7. [x] 单元测试通过

### 阶段 10：测试补全、设置页与设计系统收尾
1. [x] 新增 `HomeViewModelTest.kt`：
   - 初始状态/复盘统计
   - 本周需决策（目标价达成、冷静期结束、提醒日期）
   - 冷静期商品排序
   - 即将到来的购物节
   - 快速记录
   - 标记已购买/已放弃
2. [x] 新增 `ProductDetailViewModelTest.kt`：
   - 加载商品成功/失败
   - 编辑模式切换
   - 标记已购买/已放弃
   - 重新想买
   - 删除商品
   - 再冷静/继续等待/设置购物节
3. [x] 新增 `SettingsPreferences.kt`：主题、通知、偏好清除
4. [x] 新增 `SettingsViewModel.kt` 和 `SettingsScreen.kt`：
   - 主题切换（跟随系统/浅色/深色）
   - 通知开关
   - 数据导出/导入/重置偏好 placeholder
   - 关于入口
   - 首页右上角设置入口
5. [x] 新增 `AboutScreen.kt`：应用信息、简介、反馈/开源许可入口
6. [x] 新增 `Screen.Settings` 和 `Screen.About` 路由，接入 `MainScaffold`
7. [x] 清理 `core/theme/Color.kt`、`Type.kt`、`Shape.kt`：删除所有旧 `BuyLater*` 定义、状态色、`statusBgColor`
8. [x] 重命名 `BuyLaterTheme` → `AppTheme`，更新 `MainActivity` 引用
9. [x] 编译验证
10. [x] 单元测试通过
11. [x] assembleDebug 成功

## 当前状态
阶段 9 和 10 完成

## 验收标准
- [x] `MainScaffold` 中无 `BuyLater*` 颜色引用
- [x] BottomBar 无背景色，使用 `ClaudeFg`/`ClaudeFgMuted`
- [x] FAB 为胶囊按钮，文字"记录一个想法"
- [x] `ProductFilterPanel` 全部使用 Claude 颜色
- [x] `AddEditListSheet` 全部使用 Claude 颜色
- [x] `ProductDetailScreen` 无 `BuyLaterDestructive`/`BuyLaterGreen`/`BuyLaterOrange`/状态色
- [x] `CoolingBadge` 全部使用 Claude 颜色
- [x] `HomeViewModelTest` 覆盖本周决策/冷静期/购物节/快速记录
- [x] `ProductDetailViewModelTest` 覆盖主要状态流转
- [x] 设置页可进入并展示主题/通知/导出导入选项
- [x] 关于页可进入并展示版本信息
- [x] `core/theme/` 中无 `BuyLater*` 颜色/字体/圆角残留
- [x] `compileDebugKotlin` 成功
- [x] `testDebugUnitTest` 全部通过
- [x] `assembleDebug` 构建成功

## 遇到的错误
| 错误 | 尝试次数 | 解决方案 |
|------|---------|---------|
| `DataModule` 中 `FilterPreferences` 导入缺失导致 KSP `error.NonExistentClass` | 1 | 恢复 `FilterPreferences` 导入 |
| `BuildConfig` 未解析 | 1 | 在 `build.gradle.kts` 中启用 `buildFeatures.buildConfig = true` |
| `AboutScreen` 中文引号嵌套导致字符串解析错误 | 1 | 改为中文直角引号「」 |
| `SettingsScreen` 中 `SettingsSection` 调用报错 | 1 | 将 `SettingsSection` 定义移到 `SettingsScreen` 之前 |
| KSP 增量编译缓存损坏 | 1 | `clean compileDebugKotlin --rerun-tasks` |

## 备注
- 设置页的数据导出/导入目前为 placeholder，需后续通过 `ActivityResultLauncher` + Storage Access Framework 实现。
- 通知开关目前只持久化状态，未实际控制 WorkManager 调度，需后续接入。
