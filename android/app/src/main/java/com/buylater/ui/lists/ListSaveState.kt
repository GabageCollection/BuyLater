package com.buylater.ui.lists

/**
 * 清单表单的保存状态：新建（[ListsViewModel]）与编辑（[ListDetailViewModel]）共用。
 *
 * 存在的意义是让弹窗能表达"保存中 / 保存失败"：此前写入异常会直接被协程抛出，
 * 轻则弹窗静默关闭、清单没建出来，重则崩溃。
 */
data class ListSaveState(
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val error: String? = null,
) {
    companion object {
        /** 写入失败时的兜底文案，与添加商品流程的措辞保持一致 */
        const val SAVE_ERROR = "保存失败，请重试"
    }
}
