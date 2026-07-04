package com.buylater.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * 返回商品在当前时间下的有效状态。
 *
 * 注意：此函数不修改数据库，仅用于展示层判断。
 * cooling 到期后会表现为 review_due，但不会自动写库。
 */
fun getProductStatus(product: Product, now: Instant = Instant.now()): ProductStatus {
    // 终态不变
    if (product.status == ProductStatus.BOUGHT || product.status == ProductStatus.ABANDONED) {
        return product.status
    }

    // COOLING 状态检查
    if (product.status == ProductStatus.COOLING) {
        val coolingEndAt = product.coolingEndAt
        if (coolingEndAt == null || coolingEndAt.isAfter(now)) {
            return ProductStatus.COOLING
        }
        return ProductStatus.REVIEW_DUE
    }

    // reminderDate 检查
    val reminderDate = product.reminderDate
    if (reminderDate != null && !reminderDate.isAfter(now)) {
        return ProductStatus.REVIEW_DUE
    }

    return product.status
}

/**
 * 判断商品是否处于终态。
 */
fun Product.isTerminal(): Boolean {
    return status == ProductStatus.BOUGHT || status == ProductStatus.ABANDONED
}

/**
 * 判断商品是否已达到购买条件（但不一定状态是 ready_to_buy）。
 */
fun Product.isReadyConditionMet(now: Instant = Instant.now(), festivals: List<ShoppingFestival> = PRESET_FESTIVALS): Boolean {
    // 终态返回 false
    if (isTerminal()) return false

    // 价格达到目标
    if (isPriceReached) return true

    // 提醒日期已到
    val reminderDate = this.reminderDate
    if (reminderDate != null && !reminderDate.isAfter(now)) return true

    // 购物节日期已到
    val festivalId = this.festivalId
    if (festivalId != null) {
        val festival = festivals.find { it.id == festivalId }
        if (festival != null) {
            val festivalDate = LocalDate.parse(festival.date)
            val today = LocalDate.ofInstant(now, ZoneId.systemDefault())
            if (!festivalDate.isAfter(today)) return true
        }
    }

    // COOLING 到期
    if (status == ProductStatus.COOLING && coolingEndAt != null && !coolingEndAt.isAfter(now)) return true

    return false
}
