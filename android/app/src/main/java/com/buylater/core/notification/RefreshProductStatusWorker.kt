package com.buylater.core.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.buylater.data.local.AppDatabase
import com.buylater.data.local.FestivalDateStore
import com.buylater.data.repository.FestivalRepositoryImpl
import com.buylater.data.repository.toDomain
import com.buylater.domain.model.computePersistentStatus
import kotlinx.coroutines.flow.first
import java.time.Instant

/**
 * 每日刷新商品状态：
 * 将已满足购买条件的商品更新为 READY_TO_BUY / REVIEW_DUE，
 * 解决展示层判断与数据库状态不一致的问题。
 */
class RefreshProductStatusWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val database = AppDatabase.getInstance(applicationContext)
        val productDao = database.productDao()
        val now = Instant.now()

        val products = productDao.getAllProducts().first().map { it.toDomain() }

        // 内置 + 自定义购物节的合并列表（含用户修改过的日期），
        // 否则绑定自定义节日的商品会因找不到节日而被错误降级
        val festivals = FestivalRepositoryImpl(FestivalDateStore(applicationContext)).loadPresetFestivals()

        products.forEach { product ->
            val newStatus = computePersistentStatus(product, now, festivals)
            if (newStatus != product.status) {
                // 只更新状态，不触碰 updatedAt，避免污染"最近编辑"/UPDATED_DESC 排序
                productDao.updateStatus(product.id, newStatus.id, now.toEpochMilli())
            }
        }
        return Result.success()
    }
}
