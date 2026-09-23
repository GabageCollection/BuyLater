package com.buylater.core.notification

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/**
 * 注册一个每日周期任务（无网络约束，KEEP 策略：重复调度不覆盖已排期的任务）。
 */
private fun enqueueDailyPeriodic(context: Context, uniqueName: String, workerClass: Class<out ListenableWorker>) {
    val request = PeriodicWorkRequest.Builder(workerClass, 1, TimeUnit.DAYS)
        .setConstraints(
            Constraints.Builder()
                .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
                .build()
        )
        .build()

    WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        uniqueName,
        ExistingPeriodicWorkPolicy.KEEP,
        request
    )
}

object ReminderScheduler {
    fun schedule(context: Context) {
        // 通知开关由 ReminderWorker 执行时检查（DataStore 读取为挂起操作，调度入口保持同步）；
        // KEEP 策略下重复调度无副作用，开关关闭时 Worker 直接 no-op。
        enqueueDailyPeriodic(context, WORK_NAME, ReminderWorker::class.java)
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        if (enabled) schedule(context)
        else WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    private const val WORK_NAME = "daily_reminder"
}

object RefreshProductStatusScheduler {
    fun schedule(context: Context) {
        enqueueDailyPeriodic(context, "refresh_product_status", RefreshProductStatusWorker::class.java)
    }
}
