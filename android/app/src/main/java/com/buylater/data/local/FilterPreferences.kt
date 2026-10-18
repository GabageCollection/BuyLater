package com.buylater.data.local

import android.content.Context
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.buylater.domain.model.Priority
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/** 旧版 SharedPreferences 文件名，用于一次性迁移到 DataStore */
private const val LEGACY_PREFS_NAME = "wishlist_filter_prefs"

private val Context.filterDataStore by preferencesDataStore(
    name = "wishlist_filters",
    produceMigrations = { context ->
        listOf(SharedPreferencesMigration(context, LEGACY_PREFS_NAME))
    },
)

/**
 * 想买清单筛选状态的一次性读写快照。
 * 枚举字段存枚举名（`CAPTURED`），同时兼容旧版 id（`want` 等）。
 * [activeStatus] 为状态分组的原始字符串（组枚举名或旧版状态 id），解析在 ViewModel 层进行。
 */
data class FilterSnapshot(
    val unlistedOnly: Boolean = false,
    val selectedListIds: Set<String> = emptySet(),
    val activeStatus: String? = null,
    val activePriority: Priority? = null,
    val activePriceRange: String = "ALL",
    val activeFestival: String? = null,
    val activeCategory: String? = null,
)

/**
 * 想买清单筛选状态持久化（DataStore）。
 * 首次读取时自动从旧版 SharedPreferences（wishlist_filter_prefs）迁移已有值。
 * 读写均以整个 [FilterSnapshot] 为单位：一次磁盘 IO，避免逐键读写的放大。
 */
@Singleton
class FilterPreferences @Inject constructor(@ApplicationContext context: Context) {
    private val dataStore = context.filterDataStore

    /** 一次性读取全部筛选偏好（单次 DataStore 读） */
    suspend fun load(): FilterSnapshot {
        val prefs = dataStore.data.first()
        return FilterSnapshot(
            // 兼容旧版 quick_tag="UNLISTED" 的持久化值；新写入只写布尔键并清掉旧键
            unlistedOnly = prefs[KEY_UNLISTED_ONLY] ?: (prefs[KEY_QUICK_TAG_LEGACY] == "UNLISTED"),
            selectedListIds = prefs[KEY_SELECTED_LIST_IDS] ?: emptySet(),
            activeStatus = prefs[KEY_ACTIVE_STATUS],
            activePriority = parsePriority(prefs[KEY_ACTIVE_PRIORITY]),
            activePriceRange = prefs[KEY_ACTIVE_PRICE_RANGE] ?: "ALL",
            activeFestival = prefs[KEY_ACTIVE_FESTIVAL],
            activeCategory = prefs[KEY_ACTIVE_CATEGORY],
        )
    }

    /** 一次性写入全部筛选偏好（单次 DataStore 事务） */
    suspend fun save(snapshot: FilterSnapshot) {
        dataStore.edit { prefs ->
            prefs[KEY_UNLISTED_ONLY] = snapshot.unlistedOnly
            prefs.remove(KEY_QUICK_TAG_LEGACY)
            prefs[KEY_SELECTED_LIST_IDS] = snapshot.selectedListIds
            // 注意：这里的赋值不能写成 `x?.let { prefs[k] = it } ?: prefs.remove(k)`，
            // let 返回 Unit（非空），elvis 分支永远不会执行，清除筛选时旧值会残留
            if (snapshot.activeStatus != null) {
                prefs[KEY_ACTIVE_STATUS] = snapshot.activeStatus
            } else {
                prefs.remove(KEY_ACTIVE_STATUS)
            }
            if (snapshot.activePriority != null) {
                prefs[KEY_ACTIVE_PRIORITY] = snapshot.activePriority.name
            } else {
                prefs.remove(KEY_ACTIVE_PRIORITY)
            }
            if (snapshot.activeCategory != null) prefs[KEY_ACTIVE_CATEGORY] = snapshot.activeCategory
            else prefs.remove(KEY_ACTIVE_CATEGORY)
            prefs[KEY_ACTIVE_PRICE_RANGE] = snapshot.activePriceRange
            if (snapshot.activeFestival != null) {
                prefs[KEY_ACTIVE_FESTIVAL] = snapshot.activeFestival
            } else {
                prefs.remove(KEY_ACTIVE_FESTIVAL)
            }
        }
    }

    companion object {
        private val KEY_UNLISTED_ONLY = booleanPreferencesKey("filter_unlisted_only")
        private val KEY_QUICK_TAG_LEGACY = stringPreferencesKey("quick_tag")
        private val KEY_SELECTED_LIST_IDS = stringSetPreferencesKey("selected_list_ids")
        private val KEY_ACTIVE_STATUS = stringPreferencesKey("active_status")
        private val KEY_ACTIVE_PRIORITY = stringPreferencesKey("active_priority")
        private val KEY_ACTIVE_PRICE_RANGE = stringPreferencesKey("active_price_range")
        private val KEY_ACTIVE_CATEGORY = stringPreferencesKey("filter_category")
        private val KEY_ACTIVE_FESTIVAL = stringPreferencesKey("active_festival")

        /** 解析优先级筛选：优先枚举名（MUST_BUY），兼容小写 id（must 等），都不认识视为无筛选 */
        private fun parsePriority(raw: String?): Priority? {
            raw ?: return null
            return runCatching { Priority.valueOf(raw) }.getOrNull()
                ?: Priority.entries.find { it.id == raw }
        }
    }
}
