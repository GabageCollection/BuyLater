package com.buylater.core.notification

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.buylater.domain.model.Product
import com.buylater.domain.model.isTerminal
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 精确提醒调度：为冷静期结束 / 提醒日期到期的商品安排一次性 WorkManager 任务，
 * 让提醒尽量在到期当天触发；WorkManager 不保证精确时刻。
 *
 * 周期性 [ReminderWorker] 仍是兜底（防止设备关机、任务被系统延迟导致遗漏），
 * 两者通过 [ReminderDeliveryStore] 的去重键保证同一提醒不会重复投递。
 */
@Singleton
class ExactReminderPlanner @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    /**
     * 根据商品当前的冷静期截止 / 提醒日期重排一次性提醒。
     * 进入终态（已购买/已放弃）或没有未来触发点时，自动取消对应任务。
     */
    fun planFor(product: Product) {
        if (product.isTerminal()) {
            cancelFor(product.id)
            return
        }
        val now = System.currentTimeMillis()
        planOnce(WORK_COOLING_PREFIX + product.id, product.coolingEndAt?.toEpochMilli(), now)
        planOnce(WORK_DATE_PREFIX + product.id, product.reminderDate?.toEpochMilli(), now)
    }

    /** 删除商品时调用，清理该商品的所有一次性提醒。 */
    fun cancelFor(productId: String) {
        WorkManager.getInstance(context).apply {
            cancelUniqueWork(WORK_COOLING_PREFIX + productId)
            cancelUniqueWork(WORK_DATE_PREFIX + productId)
        }
    }

    suspend fun reconcile(products: List<Product>, previousIds: List<String> = emptyList()) {
        val manager = WorkManager.getInstance(context)
        // Await cancellation before enqueuing replacements carrying the same names.
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            manager.cancelAllWorkByTag(REMINDER_TAG).result.get()
            previousIds.forEach { id ->
                manager.cancelUniqueWork(WORK_COOLING_PREFIX + id).result.get()
                manager.cancelUniqueWork(WORK_DATE_PREFIX + id).result.get()
            }
        }
        products.forEach(::planFor)
    }

    private fun planOnce(uniqueName: String, triggerAtMillis: Long?, nowMillis: Long) {
        val workManager = WorkManager.getInstance(context)
        if (triggerAtMillis == null || triggerAtMillis <= nowMillis) {
            workManager.cancelUniqueWork(uniqueName)
            return
        }
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .addTag(REMINDER_TAG)
            .setInitialDelay(triggerAtMillis - nowMillis, TimeUnit.MILLISECONDS)
            .build()
        workManager.enqueueUniqueWork(uniqueName, ExistingWorkPolicy.REPLACE, request)
    }

    companion object {
        private const val REMINDER_TAG = "product_reminder"
        private const val WORK_COOLING_PREFIX = "reminder_cooling_"
        private const val WORK_DATE_PREFIX = "reminder_date_"
    }
}
