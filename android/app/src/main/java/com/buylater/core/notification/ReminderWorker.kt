package com.buylater.core.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.buylater.data.local.AppDatabase
import com.buylater.data.repository.toDomain
import com.buylater.domain.model.PRESET_FESTIVALS
import com.buylater.domain.model.Product
import com.buylater.domain.model.PurchaseStrategy
import com.buylater.domain.model.getDaysUntil
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.temporal.ChronoUnit

class ReminderWorker(
    private val appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val productDao = AppDatabase.getInstance(applicationContext).productDao()
        val products = productDao.getAllProducts().first().map { it.toDomain() }

        val festivalIdsInRange = PRESET_FESTIVALS
            .filter { getDaysUntil(it.date) in 1..3 }
            .map { it.id }
            .toSet()

        val festivalItems = mutableMapOf<String, MutableList<Product>>()
        val now = Instant.now()

        for (product in products) {
            // 购物节临近提醒
            val festivalId = product.festivalId
            if (festivalId != null && festivalId in festivalIdsInRange &&
                product.status.id !in listOf("purchased", "abandoned")
            ) {
                festivalItems.getOrPut(festivalId) { mutableListOf() }.add(product)
            }

            // 冷静期结束提醒
            val coolingEnd = product.coolingEndAt
            if (coolingEnd != null && coolingEnd.isBefore(now)) {
                NotificationHelper.showReminder(
                    appContext,
                    "冷静期已结束",
                    "你之前想买的「${product.title}」冷静期已结束，现在还想买吗？"
                )
            }

            // 提醒日期到期提醒
            val reminderDate = product.reminderDate
            if (reminderDate != null) {
                val days = ChronoUnit.DAYS.between(now, reminderDate)
                if (days in 0..1) {
                    NotificationHelper.showReminder(
                        appContext,
                        "到了重新考虑的日子",
                        "你之前想买的「${product.title}」到了提醒日期，可以重新查看是否仍然需要。"
                    )
                }
            }
        }

        for ((festivalId, items) in festivalItems) {
            val festival = PRESET_FESTIVALS.find { it.id == festivalId } ?: continue
            NotificationHelper.showReminder(
                appContext,
                "${festival.emoji} ${festival.name}快到了",
                "你有 ${items.size} 件商品正在等待 ${festival.name}，目标总价 ¥${
                    items.sumOf { p -> (p.targetPrice ?: p.currentPrice) ?: 0.0 }.toLong()
                }"
            )
        }

        return Result.success()
    }
}
