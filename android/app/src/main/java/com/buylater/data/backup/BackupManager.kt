package com.buylater.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.buylater.data.local.AppDatabase
import com.buylater.data.local.FestivalDateStore
import com.buylater.data.local.SettingsPreferences
import com.buylater.data.local.entity.ProductListCrossRef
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
) {

    /**
     * 导出三张表到用户选择的 [uri]（SAF CreateDocument）。
     * @throws IOException 目标不可写时
     */
    suspend fun exportBackup(uri: Uri) = withContext(Dispatchers.IO) {
        val productsWithLists = db.productDao().getAllProducts().first()
        val products = productsWithLists.map { it.product }
        // ProductWithLists 已通过 Junction 加载所属清单，直接还原关联表记录
        val crossRefs = productsWithLists.flatMap { p ->
            p.lists.map { ProductListCrossRef(p.product.id, it.id) }
        }
        val lists = db.shoppingListDao().getAllLists().first()

        val json = BackupJson.toJson(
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
     * 从 [uri] 读取备份并在单个事务内全量替换三张表（先清后插，失败整体回滚）。
     * @return 恢复的数据（供调用方展示统计信息）
     * @throws BackupFormatException 文件内容不合法（未写入任何数据）
     * @throws IOException 文件不可读时
     */
    suspend fun readBackup(uri: Uri): BackupData = withContext(Dispatchers.IO) {
        val text = context.contentResolver.openInputStream(uri)?.use { input ->
            input.readLimited(MAX_BACKUP_BYTES).toString(Charsets.UTF_8)
        } ?: throw IOException("无法读取所选文件")

        BackupJson.fromJson(text)
    }

    /** 已由 [readBackup] 完整校验过的数据才会传入；恢复过程仍保持数据库事务。 */
    suspend fun restoreBackup(data: BackupData) = withContext(Dispatchers.IO) {

        db.withTransaction {
            val sqlite = db.openHelper.writableDatabase
            sqlite.execSQL("DELETE FROM product_list_cross_ref")
            sqlite.execSQL("DELETE FROM products")
            sqlite.execSQL("DELETE FROM shopping_lists")

            val productDao = db.productDao()
            val listDao = db.shoppingListDao()
            data.shoppingLists.forEach { listDao.insertList(it) }
            data.products.forEach { productDao.insertProduct(it) }
            data.crossRefs.forEach { listDao.insertCrossRef(it) }
        }
        // v1 备份未包含偏好；保留当前设备的购物节与设置，避免“恢复旧备份”意外清空它们。
        if (data.preferencesIncluded) {
            festivalDateStore.restore(data.festivalDates)
            settingsPreferences.restore(data.settings)
        }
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
