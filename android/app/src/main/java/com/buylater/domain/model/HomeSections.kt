package com.buylater.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * 首页各区块数据组装结果。
 */
data class HomeSections(
    val headerTitle: String,
    val thisWeekReview: List<Product>,
    val thisWeekDecision: List<Product>,
    val inCooling: List<Product>,
    val upcomingFestivals: List<FestivalSummary>,
    val decisionReview: DecisionReview,
    val recent: List<Product>,
)

/**
 * 购物节摘要信息，包含节日本身及关联商品。
 */
data class FestivalSummary(
    val festival: ShoppingFestival,
    val products: List<Product>,
    val totalCount: Int,
)

/**
 * 决策复盘统计。
 */
data class DecisionReview(
    val boughtCount: Int,
    val abandonedCount: Int,
    val stillWaitingCount: Int,
)

/**
 * 根据商品列表和购物节列表组装首页各区块数据。
 *
 * @param products 全部商品列表
 * @param festivals 全部购物节列表
 * @param now 当前时间，默认为系统当前时间
 */
fun getHomeSections(
    products: List<Product>,
    festivals: List<ShoppingFestival>,
    now: Instant = Instant.now()
): HomeSections {
    // 计算每个商品所属的智能分组
    val productGroups = products.associateWith { getSmartGroups(it, now) }

    // 按分组收集商品，并按 updatedAt 倒序排列
    val thisWeekReview = productGroups
        .filter { (_, groups) -> SmartGroup.THIS_WEEK_REVIEW in groups }
        .keys
        .sortedByDescending { it.updatedAt }

    val thisWeekDecision = productGroups
        .filter { (_, groups) -> SmartGroup.THIS_WEEK_DECISION in groups }
        .keys
        .sortedByDescending { it.updatedAt }

    val inCooling = productGroups
        .filter { (_, groups) -> SmartGroup.IN_COOLING in groups }
        .keys
        .sortedByDescending { it.updatedAt }

    val recent = productGroups
        .filter { (_, groups) -> SmartGroup.RECENT in groups }
        .keys
        .sortedByDescending { it.updatedAt }

    // 顶部主文案
    val headerTitle = when {
        thisWeekDecision.isNotEmpty() -> "有 ${thisWeekDecision.size} 件东西等你复盘"
        thisWeekReview.isNotEmpty() -> "本周有 ${thisWeekReview.size} 件东西值得再想想"
        else -> "暂时没有需要处理的想法"
    }

    // 快到了的购物节：未来7天内（含今天）且有绑定商品的购物节
    val today = LocalDate.ofInstant(now, ZoneId.systemDefault())
    val upcomingFestivals = festivals
        .filter { getDaysUntil(it.date, today) in 0..7 }
        .map { festival ->
            val festivalProducts = products
                .filter { it.festivalId == festival.id }
                .sortedByDescending { it.updatedAt }
            FestivalSummary(
                festival = festival,
                products = festivalProducts,
                totalCount = festivalProducts.size
            )
        }
        .filter { it.totalCount > 0 }
        .sortedBy { getDaysUntil(it.festival.date, today) }

    // 决策复盘统计
    val boughtCount = products.count { it.status == ProductStatus.BOUGHT }
    val abandonedCount = products.count { it.status == ProductStatus.ABANDONED }
    val stillWaitingCount = products.count { !it.isTerminal() }

    return HomeSections(
        headerTitle = headerTitle,
        thisWeekReview = thisWeekReview,
        thisWeekDecision = thisWeekDecision,
        inCooling = inCooling,
        upcomingFestivals = upcomingFestivals,
        decisionReview = DecisionReview(
            boughtCount = boughtCount,
            abandonedCount = abandonedCount,
            stillWaitingCount = stillWaitingCount
        ),
        recent = recent,
    )
}
