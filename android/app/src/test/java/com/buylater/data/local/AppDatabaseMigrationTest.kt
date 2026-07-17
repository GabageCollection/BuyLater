package com.buylater.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.junit.runners.JUnit4
import java.sql.Connection
import java.sql.DriverManager

/**
 * AppDatabase migration 测试
 *
 * 使用 JDBC SQLite 驱动在 JVM 上直接操作 SQLite 数据库，
 * 验证 migration SQL 的正确性。
 */
@RunWith(JUnit4::class)
class AppDatabaseMigrationTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `MIGRATION_5_6 添加 lastActionAt 列并迁移旧状态`() {
        val dbPath = tempFolder.root.absolutePath + "/test_migration_5_6.db"

        // 创建 version 5 的数据库
        createV5Schema(dbPath)

        val now = System.currentTimeMillis()
        val futureCoolingEnd = now + 86400000L // 1天后
        val pastCoolingEnd = now - 86400000L    // 1天前

        // 插入测试数据（version 5 schema，无 lastActionAt 列）
        insertProductV5(dbPath, "p1", "pending", now, null, null, null)
        insertProductV5(dbPath, "p2", "purchased", now, null, null, null)
        insertProductV5(dbPath, "p3", "want", now, futureCoolingEnd, null, null)
        insertProductV5(dbPath, "p4", "want", now, pastCoolingEnd, null, null)
        insertProductV5(dbPath, "p5", "want", now, null, 200.0, 100.0)
        insertProductV5(dbPath, "p6", "want", now, null, null, null, "summer_sale")
        insertProductV5(dbPath, "p7", "want", now, null, null, null)
        insertProductV5(dbPath, "p8", "captured", now, null, null, null)

        // 运行 MIGRATION_5_6
        executeMigration(dbPath)

