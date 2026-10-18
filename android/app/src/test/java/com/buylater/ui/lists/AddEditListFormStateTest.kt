package com.buylater.ui.lists

import com.buylater.domain.model.ListSortRule
import com.buylater.domain.model.ShoppingList
import org.junit.Assert.*
import org.junit.Test

class AddEditListFormStateTest {

    private fun list(
        name: String = "双 11",
        colorHex: String = "0xFFC65F3A",
        budgetCap: Double? = 1000.0,
        sortRule: ListSortRule = ListSortRule.CREATED_DESC,
        description: String? = null,
    ) = ShoppingList("l1", name, colorHex, budgetCap, sortRule, description)

    @Test
    fun `新建时基线为空 且不算有改动`() {
        val form = AddEditListFormState.from(null)

        assertFalse(form.isEditing)
        assertFalse(form.hasInput())
        assertEquals(ListColorOptions.first().hex, form.colorHex)
        assertEquals(ListSortRule.CREATED_DESC, form.sortRule)
        assertNull(form.budgetCap)
        // 名称为空不能提交
        assertFalse(form.isSaveEnabled)
    }

    @Test
    fun `编辑时以清单当前值作基线 且不显示多余小数`() {
        val form = AddEditListFormState.from(list(budgetCap = 1000.0))

        assertTrue(form.isEditing)
        assertFalse(form.hasInput())
        assertEquals("1000", form.budgetText)
        assertTrue(form.isSaveEnabled)
    }

    @Test
    fun `改回原值后不再算有改动`() {
        val form = AddEditListFormState.from(list(name = "原名", description = "原描述"))

        val changed = form.copy(name = "新名", description = "新描述")
        assertTrue(changed.hasInput())

        val reverted = changed.copy(name = "原名", description = "原描述")
        assertFalse(reverted.hasInput())
    }

    @Test
    fun `基线与外部清单数据无关 只认打开那一刻的快照`() {
        // 弹窗打开后 DB 里的清单可能被外部改动（清单详情页支持这种场景）：
        // 表单状态持有自己的基线，不会因为拿到新的 ShoppingList 就判定"用户改过了"
        val form = AddEditListFormState.from(list(name = "原名称"))
        val externallyUpdated = list(name = "被外部改成了别的名字")

        assertFalse(form.hasInput())
        assertEquals("原名称", form.baseline.name)
        assertNotEquals(externallyUpdated.name, form.baseline.name)
    }

    @Test
    fun `预算输入非法时保留原文 给出错误 且不参与预览与保存`() {
        val form = AddEditListFormState.from(null).withBudgetInput("12.345")

        assertEquals("12.345", form.budgetText)
        assertEquals(AddEditListFormState.BUDGET_ERROR, form.budgetError)
        assertNull(form.budgetCap)
        assertNull(form.toInput().budgetCap)
    }

    @Test
    fun `预算输入合法时清除错误`() {
        val form = AddEditListFormState.from(null)
            .withBudgetInput("abc")
            .withBudgetInput("99.9")

        assertNull(form.budgetError)
        assertEquals(99.9, form.budgetCap!!, 0.0)
    }

    @Test
    fun `预算清空后视为未设置 但仍算改动`() {
        val form = AddEditListFormState.from(list(budgetCap = 500.0)).withBudgetInput("")

        assertEquals("", form.budgetText)
        assertNull(form.budgetError)
        assertNull(form.budgetCap)
        assertTrue(form.hasInput())
    }

    @Test
    fun `提交内容做 trim 与空值归一`() {
        val input = AddEditListFormState.from(null)
            .copy(
                name = "  双 11  ",
                colorHex = "0xFF5A7A6A",
                sortRule = ListSortRule.PRICE_ASC,
                description = "   ",
            )
            .toInput()

        assertEquals("双 11", input.name)
        assertEquals("0xFF5A7A6A", input.colorHex)
        assertEquals("price_asc", input.sortRuleId)
        assertNull(input.description)
        assertNull(input.budgetCap)
    }

    @Test
    fun `名称只有空格时不能保存`() {
        assertFalse(AddEditListFormState.from(null).copy(name = "   ").isSaveEnabled)
        assertTrue(AddEditListFormState.from(null).copy(name = "愿望单").isSaveEnabled)
    }
}
