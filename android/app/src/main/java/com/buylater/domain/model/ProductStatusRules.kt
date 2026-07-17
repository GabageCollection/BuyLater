package com.buylater.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * 返回商品在当前时间下的有效状态（用于展示层）。
 *
 * 注意：此函数不修改数据库，仅用于展示层判断。
 */
fun getProductStatus(product: Product, now: Instant = Instant.now()): ProductStatus {
    // 终态不变
    if (product.status == ProductStatus.BOUGHT || product.status == ProductStatus.ABANDONED) {
        return product.status
    }

    // 任一购买条件已达成 → 可购买（优先于 COOLING 分支，与持久层 computePersistentStatus 保持一致）
    if (product.isReadyConditionMet(now)) return ProductStatus.READY_TO_BUY

    // COOLING 状态检查：到期后进入待复盘状态
    if (product.status == ProductStatus.COOLING) {
        val coolingEndAt = product.coolingEndAt
        if (coolingEndAt == null || coolingEndAt.isAfter(now)) {
            return ProductStatus.COOLING
        }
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
    if (status == ProductStatus.COOLING && coolingEndAt != null && !coolingEndAt.isAfter(now)) return false

    return false
}

/**
 * 计算商品应持久化到数据库的状态。
 *
 * 规则：
 * 1. 终态不变；
 * 2. 任一购买条件已达成 → READY_TO_BUY；
 * 3. 裸等待自持：已是 WAITING_PRICE/WAITING_FESTIVAL 但未设置对应条件 → 保持原状态；
 * 4. 设置了目标价但尚未达成 → WAITING_PRICE；
 * 5. 设置了购物节但尚未到达 → WAITING_FESTIVAL；
 * 6. 设置了冷静期且未到期 → COOLING；
 * 7. 否则保持/恢复为 CAPTURED。
 *
 * 用于新增/编辑商品时确定初始状态，也用于后台任务刷新。
 */
fun computePersistentStatus(
    product: Product,
    now: Instant = Instant.now(),
    festivals: List<ShoppingFestival> = PRESET_FESTIVALS,
): ProductStatus {
    // 终态不变
    if (product.isTerminal()) return product.status

    // 待复盘是等待用户决策的稳态，只有用户显式动作才能离开
    if (product.status == ProductStatus.REVIEW_DUE) return ProductStatus.REVIEW_DUE

    // 任一购买条件达成 → READY_TO_BUY（优先于 COOLING 分支，与展示层 getProductStatus 保持一致）
    if (product.isReadyConditionMet(now, festivals)) return ProductStatus.READY_TO_BUY

    // COOLING 到期 → 待复盘
    val coolingEndAt = product.coolingEndAt
    if (product.status == ProductStatus.COOLING && coolingEndAt != null && !coolingEndAt.isAfter(now)) {
        return ProductStatus.REVIEW_DUE
    }

    // 裸等待是用户显式选择的稳态：未设置对应条件时保持等待状态，
    // 否则每日刷新会把它们打回 CAPTURED（有对应条件时走下面的正常规则）
    if (product.status == ProductStatus.WAITING_PRICE && product.targetPrice == null) {
        return ProductStatus.WAITING_PRICE
    }
    if (product.status == ProductStatus.WAITING_FESTIVAL && product.festivalId == null) {
        return ProductStatus.WAITING_FESTIVAL
    }

    // 设置了冷静期且未到期 → COOLING
    if (coolingEndAt != null && coolingEndAt.isAfter(now)) {
        return ProductStatus.COOLING
    }

    // 设置了目标价但尚未达成 → WAITING_PRICE
    if (product.targetPrice != null && !product.isPriceReached) {
        return ProductStatus.WAITING_PRICE
    }

    // 设置了购物节但尚未到达 → WAITING_FESTIVAL
    val festivalId = product.festivalId
    if (festivalId != null) {
        val festival = festivals.find { it.id == festivalId }
        if (festival != null) {
            val festivalDate = LocalDate.parse(festival.date)
            val today = LocalDate.ofInstant(now, ZoneId.systemDefault())
            if (festivalDate.isAfter(today)) {
                return ProductStatus.WAITING_FESTIVAL
            }
        }
    }

    return ProductStatus.CAPTURED
}
