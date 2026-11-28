package com.buylater.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.buylater.data.local.AppDatabase
import com.buylater.data.local.DefaultList
import com.buylater.data.local.FestivalDateStore
import com.buylater.data.local.SettingsPreferences
import com.buylater.data.local.entity.ProductListCrossRef
import com.buylater.data.repository.toDomain
import com.buylater.domain.repository.FestivalRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.ByteArrayOutputStream
import javax.inject.Inject

/**
 * 备份管理：导出商品、清单、购物节配置和应用设置，或从 JSON 全量恢复。
 * 所有依赖均通过 Hilt 注入，与 App 内其他组件共享同一个数据库单例。
 */
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: AppDatabase,
    private val festivalDateStore: FestivalDateStore,
    private val settingsPreferences: SettingsPreferences,
    private val festivalRepository: FestivalRepository,
    private val reminderPlanner: com.buylater.core.notification.ExactReminderPlanner,
) {

    /**
     * 导出三张表到用户选择的 [uri]（SAF CreateDocument）。
     * @throws IOException 目标不可写时
     */
    suspend fun exportBackup(uri: Uri) = withContext(Dispatchers.IO) {
        val (productsWithLists, lists) = db.withTransaction {
            db.productDao().getAllProductsWithListsOnce() to db.shoppingListDao().getAllListsOnce()
        }
        val products = productsWithLists.map { it.product }
        // ProductWithLists 已通过 Junction 加载所属清单，直接还原关联表记录
        val crossRefs = productsWithLists.flatMap { p ->
            p.lists.map { ProductListCrossRef(p.product.id, it.id) }
        }

        val json = BackupSerializer.toJson(
            BackupData(
                products = products,
                shoppingLists = lists,
                crossRefs = crossRefs,
                festivalDates = festivalDateStore.snapshot(),
                settings = settingsPreferences.snapshot(),
            )
        )
        context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
            out.write(json.toByteArray(Charsets.UTF_8))
        } ?: throw IOException("无法写入所选位置")
    }

    /**
     * 从 [uri] 读取备份并校验（未写入任何数据）。
     * @throws BackupFormatException 文件内容不合法
     * @throws IOException 文件不可读时
     */
    suspend fun readBackup(uri: Uri): BackupData = withContext(Dispatchers.IO) {
        val text = context.contentResolver.openInputStream(uri)?.use { input ->
            input.readLimited(MAX_BACKUP_BYTES).toString(Charsets.UTF_8)
        } ?: throw IOException("无法读取所选文件")

        BackupSerializer.fromJson(text)
    }

    /**
     * 已由 [readBackup] 完整校验过的数据才会传入；单事务全量替换（先清后插，失败整体回滚）。
     * 清空与插入都走 DAO 批量接口：3 条语句完成，不再逐行 INSERT。
     */
    suspend fun restoreBackup(data: BackupData) = withContext(Dispatchers.IO) {
        val oldProducts = db.productDao().getAllProductsOnce()
        db.withTransaction {
            val productDao = db.productDao()
            val listDao = db.shoppingListDao()

            listDao.deleteAllCrossRefs()
            productDao.deleteAllProducts()
            listDao.deleteAllLists()

            listDao.insertLists(data.shoppingLists)
            // 确保内置默认清单始终存在，避免空清单备份或精简备份导致添加商品外键缺失
            if (data.shoppingLists.none { it.id == DefaultList.ID }) {
                listDao.insertListIfAbsent(DefaultList.ENTITY)
            }
            productDao.insertProducts(data.products)
            listDao.insertCrossRefs(data.crossRefs)
        }
        // v1 备份未包含偏好；保留当前设备的购物节与设置，避免"恢复旧备份"意外清空它们。
        if (data.preferencesIncluded) {
            festivalDateStore.restore(data.festivalDates)
            settingsPreferences.restore(data.settings)
            // FestivalRepository 的 Flow 不会自动感知存储变化，恢复后必须显式重读，
            // 否则订阅它的界面（首页 / 商品页 / 详情页）会一直显示恢复前的旧购物节。
            festivalRepository.refresh()
        }
        reminderPlanner.reconcile(data.products.map { it.toDomain() }, oldProducts.map { it.id })
    }

    private fun java.io.InputStream.readLimited(maxBytes: Int): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (true) {
            val count = read(buffer)
            if (count < 0) break
            if (output.size() + count > maxBytes) {
                throw BackupFormatException("备份文件无效：文件超过 10 MB 限制")
            }
            output.write(buffer, 0, count)
        }
        return output.toByteArray()
    }

    private companion object {
        const val MAX_BACKUP_BYTES = 10 * 1024 * 1024
    }
}
