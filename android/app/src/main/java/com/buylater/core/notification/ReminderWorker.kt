package com.buylater.core.notification

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.buylater.core.util.formatEventPrice
import com.buylater.data.local.SettingsPreferences
import com.buylater.data.local.dao.ProductDao
import com.buylater.data.repository.toDomain
import com.buylater.domain.repository.FestivalRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import com.buylater.domain.model.boundFestivalDate
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.ShoppingFestival
import com.buylater.domain.model.getDaysUntil
import com.buylater.domain.model.isTerminal
import com.buylater.domain.model.toLocalDate
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * 每日提醒任务：购物节临近、冷静期结束、提醒日期到期。
 *
 * 周期任务不保证在固定时刻运行，所以每类提醒都有几天宽限窗口；
 * 同一提醒的重复投递由 [ReminderDeliveryStore] 的去重键拦截。
 * 窗口判定逻辑在 [ReminderRules]，可注入时间做单元测试。
 */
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

        val now = Instant.now()
        // 一次性查询，不带清单关联（后台任务用不到 listIds）
        val products = productDao.getAllProductsOnce().map { it.toDomain() }
        val festivals = festivalRepository.loadPresetFestivals()

        // 购物节临近提醒：同一节日聚合成一条
        val festivalItems = mutableMapOf<Pair<String, String>, MutableList<Product>>()
        for (product in products) {
            if (product.isTerminal()) continue

            val festivalId = product.festivalId
            if (festivalId != null && ReminderRules.isFestivalApproaching(product, festivals, now)) {
                festivalItems.getOrPut(festivalId to product.boundFestivalDate(festivals, now)!!.toString()) { mutableListOf() }.add(product)
            }

            // 冷静期结束提醒：允许 Worker 延迟三天内补发，并按截止时间去重。
            val coolingEnd = product.coolingEndAt
            if (ReminderRules.isCoolingEndDue(product, now)) {
                notifyOnce(
                    key = "cooling:${product.id}:${coolingEnd!!.toEpochMilli()}",
                    title = "冷静期已结束",
                    body = "你之前想买的「${product.title}」冷静期已结束，现在还想买吗？",
                    productId = product.id,
                    now = now,
                )
            }

            // 提醒日期到期提醒：允许 Worker 延迟三天内补发，并按日期去重。
            val reminderDate = product.reminderDate
            if (ReminderRules.isReminderDateDue(product, now)) {
                notifyOnce(
                    key = "date:${product.id}:${reminderDate!!.toEpochMilli()}",
                    title = "到了重新考虑的日子",
                    body = "你之前想买的「${product.title}」到了提醒日期，可以重新查看是否仍然需要。",
                    productId = product.id,
                    now = now,
                )
            }
        }

        for ((key, items) in festivalItems) {
            val festival = festivals.find { it.id == key.first }?.copy(date = key.second) ?: continue
            val knownTotal = items.sumOf { p -> (p.targetPrice ?: p.currentPrice) ?: 0.0 }
            val unknownCount = items.count { p -> (p.targetPrice ?: p.currentPrice) == null }
            val priceSummary = when {
                unknownCount == items.size -> "价格均未填写"
                unknownCount > 0 -> "已知目标总价 ¥${formatEventPrice(knownTotal)}（另有 $unknownCount 件未填价格）"
                else -> "目标总价 ¥${formatEventPrice(knownTotal)}"
            }
            notifyOnce(
                key = "festival:${festival.id}:${festival.date}",
                title = "${festival.name}快到了",
                body = "你有 ${items.size} 件商品正在等待 ${festival.name}，$priceSummary",
                productId = null,
                now = now,
            )
        }

        return Result.success()
    }

    /** 同一去重键只投递一次；通知展示失败不计入，下次窗口内会重试 */
    private fun notifyOnce(key: String, title: String, body: String, productId: String?, now: Instant) {
        if (deliveryStore.wasDelivered(key)) return
        if (NotificationHelper.showReminder(appContext, title, body, productId = productId)) {
            deliveryStore.markDelivered(key, now.toEpochMilli())
        }
    }
}

/**
 * 提醒窗口判定（纯函数，时间可注入）：
 * - 购物节临近：未来 1~3 天
 * - 冷静期结束：已到期且未超过 3 天
 * - 提醒日期：今天起 0~3 天内
 */
object ReminderRules {

    fun isFestivalApproaching(
        product: Product,
        festivals: List<ShoppingFestival>,
        now: Instant,
    ): Boolean {
        if (product.coolingEndAt?.isAfter(now) == true) return false
        val date = product.boundFestivalDate(festivals, now) ?: return false
        return ChronoUnit.DAYS.between(now.toLocalDate(), date) in 1..3
    }

    fun isCoolingEndDue(product: Product, now: Instant): Boolean {
        val coolingEnd = product.coolingEndAt ?: return false
        if (product.status != ProductStatus.COOLING && product.status != ProductStatus.REVIEW_DUE) return false
        return !coolingEnd.isAfter(now) && !coolingEnd.isBefore(now.minus(3, ChronoUnit.DAYS))
    }

    fun isReminderDateDue(product: Product, now: Instant): Boolean {
        if (product.coolingEndAt?.isAfter(now) == true) return false
        val reminderDate = product.reminderDate ?: return false
        return ChronoUnit.DAYS.between(reminderDate.toLocalDate(), now.toLocalDate()) in 0..3
    }
}
