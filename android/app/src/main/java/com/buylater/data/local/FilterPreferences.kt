package com.buylater.data.local

import android.content.Context
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

/** 旧版 SharedPreferences 文件名，用于一次性迁移到 DataStore */
private const val LEGACY_PREFS_NAME = "wishlist_filter_prefs"

private val Context.filterDataStore by preferencesDataStore(
    name = "wishlist_filters",
    produceMigrations = { context ->
        listOf(SharedPreferencesMigration(context, LEGACY_PREFS_NAME))
    },
)

/**
 * 想买清单筛选状态持久化（DataStore）。
 * 首次读取时自动从旧版 SharedPreferences（wishlist_filter_prefs）迁移已有值。
 */
class FilterPreferences(private val context: Context) {
    private val dataStore get() = context.filterDataStore

    suspend fun saveSelectedTab(tab: String) {
        dataStore.edit { it[KEY_SELECTED_TAB] = tab }
    }

    suspend fun getSelectedTab(): String = dataStore.data.first()[KEY_SELECTED_TAB] ?: "LISTS"

    suspend fun saveQuickTag(tag: String) {
        dataStore.edit { it[KEY_QUICK_TAG] = tag }
    }

    suspend fun getQuickTag(): String = dataStore.data.first()[KEY_QUICK_TAG] ?: "ALL"

    suspend fun saveSelectedListIds(ids: Set<String>) {
        dataStore.edit { it[KEY_SELECTED_LIST_IDS] = ids }
    }

    suspend fun getSelectedListIds(): Set<String> = dataStore.data.first()[KEY_SELECTED_LIST_IDS] ?: emptySet()

    suspend fun saveActiveStatus(status: String?) {
        dataStore.edit { prefs ->
            if (status != null) prefs[KEY_ACTIVE_STATUS] = status else prefs.remove(KEY_ACTIVE_STATUS)
        }
    }

    suspend fun getActiveStatus(): String? =
        dataStore.data.first()[KEY_ACTIVE_STATUS]?.let { migrateStatusId(it) }

    suspend fun saveActivePriority(priority: String?) {
        dataStore.edit { prefs ->
            if (priority != null) prefs[KEY_ACTIVE_PRIORITY] = priority else prefs.remove(KEY_ACTIVE_PRIORITY)
        }
    }

    suspend fun getActivePriority(): String? =
        dataStore.data.first()[KEY_ACTIVE_PRIORITY]?.let { migratePriorityId(it) }

    suspend fun saveActivePriceRange(range: String) {
        dataStore.edit { it[KEY_ACTIVE_PRICE_RANGE] = range }
    }

    suspend fun getActivePriceRange(): String = dataStore.data.first()[KEY_ACTIVE_PRICE_RANGE] ?: "ALL"

    suspend fun saveActiveFestival(festivalId: String?) {
        dataStore.edit { prefs ->
            if (festivalId != null) prefs[KEY_ACTIVE_FESTIVAL] = festivalId else prefs.remove(KEY_ACTIVE_FESTIVAL)
        }
    }

    suspend fun getActiveFestival(): String? = dataStore.data.first()[KEY_ACTIVE_FESTIVAL]

    /** 清空全部筛选偏好（设置页"重置筛选偏好"入口；不影响商品数据和应用设置） */
    suspend fun clearAll() {
        dataStore.edit { it.clear() }
    }

    companion object {
        private val KEY_SELECTED_TAB = stringPreferencesKey("selected_tab")
        private val KEY_QUICK_TAG = stringPreferencesKey("quick_tag")
        private val KEY_SELECTED_LIST_IDS = stringSetPreferencesKey("selected_list_ids")
        private val KEY_ACTIVE_STATUS = stringPreferencesKey("active_status")
        private val KEY_ACTIVE_PRIORITY = stringPreferencesKey("active_priority")
        private val KEY_ACTIVE_PRICE_RANGE = stringPreferencesKey("active_price_range")
        private val KEY_ACTIVE_FESTIVAL = stringPreferencesKey("active_festival")

        /** 兼容旧版状态 id：want/purchased/pending 等映射到新 id。 */
        private fun migrateStatusId(id: String): String = when (id) {
            "want" -> "captured"
            "pending" -> "review_due"
            "pending_decision" -> "review_due"
            "purchased" -> "bought"
            else -> id
        }

        /** 兼容旧版优先级 id（如有变化）。 */
        private fun migratePriorityId(id: String): String = id
    }
}
