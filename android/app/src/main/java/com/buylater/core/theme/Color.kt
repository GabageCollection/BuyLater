package com.buylater.core.theme

import androidx.compose.ui.graphics.Color

// ---- BuyLater 自然主义设计系统颜色（Claude 风格暖色调）----

/** 页面背景：暖白色 */
val AppWarmBg = Color(0xFFFAF7F0)

/** 卡片背景：比背景更暖的米白色 */
val AppCardBg = Color(0xFFFFFDF8)

/** 弱强调背景色（pill、hover 等） */
val AppSubtleBg = Color(0xFFF1E7DC)

/** 比 subtle 更淡的占位/禁用背景 */
val AppDisabledBg = Color(0xFFE8DED4)

/** 主文字：深棕灰 */
val AppFg = Color(0xFF2F2A24)

/** 标题文字：深棕 */
val AppFgTitle = Color(0xFF3A332C)

/** 次级文字：灰褐色 */
val AppFgSecondary = Color(0xFF7C736A)

/** 更弱文字：淡灰褐 */
val AppFgMuted = Color(0xFF9A9188)

/** 最弱文字/图标未选中：暖灰 */
val AppFgTertiary = Color(0xFFB6ADA3)

/** 主强调色：陶土色 */
val AppAccent = Color(0xFFC65F3A)

/** 深一点的陶土色，用于强调状态 */
val AppAccentStrong = Color(0xFFB85C3B)

/** 边框：暖灰 */
val AppBorder = Color(0xFFE5DCD2)

/** 拖拽条/分割线：更淡的暖灰 */
val AppBorderSubtle = Color(0xFFD8CEC2)

/** 极淡阴影：仅用于提升层级 */
val AppShadow = Color(0xFF2F2A24).copy(alpha = 0.05f)

/** 状态点：需要关注 */
val AppStatusAttention = AppAccentStrong

/** 状态点：常规 */
val AppStatusDot = Color(0xFFB8ADA2)

/** 成功/完成态：深棕灰 */
val AppSuccess = AppFg

/** 破坏操作：陶土色 */
val AppDestructive = AppAccentStrong

// ---- 暗色主题占位（保持结构完整）----
val AppDarkBg = Color(0xFF1C1915)
val AppDarkCardBg = Color(0xFF26231E)
val AppDarkFg = Color(0xFFF5F2ED)
val AppDarkFgSecondary = Color(0xFFB8B3AB)
val AppDarkBorder = Color(0xFF3D3832)
val AppDarkAccent = Color(0xFFE08F72)

// ---- 旧 Claude token 别名，兼容现有引用（逐步迁移）----
@Deprecated("使用 AppWarmBg", ReplaceWith("AppWarmBg"))
val ClaudeBg = AppWarmBg

@Deprecated("使用 AppCardBg", ReplaceWith("AppCardBg"))
val ClaudeSurface = AppCardBg

@Deprecated("使用 AppSubtleBg", ReplaceWith("AppSubtleBg"))
val ClaudeSurfaceSubtle = AppSubtleBg

@Deprecated("使用 AppFg", ReplaceWith("AppFg"))
val ClaudeFg = AppFg

@Deprecated("使用 AppFgSecondary", ReplaceWith("AppFgSecondary"))
val ClaudeFgSecondary = AppFgSecondary

@Deprecated("使用 AppFgMuted", ReplaceWith("AppFgMuted"))
val ClaudeFgMuted = AppFgMuted

@Deprecated("使用 AppAccent", ReplaceWith("AppAccent"))
val ClaudeAccent = AppAccent

@Deprecated("使用 AppBorder", ReplaceWith("AppBorder"))
val ClaudeBorder = AppBorder

@Deprecated("使用 AppShadow", ReplaceWith("AppShadow"))
val ClaudeShadow = AppShadow

@Deprecated("使用 AppStatusDot", ReplaceWith("AppStatusDot"))
val ClaudeStatusDot = AppStatusDot

@Deprecated("使用 AppStatusAttention", ReplaceWith("AppStatusAttention"))
val ClaudeStatusDotAttention = AppStatusAttention
