package com.buylater.domain.model

import java.time.Instant
import java.time.LocalDate

fun Product.isTerminal(): Boolean = status == ProductStatus.BOUGHT || status == ProductStatus.ABANDONED
fun Product.isActive(): Boolean = !isTerminal()

fun getProductStatus(
    product: Product,
    now: Instant = Instant.now(),
    festivals: List<ShoppingFestival> = PRESET_FESTIVALS,
): ProductStatus = computePersistentStatus(product, now, festivals)

fun List<Product>.withEffectiveStatus(
    now: Instant = Instant.now(),
    festivals: List<ShoppingFestival> = PRESET_FESTIVALS,
): List<Product> = map { it.copy(status = getProductStatus(it, now, festivals)) }

/** A removed festival never triggers a reminder. New bindings pin a particular occurrence. */
fun Product.boundFestivalDate(
    festivals: List<ShoppingFestival>,
    now: Instant = Instant.now(),
): LocalDate? {
    val festival = festivals.find { it.id == festivalId } ?: return null
    festivalDate?.let { return runCatching { LocalDate.parse(it) }.getOrNull() }
    val current = runCatching { LocalDate.parse(festival.date) }.getOrNull() ?: return null
    // Legacy records have no pinned occurrence. Only apply rollover protection to an
    // unmodified preset, never to a custom date or an absent/deleted festival.
    val preset = getUpcomingPresetFestivals(now.toLocalDate()).find { it.id == festival.id }
    if (preset?.date == festival.date) {
        return getUpcomingPresetFestivals(createdAt.toLocalDate())
            .find { it.id == festival.id }?.date?.let(LocalDate::parse) ?: current
    }
    return current
}

fun Product.isReadyConditionMet(
    now: Instant = Instant.now(),
    festivals: List<ShoppingFestival> = PRESET_FESTIVALS,
): Boolean = !isTerminal() && (
    isPriceReached || reminderDate?.let { !it.isAfter(now) } == true ||
        boundFestivalDate(festivals, now)?.let { !it.isAfter(now.toLocalDate()) } == true
    )

/** Explicit cooling and a pending review outrank an already-satisfied condition. */
fun computePersistentStatus(
    product: Product,
    now: Instant = Instant.now(),
    festivals: List<ShoppingFestival> = PRESET_FESTIVALS,
): ProductStatus {
    if (product.isTerminal()) return product.status
    if (product.status == ProductStatus.COOLING) {
        return if (product.coolingEndAt == null || !product.coolingEndAt.isAfter(now)) {
            ProductStatus.REVIEW_DUE
        } else ProductStatus.COOLING
    }
    if (product.coolingEndAt?.isAfter(now) == true) return ProductStatus.COOLING
    if (product.status == ProductStatus.REVIEW_DUE) return ProductStatus.REVIEW_DUE
    if (product.isReadyConditionMet(now, festivals)) return ProductStatus.READY_TO_BUY
    if (product.targetPrice != null) return ProductStatus.WAITING_PRICE
    if (product.boundFestivalDate(festivals, now) != null) return ProductStatus.WAITING_FESTIVAL
    if (product.reminderDate?.isAfter(now) == true) return ProductStatus.WAITING_DATE
    // Legacy explicit waits remain editable; new UI always opens a condition form.
    if (product.status == ProductStatus.WAITING_PRICE && product.targetPrice == null) return product.status
    if (product.status == ProductStatus.WAITING_FESTIVAL && product.festivalId == null) return product.status
    return ProductStatus.CAPTURED
}
