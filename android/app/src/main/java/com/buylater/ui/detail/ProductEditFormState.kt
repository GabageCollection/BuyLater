package com.buylater.ui.detail

import com.buylater.core.util.parseReminderDate
import com.buylater.core.util.validatePriceInput
import com.buylater.domain.model.Priority
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.PurchaseIntent
import com.buylater.domain.model.toLocalDate
import com.buylater.domain.model.isTerminal
import com.buylater.domain.model.ProductStatus
import com.buylater.core.util.isValidProductLink
import java.time.Instant

internal data class ProductEditFormState(
    val title: String,
    val reason: String,
    val categoryId: String,
    val priority: Priority,
    val currentPrice: String,
    val targetPrice: String,
    val festivalId: String?,
    val reminderDate: String,
    val platform: String,
    val url: String,
    val note: String,
    val listIds: List<String> = emptyList(),
    val tags: String = "",
    val seriesName: String = "",
    val coolingDays: Int? = null,
    val coolingChanged: Boolean = false,
    val festivalDate: String? = null,
    val intent: PurchaseIntent = PurchaseIntent.WANT,
) {
    val currentPriceError: String? get() = priceError(currentPrice)
    val targetPriceError: String? get() = priceError(targetPrice)
    val urlError: String? get() = if (url.isBlank() || isValidProductLink(url)) null else "请填写完整的 http 或 https 商品链接"
    val canSave: Boolean
        get() = title.isNotBlank() && currentPriceError == null && targetPriceError == null && urlError == null

    fun applyTo(product: Product, now: Instant = Instant.now()): Product {
        require(canSave)
        val normalizedCategoryId = if (categoryId.startsWith("custom_")) {
            val trimmed = categoryId.removePrefix("custom_").trim()
            if (trimmed.isEmpty()) ProductCategory.OTHER.id else "custom_$trimmed"
        } else {
            categoryId
        }
        return product.copy(
            title = title.trim(),
            intent = intent,
            reason = reason.trim().ifEmpty { null },
            categoryId = normalizedCategoryId,
            priority = priority,
            currentPrice = currentPrice.toDoubleOrNull(),
            targetPrice = targetPrice.toDoubleOrNull(),
            festivalId = festivalId,
            reminderDate = reminderDate.takeIf { it.isNotBlank() }?.let(::parseReminderDate),
            platform = platform.trim().ifEmpty { null },
            url = url.trim().ifEmpty { null },
            note = note.trim().ifEmpty { null },
            listIds = listIds,
            tags = tags.split(',', '，').map { it.trim() }.filter { it.isNotBlank() }.distinct(),
            seriesName = seriesName.trim().ifEmpty { null },
            festivalDate = if (festivalId == null) null else festivalDate,
            coolingStartAt = if (coolingChanged && !product.isTerminal()) coolingDays?.let { now } else product.coolingStartAt,
            coolingEndAt = if (coolingChanged && !product.isTerminal()) coolingDays?.let { now.plusSeconds(it * 86_400L) } else product.coolingEndAt,
            status = if (coolingChanged && !product.isTerminal()) {
                if (coolingDays == null) ProductStatus.CAPTURED else ProductStatus.COOLING
            } else product.status,
        )
    }

    companion object {
        fun from(product: Product) = ProductEditFormState(
            title = product.title,
            reason = product.reason.orEmpty(),
            categoryId = product.categoryId,
            priority = product.priority,
            currentPrice = product.currentPrice?.let { com.buylater.core.util.formatEventPrice(it) }.orEmpty(),
            targetPrice = product.targetPrice?.let { com.buylater.core.util.formatEventPrice(it) }.orEmpty(),
            festivalId = product.festivalId,
            reminderDate = product.reminderDate?.toLocalDate()?.toString().orEmpty(),
            platform = product.platform.orEmpty(),
            url = product.url.orEmpty(),
            note = product.note.orEmpty(),
            listIds = product.listIds,
            tags = product.tags.joinToString(", "),
            seriesName = product.seriesName.orEmpty(),
            festivalDate = product.festivalDate,
            intent = product.intent,
        )

        private fun priceError(value: String): String? =
            if (validatePriceInput(value) == null ||
                (value.isNotBlank() && value.toDoubleOrNull()?.isFinite() != true)
            ) "只能输入数字，最多两位小数" else null
    }
}
