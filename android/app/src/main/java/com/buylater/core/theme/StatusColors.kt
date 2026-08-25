package com.buylater.core.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import com.buylater.domain.model.ProductStatus

/**
 * 状态色的主题映射：深浅色各一套，保证深色背景下的对比度。
 * domain 的 ProductStatus.color 已废弃，UI 需要状态色时一律从这里取。
 */
object StatusColors {
    private val light = mapOf(
        ProductStatus.CAPTURED to Color(0xFF0071E3),
        ProductStatus.COOLING to Color(0xFF7C3AED),
        ProductStatus.REVIEW_DUE to Color(0xFFB45309),
        ProductStatus.WAITING_PRICE to Color(0xFF0E7490),
        ProductStatus.WAITING_FESTIVAL to Color(0xFFBE185D),
        ProductStatus.READY_TO_BUY to Color(0xFF047857),
        ProductStatus.BOUGHT to Color(0xFF15803D),
        ProductStatus.ABANDONED to Color(0xFF6B7280),
    )

    /** 深色背景：同色相提亮，保证可读对比度 */
    private val darkMap = mapOf(
        ProductStatus.CAPTURED to Color(0xFF4DA3FF),
        ProductStatus.COOLING to Color(0xFFA78BFA),
        ProductStatus.REVIEW_DUE to Color(0xFFFBBF24),
        ProductStatus.WAITING_PRICE to Color(0xFF22D3EE),
        ProductStatus.WAITING_FESTIVAL to Color(0xFFF472B6),
        ProductStatus.READY_TO_BUY to Color(0xFF34D399),
        ProductStatus.BOUGHT to Color(0xFF4ADE80),
        ProductStatus.ABANDONED to Color(0xFF9CA3AF),
    )

    fun color(status: ProductStatus, dark: Boolean): Color =
        (if (dark) darkMap else light)[status] ?: Color.Gray
}

/** 在组合中取当前主题下的状态色 */
val ProductStatus.themedColor: Color
    @Composable @ReadOnlyComposable get() = StatusColors.color(this, LocalAppColors.current.isDark)
