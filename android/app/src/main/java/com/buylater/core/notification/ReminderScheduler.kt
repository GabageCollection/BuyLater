package com.buylater.core.notification

import android.content.Context
import androidx.work.*
import java.util.concurrent.TimeUnit

object ReminderScheduler {
    fun schedule(context: Context) {
        // 通知开关由 ReminderWorker 执行时检查（DataStore 读取为挂起操作，调度入口保持同步）；
        // KEEP 策略下重复调度无副作用，开关关闭时 Worker 直接 no-op。
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
                    .build()
            )
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        if (enabled) schedule(context)
        else WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    private const val WORK_NAME = "daily_reminder"
}
