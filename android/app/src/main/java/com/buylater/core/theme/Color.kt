package com.buylater.core.theme

import androidx.compose.ui.graphics.Color

// ---- 表面 ----
val BuyLaterBg = Color(0xFFFFFFFF)
val BuyLaterSurface = Color(0xFFF5F5F7)
val BuyLaterSurfaceWarm = Color(0xFFFBFBFD)

// ---- 前景文字 ----
val BuyLaterFg = Color(0xFF1D1D1F)
val BuyLaterFg2 = Color(0xFF424245)
val BuyLaterMuted = Color(0xFF6E6E73)
val BuyLaterMeta = Color(0xFF86868B)

// ---- 强调色 ----
val BuyLaterAccent = Color(0xFF0071E3)
val BuyLaterAccentOn = Color(0xFFFFFFFF)

// ---- 8 状态色 ----
val StatusWant = Color(0xFF0071E3)
val StatusCooling = Color(0xFF8B5CF6)
val StatusWaitPrice = Color(0xFFF59E0B)
val StatusWaitFestival = Color(0xFFEC4899)
val StatusMustBuy = Color(0xFF10B981)
val StatusMaybe = Color(0xFF6E6E73)
val StatusPurchased = Color(0xFF16A34A)
val StatusAbandoned = Color(0xFF9CA3AF)

// ---- 状态背景色（带 12% 透明度）----
fun statusBgColor(statusColor: Color): Color = statusColor.copy(alpha = 0.12f)

// ---- 语义色 ----
val BuyLaterSuccess = Color(0xFF16A34A)
val BuyLaterWarn = Color(0xFFEAB308)
val BuyLaterDanger = Color(0xFFDC2626)
