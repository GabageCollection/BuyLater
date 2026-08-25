package com.buylater.domain.model

import java.time.Instant

/**
 * 购物节商品聚合条目
 */
data class FestivalProductEntry(
    val festival: ShoppingFestival,
    val products: List<Product>,
    val totalCount: Int,
    val boughtCount: Int,
    val abandonedCount: Int,
    val waitingCount: Int,
)

/**
 * 将商品按购物节聚合。
 *
 * @param products 商品列表
 * @param festivals 购物节列表（返回结果将包含所有传入的购物节）
 * @param now 当前时间（仅用于签名，实际逻辑不依赖 now）
 * @return 按购物节日期升序排列的聚合列表
 */
@Suppress("UNUSED_PARAMETER") // now 保留在签名中：外部调用方与测试均按此 API 传参，逻辑本身不依赖当前时间
fun getFestivalProductMap(
    products: List<Product>,
    festivals: List<ShoppingFestival>,
    now: Instant = Instant.now()
): List<FestivalProductEntry> {
    if (festivals.isEmpty()) return emptyList()

    // 按 festivalId 分组商品
    val productMap = products.groupBy { it.festivalId }

    return festivals
        .sortedBy { it.date }
        .map { festival ->
            val festivalProducts = productMap[festival.id] ?: emptyList()
            val sortedProducts = festivalProducts.sortedByDescending { it.updatedAt }

            val totalCount = festivalProducts.size
            val boughtCount = festivalProducts.count { it.status == ProductStatus.BOUGHT }
            val abandonedCount = festivalProducts.count { it.status == ProductStatus.ABANDONED }
            val waitingCount = festivalProducts.count { !it.isTerminal() }

            FestivalProductEntry(
                festival = festival,
                products = sortedProducts,
                totalCount = totalCount,
                boughtCount = boughtCount,
                abandonedCount = abandonedCount,
                waitingCount = waitingCount
            )
        }
}
