package com.buylater.domain.model

import java.time.Instant

/**
 * 商品的两层决策分区结果：本周需决策 + 其余商品。
 * [decision] 与 [rest] 按商品 ID 互斥；决策组可购买优先、组内按 createdAt 升序，其余按 createdAt 倒序。
 */
data class DecisionPartition(val decision: List<Product>, val rest: List<Product>)

/**
 * 把商品划分为"本周需决策"与"其余"两层。
 *
 * 只有有效状态为 REVIEW_DUE 或 READY_TO_BUY 的商品进入决策分区；终态不进入。
 * READY_TO_BUY 优先，组内按创建时间升序；其余商品按创建时间倒序。
 * [festivals] 参数保留用于兼容现有调用方。
 */
fun partitionDecisionDue(
    products: List<Product>,
    now: Instant = Instant.now(),
    festivals: List<ShoppingFestival> = PRESET_FESTIVALS,
): DecisionPartition {
    val decision = products.filter {
        val status = it.status
        status == ProductStatus.REVIEW_DUE || status == ProductStatus.READY_TO_BUY
    }.sortedWith(
        compareBy<Product> { if (it.status == ProductStatus.READY_TO_BUY) 0 else 1 }
            .thenBy { it.createdAt },
    )
    val decisionIds = decision.mapTo(hashSetOf()) { it.id }
    val rest = products.filterNot { it.id in decisionIds }.sortedByDescending { it.createdAt }
    return DecisionPartition(decision = decision, rest = rest)
}

/**
 * 同上分区，但用 [order] 重新排列两组内的商品。
 *
 * 清单详情页支持用户自选排序规则（价格、优先级等），若沿用 [partitionDecisionDue] 的
 * 默认顺序，"本周需决策"组内会丢掉清单的排序规则，同一清单里出现两段互不相干的排列。
 * 传入清单的 [ListSortRule.sort] 后，分组仍在，但组内顺序与用户的清单设置一致。
 *
 * 调用方应传入已经按 [order] 排好序的 [products]，本函数只做稳定分区与组内重排。
 */
fun partitionDecisionDueWith(
    products: List<Product>,
    order: (List<Product>) -> List<Product>,
    now: Instant = Instant.now(),
    festivals: List<ShoppingFestival> = PRESET_FESTIVALS,
): DecisionPartition {
    val partition = partitionDecisionDue(products, now, festivals)
    return DecisionPartition(
        decision = order(partition.decision),
        rest = order(partition.rest),
    )
}
