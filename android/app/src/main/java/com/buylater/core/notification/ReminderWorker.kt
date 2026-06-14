package com.buylater.core.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.buylater.core.util.calculateCooling
import com.buylater.data.local.AppDatabase
import com.buylater.data.repository.toDomain
import com.buylater.domain.model.PRESET_FESTIVALS
import com.buylater.domain.model.getDaysUntil
import kotlinx.coroutines.flow.first
import java.time.Instant

class ReminderWorker(
    private val appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val productDao = AppDatabase.getInstance(applicationContext).productDao()
        val products = productDao.getAllProducts().first().map { it.toDomain() }

        for (festival in PRESET_FESTIVALS) {
            val days = getDaysUntil(festival.date)
            if (days in 1..3) {
                val items = products.filter {
                    festival.id in it.festivalTags && it.status.id !in listOf("purchased", "abandoned")
                }
                if (items.isNotEmpty()) {
                    NotificationHelper.showReminder(
                        appContext,
                        "${festival.emoji} ${festival.name}快到了",
                        "你有 ${items.size} 件商品正在等待 ${festival.name}，目标总价 ¥${
                            items.sumOf { (it.targetPrice ?: it.currentPrice) ?: 0.0 }.toLong()
                        }"
                    )
                }
            }
        }

        for (product in products) {
            val remaining = calculateCooling(product.coolingStart, product.coolingDays)
            if (remaining != null && remaining.expired) {
                NotificationHelper.showReminder(
                    appContext,
                    "冷静期已结束",
                    "你 ${product.coolingDays} 天前想买的「${product.name}」，现在还想买吗？"
                )
            }
        }

        val now = Instant.now()
        for (product in products) {
            if (product.targetDate != null) {
                val days = java.time.temporal.ChronoUnit.DAYS.between(now, product.targetDate)
                if (days in 0..1) {
                    NotificationHelper.showReminder(
                        appContext,
                        "到了重新考虑的日子",
                        "你之前想买的「${product.name}」到了目标购买日期，可以重新查看是否仍然需要。"
                    )
                }
            }
        }

        return Result.success()
    }
}
