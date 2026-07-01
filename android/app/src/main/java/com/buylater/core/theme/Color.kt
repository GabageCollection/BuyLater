package com.buylater.core.theme

import androidx.compose.ui.graphics.Color

// ---- 表面 ----
val BuyLaterBg = Color(0xFFF8F9FB)
val BuyLaterSurface = Color(0xFFF5F6FA)
val BuyLaterCard = Color(0xFFFFFFFF)

// ---- 前景文字 ----
val BuyLaterFg = Color(0xFF1C1C1E)
val BuyLaterFg2 = Color(0xFF424245)
val BuyLaterMuted = Color(0xFF8E8E93)
val BuyLaterMeta = Color(0xFFA0A4AB)

// ---- 强调色（iOS 风格柔蓝）----
val BuyLaterAccent = Color(0xFF0A84FF)
val BuyLaterAccentBg = Color(0xFFEAF4FF)
val BuyLaterAccentOn = Color(0xFFFFFFFF)

// ---- 分割线 ----
val BuyLaterDivider = Color(0xFFE5E5EA)

// ---- 8 状态色 ----
val StatusWant = Color(0xFF0A84FF)
val StatusCooling = Color(0xFF8B5CF6)
val StatusWaitPrice = Color(0xFFF59E0B)
val StatusWaitFestival = Color(0xFFEC4899)
val StatusMustBuy = Color(0xFF10B981)
val StatusMaybe = Color(0xFF8E8E93)
val StatusPurchased = Color(0xFF16A34A)
val StatusAbandoned = Color(0xFF9CA3AF)

// ---- 状态背景色（带 12% 透明度）----
fun statusBgColor(statusColor: Color): Color = statusColor.copy(alpha = 0.12f)

// ---- 语义色 ----
val BuyLaterSuccess = Color(0xFF16A34A)
val BuyLaterWarn = Color(0xFFEAB308)
val BuyLaterDanger = Color(0xFFDC2626)

// ---- 组件语义色 ----
val BuyLaterInputBorder = Color(0xFFD2D2D7)
val BuyLaterInputBg = Color(0xFFFBFBFD)
val BuyLaterCardBorder = Color(0xFFE8E8ED)
val BuyLaterOrange = Color(0xFFFF9500)
val BuyLaterGreen = Color(0xFF34C759)
val BuyLaterDestructive = Color(0xFFFF3B30)
