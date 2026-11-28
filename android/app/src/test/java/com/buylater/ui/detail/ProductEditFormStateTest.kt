package com.buylater.ui.detail

import com.buylater.domain.model.ProductStatus
import com.buylater.testing.product
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class ProductEditFormStateTest {
    @Test fun unchangedStateRoundTripsAndPreservesHiddenFields() {
        val original = product(
            reason = "出差要用",
            categoryId = "custom_相机",
            status = ProductStatus.BOUGHT,
            tags = listOf("旅行"),
            seriesName = "随身装备",
            listIds = listOf("l1", "l2"),
            coolingStartAt = Instant.parse("2026-01-01T00:00:00Z"),
            coolingEndAt = Instant.parse("2026-01-08T00:00:00Z"),
            purchasedAt = Instant.parse("2026-01-10T00:00:00Z"),
            purchasedPrice = 199.0,
            currentPrice = 299.99,
            targetPrice = 199.0,
            festivalId = "custom_1",
            platform = "京东",
            url = "https://example.com",
            note = "黑色",
        )
        assertEquals(original, ProductEditFormState.from(original).applyTo(original))
    }

    @Test fun editsReasonAndTrimsOptionalText() {
        val original = product()
        val updated = ProductEditFormState.from(original).copy(
            title = "  新名称  ",
            reason = "  现在不急  ",
            platform = "  京东 ",
            url = " https://example.com ",
            note = "  等一等 ",
        ).applyTo(original)
        assertEquals("新名称", updated.title)
        assertEquals("现在不急", updated.reason)
        assertEquals("京东", updated.platform)
        assertEquals("https://example.com", updated.url)
        assertEquals("等一等", updated.note)
    }

    @Test fun optionalValuesCanBeCleared() {
        val original = product(
            reason = "旧理由", currentPrice = 100.0, targetPrice = 80.0,
            reminderDate = Instant.parse("2026-11-01T00:00:00Z"),
            festivalId = "f1", platform = "京东", url = "https://example.com", note = "旧备注",
        )
        val updated = ProductEditFormState.from(original).copy(
            reason = " ", currentPrice = "", targetPrice = "", reminderDate = "",
            festivalId = null, platform = " ", url = "", note = "",
        ).applyTo(original)
        assertNull(updated.reason)
        assertNull(updated.currentPrice)
        assertNull(updated.targetPrice)
        assertNull(updated.festivalId)
        assertNull(updated.reminderDate)
        assertNull(updated.platform)
        assertNull(updated.url)
        assertNull(updated.note)
    }

    @Test fun nameIsTheOnlyRequiredField() {
        val state = ProductEditFormState.from(product())
        assertTrue(state.canSave)
        assertFalse(state.copy(title = " \n ").canSave)
        assertTrue(state.copy(currentPrice = "0", targetPrice = "199.99").canSave)
    }

    @Test fun invalidPriceIsKeptForCorrectionAndBlocksSave() {
        val state = ProductEditFormState.from(product())
        listOf(".", "-1", "12.345", "abc", "9".repeat(400)).forEach { input ->
            val invalid = state.copy(currentPrice = input)
            assertEquals(input, invalid.currentPrice)
            assertNotNull(invalid.currentPriceError)
            assertFalse(invalid.canSave)
            assertFalse(state.copy(targetPrice = input).canSave)
        }
    }

    @Test fun revertingAllChangesRestoresBaselineEquality() {
        val initial = ProductEditFormState.from(product(reason = "旅行"))
        assertNotEquals(initial, initial.copy(reason = ""))
        assertEquals(initial, initial.copy(reason = "").copy(reason = "旅行"))
    }

    @Test fun customCategoryTrimsWhitespaceAndFallsBackWhenBlank() {
        val original = product()
        val trimmed = ProductEditFormState.from(original).copy(categoryId = "custom_  桌游 配件  ").applyTo(original)
        assertEquals("custom_桌游 配件", trimmed.categoryId)

        val blank = ProductEditFormState.from(original).copy(categoryId = "custom_   ").applyTo(original)
        assertEquals("other", blank.categoryId)
    }
}
