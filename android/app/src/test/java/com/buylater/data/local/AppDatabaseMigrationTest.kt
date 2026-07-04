package com.buylater.data.local

import org.junit.Assert.assertEquals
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
}
