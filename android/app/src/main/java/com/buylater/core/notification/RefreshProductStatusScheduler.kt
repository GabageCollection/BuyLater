package com.buylater.core.notification

import android.content.Context
import androidx.work.*
import java.util.concurrent.TimeUnit

object RefreshProductStatusScheduler {
    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<RefreshProductStatusWorker>(1, TimeUnit.DAYS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
                    .build()
            )
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "refresh_product_status",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
