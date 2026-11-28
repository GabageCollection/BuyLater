package com.buylater.core.notification

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 记录已经成功展示过的提醒，避免 PeriodicWork 因执行窗口浮动而重复打扰用户。
 * 记录仅保留 180 天，键中含日期/截止时间，因此同一商品的新一轮提醒不会被误拦截。
 */
@Singleton
class ReminderDeliveryStore @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("reminder_delivery", Context.MODE_PRIVATE)

    fun wasDelivered(key: String): Boolean = prefs.contains(key)

    fun markDelivered(key: String, nowMillis: Long) {
        prune(nowMillis)
        prefs.edit { putLong(key, nowMillis) }
    }

    private fun prune(nowMillis: Long) {
        val cutoff = nowMillis - RETENTION_MILLIS
        val expired = prefs.all
            .filterValues { value -> value is Long && value < cutoff }
            .keys
        if (expired.isNotEmpty()) {
            prefs.edit { expired.forEach(::remove) }
        }
    }

    private companion object {
        const val RETENTION_MILLIS = 180L * 24L * 60L * 60L * 1000L
    }
}
