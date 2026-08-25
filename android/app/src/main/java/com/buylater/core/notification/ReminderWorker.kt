package com.buylater.core.notification

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.buylater.data.local.SettingsPreferences
import com.buylater.data.local.dao.ProductDao
import com.buylater.data.repository.toDomain
import com.buylater.domain.repository.FestivalRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.getDaysUntil
import com.buylater.domain.model.isTerminal
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted private val appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val settingsPreferences: SettingsPreferences,
    private val productDao: ProductDao,
    private val festivalRepository: FestivalRepository,
    private val deliveryStore: ReminderDeliveryStore,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        // 用户在设置中关闭通知后，不再发送任何提醒
        if (!settingsPreferences.getNotificationsEnabled()) return Result.success()

        val products = productDao.getAllProducts().first().map { it.toDomain() }

        // 内置 + 自定义购物节的合并列表（含用户修改过的日期）
        val festivals = festivalRepository.loadPresetFestivals()

        val festivalIdsInRange = festivals
            // 周期任务并不保证在固定时刻运行；保留 1~3 天窗口，同时通过投递记录去重。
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

            // 冷静期结束提醒：允许 Worker 延迟三天内补发，并按截止时间去重。
            val coolingEnd = product.coolingEndAt
            if (coolingEnd != null &&
                (product.status == ProductStatus.COOLING || product.status == ProductStatus.REVIEW_DUE) &&
                !coolingEnd.isAfter(now) &&
                !coolingEnd.isBefore(now.minus(3, ChronoUnit.DAYS))
            ) {
                val key = "cooling:${product.id}:${coolingEnd.toEpochMilli()}"
                if (!deliveryStore.wasDelivered(key) && NotificationHelper.showReminder(
                        appContext,
                        "冷静期已结束",
                        "你之前想买的「${product.title}」冷静期已结束，现在还想买吗？",
                        productId = product.id,
                    )
                ) deliveryStore.markDelivered(key, now.toEpochMilli())
            }

            // 提醒日期到期提醒：允许 Worker 延迟三天内补发，并按日期去重。
            val reminderDate = product.reminderDate
            if (reminderDate != null &&
                ChronoUnit.DAYS.between(
                    LocalDate.ofInstant(reminderDate, ZoneId.systemDefault()),
                    LocalDate.ofInstant(now, ZoneId.systemDefault()),
                ) in 0..3
            ) {
                val key = "date:${product.id}:${reminderDate.toEpochMilli()}"
                if (!deliveryStore.wasDelivered(key) && NotificationHelper.showReminder(
                        appContext,
                        "到了重新考虑的日子",
                        "你之前想买的「${product.title}」到了提醒日期，可以重新查看是否仍然需要。",
                        productId = product.id,
                    )
                ) deliveryStore.markDelivered(key, now.toEpochMilli())
            }
        }

        for ((festivalId, items) in festivalItems) {
            val festival = festivals.find { it.id == festivalId } ?: continue
            val key = "festival:${festival.id}:${festival.date}"
            if (!deliveryStore.wasDelivered(key) && NotificationHelper.showReminder(
                    appContext,
                    "${festival.name}快到了",
                    "你有 ${items.size} 件商品正在等待 ${festival.name}，目标总价 ¥${
                        items.sumOf { p -> (p.targetPrice ?: p.currentPrice) ?: 0.0 }.toLong()
                    }"
                )
            ) deliveryStore.markDelivered(key, now.toEpochMilli())
        }

        return Result.success()
    }
}
