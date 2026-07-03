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
    fun getActiveStatus(): String? = prefs.getString(KEY_ACTIVE_STATUS, null)

    fun saveActivePriority(priority: String?) = prefs.edit {
        if (priority != null) putString(KEY_ACTIVE_PRIORITY, priority) else remove(KEY_ACTIVE_PRIORITY)
    }
    fun getActivePriority(): String? = prefs.getString(KEY_ACTIVE_PRIORITY, null)

    fun saveActivePriceRange(range: String) = prefs.edit { putString(KEY_ACTIVE_PRICE_RANGE, range) }
    fun getActivePriceRange(): String = prefs.getString(KEY_ACTIVE_PRICE_RANGE, "ALL") ?: "ALL"

    fun saveActiveFestival(festivalId: String?) = prefs.edit {
        if (festivalId != null) putString(KEY_ACTIVE_FESTIVAL, festivalId) else remove(KEY_ACTIVE_FESTIVAL)
    }
    fun getActiveFestival(): String? = prefs.getString(KEY_ACTIVE_FESTIVAL, null)

    companion object {
        private const val PREFS_NAME = "wishlist_filter_prefs"
        private const val KEY_SELECTED_TAB = "selected_tab"
        private const val KEY_QUICK_TAG = "quick_tag"
        private const val KEY_SELECTED_LIST_IDS = "selected_list_ids"
        private const val KEY_ACTIVE_STATUS = "active_status"
        private const val KEY_ACTIVE_PRIORITY = "active_priority"
        private const val KEY_ACTIVE_PRICE_RANGE = "active_price_range"
        private const val KEY_ACTIVE_FESTIVAL = "active_festival"
    }
}
