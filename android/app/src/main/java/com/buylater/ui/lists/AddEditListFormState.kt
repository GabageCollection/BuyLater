package com.buylater.ui.lists

import com.buylater.core.util.formatEventPrice
import com.buylater.core.util.validatePriceInput
import com.buylater.domain.model.ListSortRule
import com.buylater.domain.model.ShoppingList

/**
 * 创建/编辑清单表单的不可变状态。
 *
 * [Baseline] 在弹窗打开时**快照一次**，而不是每次重组都从入参 `list` 重算：
 * 清单详情页的编辑弹窗支持"打开期间 DB 里的清单仍可能被更新"
 * （见 `ListDetailViewModel` 对瞬态 UI 字段的处理），若基线跟着漂移，
 * 用户什么都没改也会被判定为"有未保存内容"而弹出放弃确认。
 *
 * 纯 Kotlin、不依赖 Compose，便于单测（见 `AddEditListFormStateTest`）。
 */
data class AddEditListFormState(
    val isEditing: Boolean,
    val baseline: Baseline,
    val name: String,
    val colorHex: String,
    val budgetText: String = "",
    val budgetError: String? = null,
    val sortRule: ListSortRule = ListSortRule.CREATED_DESC,
    val description: String = "",
) {
    /** 打开弹窗那一刻的值，用于判断"用户是否真的改过" */
    data class Baseline(
        val name: String,
        val colorHex: String,
        val budgetText: String,
        val sortRule: ListSortRule,
        val description: String,
    )

    /** 任一字段与基线不同即视为有未保存内容（预算输入非法同样算改过） */
    fun hasInput(): Boolean =
        name != baseline.name ||
            colorHex != baseline.colorHex ||
            budgetText != baseline.budgetText ||
            sortRule != baseline.sortRule ||
            description != baseline.description

    /** 名称必填、预算无格式错误、且不在保存中时才允许提交 */
    val isSaveEnabled: Boolean
        get() = name.isNotBlank() && budgetError == null

    /**
     * 通过校验的预算值；输入非法或为空时为 null。
     * 预览卡片与保存都取它，避免把非法输入当作有效金额展示或入库。
     */
    val budgetCap: Double?
        get() = budgetText.takeIf { budgetError == null && it.isNotBlank() }?.toDoubleOrNull()

    /**
     * 预算输入：只允许数字与最多两位小数（与添加商品流程共用 `validatePriceInput`）。
     * 非法时回显原始输入并给出错误提示，让用户看到自己输的内容。
     */
    fun withBudgetInput(input: String): AddEditListFormState {
        val validated = validatePriceInput(input)
        return copy(
            budgetText = validated ?: input,
            budgetError = if (validated == null && input.isNotBlank()) BUDGET_ERROR else null,
        )
    }

    /** 归一化后的提交内容：名称/描述 trim，空描述转为 null */
    fun toInput(): AddEditListInput = AddEditListInput(
        name = name.trim(),
        colorHex = colorHex,
        budgetCap = budgetCap,
        sortRuleId = sortRule.id,
        description = description.trim().takeIf { it.isNotBlank() },
    )

    companion object {
        const val BUDGET_ERROR = "请输入有效的预算金额（如 500 或 99.9）"

        /** 用清单当前值构造表单：新建（list == null）时给出默认值与空基线 */
        fun from(list: ShoppingList?): AddEditListFormState {
            val baseline = Baseline(
                name = list?.name ?: "",
                colorHex = list?.colorHex ?: ListColorOptions.first().hex,
                // 1000.0 这类整值不要显示成 "1000.0"
                budgetText = list?.budgetCap?.let(::formatEventPrice) ?: "",
                sortRule = list?.sortRule ?: ListSortRule.CREATED_DESC,
                description = list?.description ?: "",
            )
            return AddEditListFormState(
                isEditing = list != null,
                baseline = baseline,
                name = baseline.name,
                colorHex = baseline.colorHex,
                budgetText = baseline.budgetText,
                sortRule = baseline.sortRule,
                description = baseline.description,
            )
        }
    }
}

/** 提交给 `AddEditListSheet.onSave` 的归一化内容 */
data class AddEditListInput(
    val name: String,
    val colorHex: String,
    val budgetCap: Double?,
    val sortRuleId: String,
    val description: String?,
)
