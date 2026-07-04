package com.buylater.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.buylater.data.local.converter.Converters
import com.buylater.data.local.dao.BudgetDao
import com.buylater.data.local.dao.ProductDao
import com.buylater.data.local.dao.ShoppingListDao
import com.buylater.data.local.entity.BudgetEntity
import com.buylater.data.local.entity.ProductEntity
import com.buylater.data.local.entity.ProductListCrossRef
import com.buylater.data.local.entity.ShoppingListEntity

@Database(
    entities = [
        ProductEntity::class,
        BudgetEntity::class,
        ShoppingListEntity::class,
        ProductListCrossRef::class,
    ],
    version = 6,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun budgetDao(): BudgetDao
    abstract fun shoppingListDao(): ShoppingListDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "buylater.db"
                )
                    .addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE products ADD COLUMN reason TEXT")
    }
}

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // 新增最后操作时间字段
        db.execSQL("ALTER TABLE products ADD COLUMN lastActionAt INTEGER")

        // 重命名旧状态 id 为新 id
        db.execSQL(
            """
            UPDATE products SET status = CASE status
                WHEN 'pending' THEN 'review_due'
                WHEN 'purchased' THEN 'bought'
                WHEN 'want' THEN CASE
                    WHEN coolingEndAt IS NOT NULL AND coolingEndAt > strftime('%s','now') * 1000 THEN 'cooling'
                    WHEN coolingEndAt IS NOT NULL AND coolingEndAt <= strftime('%s','now') * 1000 THEN 'review_due'
                    WHEN reminderDate IS NOT NULL AND reminderDate <= strftime('%s','now') * 1000 THEN 'review_due'
                    WHEN targetPrice IS NOT NULL AND currentPrice IS NOT NULL AND currentPrice > targetPrice THEN 'waiting_price'
                    WHEN festivalId IS NOT NULL THEN 'waiting_festival'
                    ELSE 'captured'
                END
                ELSE status
            END
            """.trimIndent()
        )

        // 已有数据 lastActionAt 默认填充为 updatedAt
        db.execSQL("UPDATE products SET lastActionAt = updatedAt WHERE lastActionAt IS NULL")
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // 创建购物清单表
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS shopping_lists (
                id TEXT PRIMARY KEY NOT NULL,
                name TEXT NOT NULL,
                iconName TEXT NOT NULL,
                colorHex TEXT NOT NULL,
                budgetCap REAL,
                sortRule TEXT NOT NULL,
                description TEXT
            )
            """.trimIndent()
        )

        // 创建商品与清单的关联表
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS product_list_cross_ref (
                productId TEXT NOT NULL,
                listId TEXT NOT NULL,
                PRIMARY KEY(productId, listId)
            )
            """.trimIndent()
        )

        // Room 期望关联表带有与 @Entity 声明一致的索引
        db.execSQL("CREATE INDEX IF NOT EXISTS index_product_list_cross_ref_listId ON product_list_cross_ref(listId)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_product_list_cross_ref_productId ON product_list_cross_ref(productId)")

        // 创建默认清单
        db.execSQL(
            """
            INSERT INTO shopping_lists (id, name, iconName, colorHex, budgetCap, sortRule, description)
            VALUES ('default', '默认清单', 'list', '0xFF0A84FF', NULL, 'created_desc', NULL)
            """.trimIndent()
        )

        // 将现有商品全部关联到默认清单
        db.execSQL(
            """
            INSERT INTO product_list_cross_ref (productId, listId)
            SELECT id, 'default' FROM products
            """.trimIndent()
        )
    }
}