        // 验证结果
        DriverManager.getConnection("jdbc:sqlite:$dbPath").use { conn ->
            conn.createStatement().use { stmt ->
                stmt.executeQuery("SELECT id, status, lastActionAt, updatedAt FROM products ORDER BY id").use { rs ->
                    var count = 0
                    while (rs.next()) { count++ }
                    assertEquals(8, count)
                }

                // p1: pending → review_due
                stmt.executeQuery("SELECT status, lastActionAt FROM products WHERE id = 'p1'").use { rs ->
                    rs.next()
                    assertEquals("review_due", rs.getString("status"))
                    assertEquals(now, rs.getLong("lastActionAt"))
                }

                // p2: purchased → bought
                stmt.executeQuery("SELECT status, lastActionAt FROM products WHERE id = 'p2'").use { rs ->
                    rs.next()
                    assertEquals("bought", rs.getString("status"))
                    assertEquals(now, rs.getLong("lastActionAt"))
                }

                // p3: want + coolingEndAt > now → cooling
                stmt.executeQuery("SELECT status, lastActionAt FROM products WHERE id = 'p3'").use { rs ->
                    rs.next()
                    assertEquals("cooling", rs.getString("status"))
                    assertEquals(now, rs.getLong("lastActionAt"))
                }

                // p4: want + coolingEndAt <= now → review_due
                stmt.executeQuery("SELECT status, lastActionAt FROM products WHERE id = 'p4'").use { rs ->
                    rs.next()
                    assertEquals("review_due", rs.getString("status"))
                    assertEquals(now, rs.getLong("lastActionAt"))
                }

                // p5: want + currentPrice > targetPrice → waiting_price
                stmt.executeQuery("SELECT status, lastActionAt FROM products WHERE id = 'p5'").use { rs ->
                    rs.next()
                    assertEquals("waiting_price", rs.getString("status"))
                    assertEquals(now, rs.getLong("lastActionAt"))
                }

                // p6: want + festivalId → waiting_festival
                stmt.executeQuery("SELECT status, lastActionAt FROM products WHERE id = 'p6'").use { rs ->
                    rs.next()
                    assertEquals("waiting_festival", rs.getString("status"))
                    assertEquals(now, rs.getLong("lastActionAt"))
                }

                // p7: want + 无特殊条件 → captured
                stmt.executeQuery("SELECT status, lastActionAt FROM products WHERE id = 'p7'").use { rs ->
                    rs.next()
                    assertEquals("captured", rs.getString("status"))
                    assertEquals(now, rs.getLong("lastActionAt"))
                }

                // p8: captured 保持不变
                stmt.executeQuery("SELECT status, lastActionAt FROM products WHERE id = 'p8'").use { rs ->
                    rs.next()
                    assertEquals("captured", rs.getString("status"))
                    assertEquals(now, rs.getLong("lastActionAt"))
                }
            }
        }
    }

    @Test
    fun `MIGRATION_5_6 lastActionAt 默认填充为 updatedAt`() {
        val dbPath = tempFolder.root.absolutePath + "/test_migration_5_6_lastActionAt.db"

        createV5Schema(dbPath)
        val now = System.currentTimeMillis()
        insertProductV5(dbPath, "p1", "captured", now, null, null, null)

        executeMigration(dbPath)

        DriverManager.getConnection("jdbc:sqlite:$dbPath").use { conn ->
            conn.createStatement().use { stmt ->
                stmt.executeQuery("SELECT lastActionAt, updatedAt FROM products WHERE id = 'p1'").use { rs ->
                    rs.next()
                    assertEquals(now, rs.getLong("lastActionAt"))
                    assertEquals(now, rs.getLong("updatedAt"))
                }
            }
        }
    }

    /**
     * 创建 version 5 的 SQLite 数据库 schema
     */
    private fun createV5Schema(dbPath: String) {
        DriverManager.getConnection("jdbc:sqlite:$dbPath").use { conn ->
            conn.createStatement().use { stmt ->
                stmt.execute(
                    """
                    CREATE TABLE products (
                        id TEXT PRIMARY KEY NOT NULL,
                        title TEXT NOT NULL,
                        reason TEXT,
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
            }
        }
    }

    /**
     * 执行 MIGRATION_5_6
     */
    private fun executeMigration(dbPath: String) {
        DriverManager.getConnection("jdbc:sqlite:$dbPath").use { conn ->
            conn.createStatement().use { stmt ->
                // 添加 lastActionAt 列
                stmt.execute("ALTER TABLE products ADD COLUMN lastActionAt INTEGER")

                // 重命名旧状态 id 为新 id
                stmt.execute(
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
                stmt.execute("UPDATE products SET lastActionAt = updatedAt WHERE lastActionAt IS NULL")
            }
        }
    }

    /**
     * 向 version 5 的 products 表插入数据
     */
    private fun insertProductV5(
        dbPath: String,
        id: String,
        status: String,
        updatedAt: Long,
        coolingEndAt: Long? = null,
        currentPrice: Double? = null,
        targetPrice: Double? = null,
        festivalId: String? = null,
    ) {
        DriverManager.getConnection("jdbc:sqlite:$dbPath").use { conn ->
            conn.prepareStatement(
                """
                INSERT INTO products (
                    id, title, reason, categoryId, status, priority, purchaseStrategy, tags,
                    currentPrice, targetPrice, platform, url, festivalId, reminderDate,
                    coolingStartAt, coolingEndAt, seriesName, budgetGroupId, note,
                    createdAt, updatedAt, purchasedAt, purchasedPrice, abandonedReason
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """.trimIndent()
            ).use { pstmt ->
                pstmt.setString(1, id)
                pstmt.setString(2, "商品$id")
                pstmt.setObject(3, null)
                pstmt.setString(4, "game_cart")
                pstmt.setString(5, status)
                pstmt.setString(6, "must")
                pstmt.setObject(7, null)
                pstmt.setObject(8, null)
                pstmt.setObject(9, currentPrice)
                pstmt.setObject(10, targetPrice)
                pstmt.setObject(11, null)
                pstmt.setObject(12, null)
                pstmt.setObject(13, festivalId)
                pstmt.setObject(14, null)
                pstmt.setObject(15, null)
                pstmt.setObject(16, coolingEndAt)
                pstmt.setObject(17, null)
                pstmt.setObject(18, null)
                pstmt.setObject(19, null)
                pstmt.setLong(20, updatedAt)
                pstmt.setLong(21, updatedAt)
                pstmt.setObject(22, null)
                pstmt.setObject(23, null)
                pstmt.setObject(24, null)
                pstmt.executeUpdate()
            }
        }
    }

    @Test
    fun `MIGRATION_2_3 重建 products 表并映射旧列`() {
        val dbPath = tempFolder.root.absolutePath + "/test_migration_2_3.db"

        createV2Schema(dbPath)
        val now = System.currentTimeMillis()
        val coolingStart = now - 7 * 86400000L
        insertProductV2(dbPath, "p1", priority = 5, link = "https://example.com/a",
            actualPrice = 299.0, coolingStart = coolingStart, coolingDays = 7, targetDate = now + 86400000L)
        insertProductV2(dbPath, "p2", priority = 3, link = null,
            actualPrice = null, coolingStart = null, coolingDays = null, targetDate = null)
        insertProductV2(dbPath, "p3", priority = 1, link = null,
            actualPrice = null, coolingStart = null, coolingDays = 3, targetDate = null)

        executeMigration2To3(dbPath)

        DriverManager.getConnection("jdbc:sqlite:$dbPath").use { conn ->
            conn.createStatement().use { stmt ->
                // 行数不变
                stmt.executeQuery("SELECT COUNT(*) AS c FROM products").use { rs ->
                    rs.next()
                    assertEquals(3, rs.getInt("c"))
                }

                // p1: name→title、category→categoryId、link→url、actualPrice→purchasedPrice、
                // targetDate→reminderDate、coolingStart+coolingDays→coolingEndAt、priority 5→must
                stmt.executeQuery("SELECT * FROM products WHERE id = 'p1'").use { rs ->
                    rs.next()
                    assertEquals("商品p1", rs.getString("title"))
                    assertEquals("game_cart", rs.getString("categoryId"))
                    assertEquals("must", rs.getString("priority"))
                    assertEquals("https://example.com/a", rs.getString("url"))
                    assertEquals(299.0, rs.getDouble("purchasedPrice"), 0.001)
                    assertEquals(now + 86400000L, rs.getLong("reminderDate"))
                    assertEquals(coolingStart, rs.getLong("coolingStartAt"))
                    assertEquals(coolingStart + 7 * 86400000L, rs.getLong("coolingEndAt"))
                }

                // p2: priority 3→optional，可空列为 NULL
                stmt.executeQuery("SELECT * FROM products WHERE id = 'p2'").use { rs ->
                    rs.next()
                    assertEquals("optional", rs.getString("priority"))
                    assertNull(rs.getString("url"))
                    assertNull(rs.getObject("coolingEndAt"))
                }

                // p3: priority 1→casual；有 coolingDays 但无 coolingStart → coolingEndAt 为 NULL
                stmt.executeQuery("SELECT * FROM products WHERE id = 'p3'").use { rs ->
                    rs.next()
                    assertEquals("casual", rs.getString("priority"))
                    assertNull(rs.getObject("coolingEndAt"))
                }
            }
        }
    }

    @Test
    fun `MIGRATION_6_7 重建 shopping_lists 并删除 iconName 列`() {
        val dbPath = tempFolder.root.absolutePath + "/test_migration_6_7.db"

        // version 6 的 shopping_lists（由已发布的 MIGRATION_3_4 创建，含 iconName 列）
        createV6ShoppingLists(dbPath, withIconName = true)
        insertShoppingListV6(dbPath, "default", "默认清单", "list", withIconName = true)
        insertShoppingListV6(dbPath, "wish", "心愿单", "star", withIconName = true)

        executeMigration6To7(dbPath)

        DriverManager.getConnection("jdbc:sqlite:$dbPath").use { conn ->
            conn.createStatement().use { stmt ->
                // iconName 列已删除
                val columns = mutableListOf<String>()
                stmt.executeQuery("PRAGMA table_info(shopping_lists)").use { rs ->
                    while (rs.next()) { columns.add(rs.getString("name")) }
                }
                assertEquals(listOf("id", "name", "colorHex", "budgetCap", "sortRule", "description"), columns)

                // 数据保留
                stmt.executeQuery("SELECT COUNT(*) AS c FROM shopping_lists").use { rs ->
                    rs.next()
                    assertEquals(2, rs.getInt("c"))
                }
                stmt.executeQuery("SELECT name, colorHex, sortRule FROM shopping_lists WHERE id = 'wish'").use { rs ->
                    rs.next()
                    assertEquals("心愿单", rs.getString("name"))
                    assertEquals("0xFF0A84FF", rs.getString("colorHex"))
                    assertEquals("created_desc", rs.getString("sortRule"))
                }
            }
        }
    }

    @Test
    fun `MIGRATION_6_7 对没有 iconName 列的旧表也能收敛`() {
        val dbPath = tempFolder.root.absolutePath + "/test_migration_6_7_no_icon.db"

        // 旧表没有 iconName 列时，显式列名的重建式迁移同样适用
        createV6ShoppingLists(dbPath, withIconName = false)
        insertShoppingListV6(dbPath, "default", "默认清单", null, withIconName = false)

        executeMigration6To7(dbPath)

        DriverManager.getConnection("jdbc:sqlite:$dbPath").use { conn ->
            conn.createStatement().use { stmt ->
                val columns = mutableListOf<String>()
                stmt.executeQuery("PRAGMA table_info(shopping_lists)").use { rs ->
                    while (rs.next()) { columns.add(rs.getString("name")) }
                }
                assertEquals(listOf("id", "name", "colorHex", "budgetCap", "sortRule", "description"), columns)

                stmt.executeQuery("SELECT name FROM shopping_lists WHERE id = 'default'").use { rs ->
                    rs.next()
                    assertEquals("默认清单", rs.getString("name"))
                }
            }
        }
    }

    /**
     * 创建 version 2 的 products 表 schema（MVP 版本）
     */
    private fun createV2Schema(dbPath: String) {
        DriverManager.getConnection("jdbc:sqlite:$dbPath").use { conn ->
            conn.createStatement().use { stmt ->
                stmt.execute(
                    """
                    CREATE TABLE products (
                        id TEXT PRIMARY KEY NOT NULL,
                        name TEXT NOT NULL,
                        category TEXT NOT NULL,
                        status TEXT NOT NULL,
                        currentPrice REAL,
                        targetPrice REAL,
                        tags TEXT,
                        festivalTags TEXT,
                        targetDate INTEGER,
                        releaseDate INTEGER,
                        coolingDays INTEGER,
                        coolingStart INTEGER,
                        series TEXT,
                        note TEXT,
                        imagePath TEXT,
                        link TEXT,
                        priority INTEGER NOT NULL,
                        actualPrice REAL,
                        purchasedAt INTEGER,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }
    }

    /**
     * 执行 MIGRATION_2_3
     */
    private fun executeMigration2To3(dbPath: String) {
        DriverManager.getConnection("jdbc:sqlite:$dbPath").use { conn ->
            conn.createStatement().use { stmt ->
                stmt.execute(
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
                stmt.execute(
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
                stmt.execute("DROP TABLE products")
                stmt.execute("ALTER TABLE products_new RENAME TO products")
            }
        }
    }

    /**
     * 向 version 2 的 products 表插入数据
     */
    private fun insertProductV2(
        dbPath: String,
        id: String,
        priority: Int,
        link: String?,
        actualPrice: Double?,
        coolingStart: Long?,
        coolingDays: Int?,
        targetDate: Long?,
    ) {
        DriverManager.getConnection("jdbc:sqlite:$dbPath").use { conn ->
            conn.prepareStatement(
                """
                INSERT INTO products (
                    id, name, category, status, currentPrice, targetPrice, tags, festivalTags,
                    targetDate, releaseDate, coolingDays, coolingStart, series, note, imagePath,
                    link, priority, actualPrice, purchasedAt, createdAt, updatedAt
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """.trimIndent()
            ).use { pstmt ->
                pstmt.setString(1, id)
                pstmt.setString(2, "商品$id")
                pstmt.setString(3, "game_cart")
                pstmt.setString(4, "want")
                pstmt.setObject(5, null)
                pstmt.setObject(6, null)
                pstmt.setObject(7, null)
                pstmt.setObject(8, null)
                pstmt.setObject(9, targetDate)
                pstmt.setObject(10, null)
                pstmt.setObject(11, coolingDays)
                pstmt.setObject(12, coolingStart)
                pstmt.setObject(13, null)
                pstmt.setObject(14, null)
                pstmt.setObject(15, null)
                pstmt.setObject(16, link)
                pstmt.setInt(17, priority)
                pstmt.setObject(18, actualPrice)
                pstmt.setObject(19, null)
                pstmt.setLong(20, 1000L)
                pstmt.setLong(21, 1000L)
                pstmt.executeUpdate()
            }
        }
    }

    /**
     * 创建 version 6 的 shopping_lists 表 schema（可选 iconName 列）
     */
    private fun createV6ShoppingLists(dbPath: String, withIconName: Boolean) {
        val iconColumn = if (withIconName) "iconName TEXT NOT NULL," else ""
        DriverManager.getConnection("jdbc:sqlite:$dbPath").use { conn ->
            conn.createStatement().use { stmt ->
                stmt.execute(
                    """
                    CREATE TABLE shopping_lists (
                        id TEXT PRIMARY KEY NOT NULL,
                        name TEXT NOT NULL,
                        $iconColumn
                        colorHex TEXT NOT NULL,
                        budgetCap REAL,
                        sortRule TEXT NOT NULL,
                        description TEXT
                    )
                    """.trimIndent()
                )
            }
        }
    }

    /**
     * 向 version 6 的 shopping_lists 表插入数据
     */
    private fun insertShoppingListV6(dbPath: String, id: String, name: String, iconName: String?, withIconName: Boolean) {
        DriverManager.getConnection("jdbc:sqlite:$dbPath").use { conn ->
            if (withIconName) {
                conn.prepareStatement(
                    "INSERT INTO shopping_lists (id, name, iconName, colorHex, budgetCap, sortRule, description) VALUES (?, ?, ?, ?, ?, ?, ?)"
                ).use { pstmt ->
                    pstmt.setString(1, id)
                    pstmt.setString(2, name)
                    pstmt.setString(3, iconName)
                    pstmt.setString(4, "0xFF0A84FF")
                    pstmt.setObject(5, null)
                    pstmt.setString(6, "created_desc")
                    pstmt.setObject(7, null)
                    pstmt.executeUpdate()
                }
            } else {
                conn.prepareStatement(
                    "INSERT INTO shopping_lists (id, name, colorHex, budgetCap, sortRule, description) VALUES (?, ?, ?, ?, ?, ?)"
                ).use { pstmt ->
                    pstmt.setString(1, id)
                    pstmt.setString(2, name)
                    pstmt.setString(3, "0xFF0A84FF")
                    pstmt.setObject(4, null)
                    pstmt.setString(5, "created_desc")
                    pstmt.setObject(6, null)
                    pstmt.executeUpdate()
                }
            }
        }
    }

    /**
     * 执行 MIGRATION_6_7
     */
    private fun executeMigration6To7(dbPath: String) {
        DriverManager.getConnection("jdbc:sqlite:$dbPath").use { conn ->
            conn.createStatement().use { stmt ->
                stmt.execute(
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
                stmt.execute(
                    """
                    INSERT INTO shopping_lists_new (id, name, colorHex, budgetCap, sortRule, description)
                    SELECT id, name, colorHex, budgetCap, sortRule, description FROM shopping_lists
                    """.trimIndent()
                )
                stmt.execute("DROP TABLE shopping_lists")
                stmt.execute("ALTER TABLE shopping_lists_new RENAME TO shopping_lists")
            }
        }
    }
}
