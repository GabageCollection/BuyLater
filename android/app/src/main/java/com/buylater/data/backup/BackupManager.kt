package com.buylater.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.buylater.data.local.AppDatabase
import com.buylater.data.local.entity.ProductListCrossRef
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject

/**
 * 备份管理：把 products / shopping_lists / product_list_cross_ref 三张表
 * 导出为 JSON 文件，或从 JSON 备份全量恢复。
 *
 * 数据库访问沿用 core/notification 下 Worker 的 `AppDatabase.getInstance(context)` 模式。
 */
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val db: AppDatabase get() = AppDatabase.getInstance(context)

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

        val json = BackupJson.toJson(BackupData(products, lists, crossRefs))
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
    suspend fun importBackup(uri: Uri): BackupData = withContext(Dispatchers.IO) {
        val text = context.contentResolver.openInputStream(uri)?.use { input ->
            input.readBytes().toString(Charsets.UTF_8)
        } ?: throw IOException("无法读取所选文件")

        // 先完整解析校验，通过后才触碰数据库
        val data = BackupJson.fromJson(text)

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
        data
    }
}
