package com.buylater.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * 想买清单筛选状态持久化
 */
class FilterPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveSelectedTab(tab: String) = prefs.edit { putString(KEY_SELECTED_TAB, tab) }
    fun getSelectedTab(): String = prefs.getString(KEY_SELECTED_TAB, "LISTS") ?: "LISTS"

    fun saveQuickTag(tag: String) = prefs.edit { putString(KEY_QUICK_TAG, tag) }
    fun getQuickTag(): String = prefs.getString(KEY_QUICK_TAG, "ALL") ?: "ALL"

    fun saveSelectedListIds(ids: Set<String>) = prefs.edit { putStringSet(KEY_SELECTED_LIST_IDS, ids) }
    fun getSelectedListIds(): Set<String> = prefs.getStringSet(KEY_SELECTED_LIST_IDS, emptySet()) ?: emptySet()

    fun saveActiveStatus(status: String?) = prefs.edit {
        if (status != null) putString(KEY_ACTIVE_STATUS, status) else remove(KEY_ACTIVE_STATUS)
    }
    fun getActiveStatus(): String? = prefs.getString(KEY_ACTIVE_STATUS, null)?.let { migrateStatusId(it) }

    fun saveActivePriority(priority: String?) = prefs.edit {
        if (priority != null) putString(KEY_ACTIVE_PRIORITY, priority) else remove(KEY_ACTIVE_PRIORITY)
    }
    fun getActivePriority(): String? = prefs.getString(KEY_ACTIVE_PRIORITY, null)?.let { migratePriorityId(it) }

    fun saveActivePriceRange(range: String) = prefs.edit { putString(KEY_ACTIVE_PRICE_RANGE, range) }
    fun getActivePriceRange(): String = prefs.getString(KEY_ACTIVE_PRICE_RANGE, "ALL") ?: "ALL"

    fun saveActiveFestival(festivalId: String?) = prefs.edit {
        if (festivalId != null) putString(KEY_ACTIVE_FESTIVAL, festivalId) else remove(KEY_ACTIVE_FESTIVAL)
    }
    fun getActiveFestival(): String? = prefs.getString(KEY_ACTIVE_FESTIVAL, null)

    /** 清空全部筛选偏好（设置页"重置筛选偏好"入口；不影响商品数据和应用设置） */
    fun clearAll() = prefs.edit { clear() }

    companion object {
        private const val PREFS_NAME = "wishlist_filter_prefs"
        private const val KEY_SELECTED_TAB = "selected_tab"
        private const val KEY_QUICK_TAG = "quick_tag"
        private const val KEY_SELECTED_LIST_IDS = "selected_list_ids"
        private const val KEY_ACTIVE_STATUS = "active_status"
        private const val KEY_ACTIVE_PRIORITY = "active_priority"
        private const val KEY_ACTIVE_PRICE_RANGE = "active_price_range"
        private const val KEY_ACTIVE_FESTIVAL = "active_festival"

        /**
         * 兼容旧版状态 id：want/purchased/pending 等映射到新 id。
         */
        private fun migrateStatusId(id: String): String = when (id) {
            "want" -> "captured"
            "pending" -> "review_due"
            "pending_decision" -> "review_due"
            "purchased" -> "bought"
            else -> id
        }

        /**
         * 兼容旧版优先级 id（如有变化）。
         */
        private fun migratePriorityId(id: String): String = id
    }
}
