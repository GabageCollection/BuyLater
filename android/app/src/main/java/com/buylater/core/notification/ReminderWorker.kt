package com.buylater.core.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.buylater.data.local.AppDatabase
import com.buylater.data.local.FestivalDateStore
import com.buylater.data.local.SettingsPreferences
import com.buylater.data.repository.FestivalRepositoryImpl
import com.buylater.data.repository.toDomain
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.getDaysUntil
import com.buylater.domain.model.isTerminal
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

class ReminderWorker(
    private val appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        // 用户在设置中关闭通知后，不再发送任何提醒
        if (!SettingsPreferences(appContext).getNotificationsEnabled()) return Result.success()

        val productDao = AppDatabase.getInstance(applicationContext).productDao()
        val products = productDao.getAllProducts().first().map { it.toDomain() }

        // 内置 + 自定义购物节的合并列表（含用户修改过的日期）
        val festivals = FestivalRepositoryImpl(FestivalDateStore(appContext)).loadPresetFestivals()

        val festivalIdsInRange = festivals
            .filter { getDaysUntil(it.date) in 1..3 }
            .map { it.id }
            .toSet()

        val festivalItems = mutableMapOf<String, MutableList<Product>>()
        val now = Instant.now()

        for (product in products) {
            // 终态商品（已购买/已放弃）不再发送任何提醒
            if (product.isTerminal()) continue

            // 购物节临近提醒
            val festivalId = product.festivalId
            if (festivalId != null && festivalId in festivalIdsInRange) {
                festivalItems.getOrPut(festivalId) { mutableListOf() }.add(product)
            }

            // 冷静期结束提醒：仅冷静中/待复盘商品，且结束时间在最近 24 小时内
            // （Worker 每天跑一次，同一商品只提醒一次）
            val coolingEnd = product.coolingEndAt
            if (coolingEnd != null &&
                (product.status == ProductStatus.COOLING || product.status == ProductStatus.REVIEW_DUE) &&
                coolingEnd.isBefore(now) &&
                coolingEnd.isAfter(now.minus(1, ChronoUnit.DAYS))
            ) {
                NotificationHelper.showReminder(
                    appContext,
                    "冷静期已结束",
                    "你之前想买的「${product.title}」冷静期已结束，现在还想买吗？",
                    productId = product.id,
                )
            }

            // 提醒日期到期提醒：只在进入提醒日当天提醒一次
            val reminderDate = product.reminderDate
            if (reminderDate != null &&
                LocalDate.ofInstant(reminderDate, ZoneId.systemDefault()) ==
                LocalDate.ofInstant(now, ZoneId.systemDefault())
            ) {
                NotificationHelper.showReminder(
                    appContext,
                    "到了重新考虑的日子",
                    "你之前想买的「${product.title}」到了提醒日期，可以重新查看是否仍然需要。",
                    productId = product.id,
                )
            }
        }

        for ((festivalId, items) in festivalItems) {
            val festival = festivals.find { it.id == festivalId } ?: continue
            NotificationHelper.showReminder(
                appContext,
                "${festival.name}快到了",
                "你有 ${items.size} 件商品正在等待 ${festival.name}，目标总价 ¥${
                    items.sumOf { p -> (p.targetPrice ?: p.currentPrice) ?: 0.0 }.toLong()
                }"
            )
        }

        return Result.success()
    }
}
