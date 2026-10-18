package com.buylater.data.local

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** 直接执行正式的 MIGRATION_7_8，防止测试 SQL 与生产迁移脚本漂移。 */
@RunWith(AndroidJUnit4::class)
class Migration7To8Test {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val databaseName = "migration_7_8_test.db"

    @After
    fun tearDown() {
        context.deleteDatabase(databaseName)
    }

    @Test
    fun migrationAddsForeignKeysAndDropsOrphanCrossRefs() {
        open(callback = object : SupportSQLiteOpenHelper.Callback(7) {
            override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE products (id TEXT PRIMARY KEY NOT NULL)")
                db.execSQL("CREATE TABLE shopping_lists (id TEXT PRIMARY KEY NOT NULL)")
                db.execSQL("CREATE TABLE product_list_cross_ref (productId TEXT NOT NULL, listId TEXT NOT NULL, PRIMARY KEY(productId, listId))")
                db.execSQL("INSERT INTO products VALUES ('product')")
                db.execSQL("INSERT INTO shopping_lists VALUES ('list')")
                db.execSQL("INSERT INTO product_list_cross_ref VALUES ('product', 'list')")
                db.execSQL("INSERT INTO product_list_cross_ref VALUES ('missing', 'list')")
            }

            override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }).let { helper ->
            // 必须真的碰一次 writableDatabase：SQLiteOpenHelper 是惰性建库的，
            // 只 close() 的话磁盘上不会出现 version 7 的库，后面一步会走 onCreate 而不是 onUpgrade
            helper.writableDatabase.close()
            helper.close()
        }

        val migrated = open(callback = object : SupportSQLiteOpenHelper.Callback(8) {
            override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) = Unit

            override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                assertEquals(7, oldVersion)
                assertEquals(8, newVersion)
                MIGRATION_7_8.migrate(db)
            }
        })

        migrated.writableDatabase.use { db ->
            db.query("SELECT COUNT(*) FROM product_list_cross_ref").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(1, cursor.getInt(0))
            }
            db.query("PRAGMA foreign_key_list(product_list_cross_ref)").use { cursor ->
                var count = 0
                while (cursor.moveToNext()) count++
                assertEquals(2, count)
            }
        }
        migrated.close()
    }

    private fun open(callback: SupportSQLiteOpenHelper.Callback): SupportSQLiteOpenHelper =
        FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(databaseName)
                .callback(callback)
                .build()
        )
}
