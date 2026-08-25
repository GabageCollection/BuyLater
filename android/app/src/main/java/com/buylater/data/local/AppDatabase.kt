package com.buylater.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
    version = 9,
    exportSchema = true,
)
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
                    .addMigrations(
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                    )
                    // 新装设备直接创建最新 schema，不会经过 MIGRATION_3_4，
                    // 需要兜底插入默认清单，否则外键约束下新增商品关联会写入失败
                    .addCallback(object : RoomDatabase.Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            db.execSQL(DEFAULT_LIST_INSERT_SQL)
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

/**
 * 默认清单插入语句（onCreate 回调与 MIGRATION_8_9 共用）。
 * 列与 MIGRATION_6_7 之后（无 iconName）的 schema 一致。
 */
private const val DEFAULT_LIST_INSERT_SQL = """
    INSERT OR IGNORE INTO shopping_lists (id, name, colorHex, budgetCap, sortRule, description)
    VALUES ('default', '默认清单', '0xFF0A84FF', NULL, 'created_desc', NULL)
"""

/**
 * 修复缺失默认清单的历史数据库：
 * v4 之后才首次安装的库不会经过 MIGRATION_3_4，shopping_lists 缺少 'default' 行，
 * 配合 v8 给 product_list_cross_ref 加的外键约束，会导致新增商品时关联写入失败（FOREIGN KEY constraint failed）。
 */
val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(DEFAULT_LIST_INSERT_SQL)
    }
}

/**
 * 为商品-清单关联表补上外键与级联删除。迁移时只保留两端仍存在的数据，
 * 自动清理历史版本可能遗留的孤儿关联记录。
 */
val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE product_list_cross_ref_new (
                productId TEXT NOT NULL,
                listId TEXT NOT NULL,
                PRIMARY KEY(productId, listId),
                FOREIGN KEY(productId) REFERENCES products(id) ON DELETE CASCADE,
                FOREIGN KEY(listId) REFERENCES shopping_lists(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            INSERT INTO product_list_cross_ref_new (productId, listId)
            SELECT ref.productId, ref.listId
            FROM product_list_cross_ref ref
            INNER JOIN products product ON product.id = ref.productId
            INNER JOIN shopping_lists list ON list.id = ref.listId
            """.trimIndent()
        )
        db.execSQL("DROP TABLE product_list_cross_ref")
        db.execSQL("ALTER TABLE product_list_cross_ref_new RENAME TO product_list_cross_ref")
        db.execSQL("CREATE INDEX index_product_list_cross_ref_listId ON product_list_cross_ref(listId)")
        db.execSQL("CREATE INDEX index_product_list_cross_ref_productId ON product_list_cross_ref(productId)")
    }
}

val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // 删除购物清单的 iconName 列。
        // 不能用 ALTER TABLE ... DROP COLUMN（需要 SQLite 3.35+，仅 Android 14+ 自带），
        // 改为重建表；显式列名使迁移对"有 iconName"和"没有 iconName"的旧表都收敛到同一终态。
        db.execSQL(
            """
            CREATE TABLE shopping_lists_new (
                id TEXT PRIMARY KEY NOT NULL,
                name TEXT NOT NULL,
                colorHex TEXT NOT NULL,
                budgetCap REAL,
                sortRule TEXT NOT NULL,
                description TEXT
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            INSERT INTO shopping_lists_new (id, name, colorHex, budgetCap, sortRule, description)
            SELECT id, name, colorHex, budgetCap, sortRule, description FROM shopping_lists
            """.trimIndent()
        )
        db.execSQL("DROP TABLE shopping_lists")
        db.execSQL("ALTER TABLE shopping_lists_new RENAME TO shopping_lists")
        // ShoppingListEntity 未声明索引，无需重建索引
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

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // v2 → v3 是 products 表整表重构（MVP schema → 购买决策缓冲区 schema），
        // 列名大面积变化，重建表并按可对应的列迁移数据；budgets 表两版一致，无需处理。
        db.execSQL(
            """
            CREATE TABLE products_new (
                id TEXT PRIMARY KEY NOT NULL,
                title TEXT NOT NULL,
                categoryId TEXT NOT NULL,
                status TEXT NOT NULL,
                priority TEXT NOT NULL,
                purchaseStrategy TEXT,
                tags TEXT,
                currentPrice REAL,
                targetPrice REAL,
                platform TEXT,
                url TEXT,
                festivalId TEXT,
                reminderDate INTEGER,
                coolingStartAt INTEGER,
                coolingEndAt INTEGER,
                seriesName TEXT,
                budgetGroupId TEXT,
                note TEXT,
                createdAt INTEGER NOT NULL,
                updatedAt INTEGER NOT NULL,
                purchasedAt INTEGER,
                purchasedPrice REAL,
                abandonedReason TEXT
            )
            """.trimIndent()
        )

        // 显式列名映射：name→title、category→categoryId、link→url、series→seriesName、
        // actualPrice→purchasedPrice、targetDate→reminderDate、coolingStart→coolingStartAt；
        // 星级 priority(Int) 按 Priority.fromStars 规则转为 id；coolingStart+coolingDays 折算 coolingEndAt；
        // v2 没有的新列（purchaseStrategy/platform/festivalId/budgetGroupId/abandonedReason）置 NULL。
        db.execSQL(
            """
            INSERT INTO products_new (
                id, title, categoryId, status, priority, purchaseStrategy, tags,
                currentPrice, targetPrice, platform, url, festivalId, reminderDate,
                coolingStartAt, coolingEndAt, seriesName, budgetGroupId, note,
                createdAt, updatedAt, purchasedAt, purchasedPrice, abandonedReason
            )
            SELECT
                id,
                name,
                category,
                status,
                CASE WHEN priority >= 4 THEN 'must'
                     WHEN priority >= 2 THEN 'optional'
                     ELSE 'casual' END,
                NULL,
                tags,
                currentPrice,
                targetPrice,
                NULL,
                link,
                NULL,
                targetDate,
                coolingStart,
                CASE WHEN coolingStart IS NOT NULL AND coolingDays IS NOT NULL
                     THEN coolingStart + coolingDays * 86400000
                     ELSE NULL END,
                series,
                NULL,
                note,
                createdAt,
                updatedAt,
                purchasedAt,
                actualPrice,
                NULL
            FROM products
            """.trimIndent()
        )

        db.execSQL("DROP TABLE products")
        db.execSQL("ALTER TABLE products_new RENAME TO products")
    }
}
