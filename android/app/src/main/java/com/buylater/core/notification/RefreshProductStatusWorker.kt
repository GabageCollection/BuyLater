package com.buylater.core.notification

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.room.withTransaction
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.buylater.data.local.AppDatabase
import com.buylater.data.local.dao.ProductDao
import com.buylater.data.repository.toDomain
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.computePersistentStatus
import com.buylater.domain.model.isTerminal
import com.buylater.domain.repository.FestivalRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.time.Instant

/**
 * 每日刷新商品状态：
 * 将已满足购买条件的商品更新为 READY_TO_BUY / REVIEW_DUE，
 * 解决展示层判断与数据库状态不一致的问题。
 */
@HiltWorker
class RefreshProductStatusWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val db: AppDatabase,
    private val productDao: ProductDao,
    private val festivalRepository: FestivalRepository,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val now = Instant.now()

        // 一次性查询，不带清单关联（状态计算用不到 listIds）

        // 内置 + 自定义购物节的合并列表（含用户修改过的日期），
        // 否则绑定自定义节日的商品会因找不到节日而被错误降级
        val festivals = festivalRepository.loadPresetFestivals()

        // 单个事务完成全部状态更新，避免每条状态变更一次磁盘提交
        db.withTransaction {
            val products = productDao.getAllProductsOnce().map { it.toDomain() }
            products.forEach { product ->
                if (product.isTerminal()) return@forEach
                val newStatus = computePersistentStatus(product, now, festivals)
                if (newStatus != product.status) {
                    // 只更新状态，不触碰 updatedAt，避免污染"最近编辑"/UPDATED_DESC 排序
                    productDao.updateStatus(product.id, newStatus.id, now.toEpochMilli())
                }
            }
        }
        return Result.success()
    }
}
