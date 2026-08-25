package com.buylater.data.backup

import com.buylater.data.local.entity.ProductEntity
import com.buylater.data.local.entity.ProductListCrossRef
import com.buylater.data.local.entity.ShoppingListEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * BackupSerializer 是纯 Kotlin 实现（不依赖 org.json/Android），
 * 备份格式的校验与容错逻辑全部在这里做纯 JVM 覆盖。
 */
class BackupSerializerTest {

    private val now = 1_752_800_000_000L

    @Test
    fun `导出导入往返保持全部数据`() {
        val data = BackupData(
            products = listOf(
                ProductEntity(
                    id = "p1", title = "机械键盘", reason = "旧键盘坏了",
                    categoryId = "digital", status = "cooling", priority = "must",
                    purchaseStrategy = "[]", tags = "[\"办公\"]",
                    currentPrice = 599.0, targetPrice = 499.0,
                    platform = "jd", url = "https://example.com/k",
                    festivalId = "double11", reminderDate = 1730000000000L,
                    coolingStartAt = 1720000000000L, coolingEndAt = 1720604800000L,
                    seriesName = "Keychron", budgetGroupId = null, note = "等降价",
                    createdAt = 1710000000000L, updatedAt = 1715000000000L,
                    purchasedAt = null, purchasedPrice = null, abandonedReason = null,
                    lastActionAt = 1715000000000L,
                ),
                ProductEntity(
                    id = "p2", title = "已买商品", reason = null,
                    categoryId = "daily", status = "bought", priority = "optional",
                    purchaseStrategy = null, tags = null,
                    currentPrice = null, targetPrice = null,
                    platform = null, url = null, festivalId = null, reminderDate = null,
                    coolingStartAt = null, coolingEndAt = null,
                    seriesName = null, budgetGroupId = null, note = null,
                    createdAt = 1700000000000L, updatedAt = 1701000000000L,
                    purchasedAt = 1700500000000L, purchasedPrice = 39.9,
                    abandonedReason = null, lastActionAt = null,
                ),
            ),
            shoppingLists = listOf(
                ShoppingListEntity("default", "默认清单", "0xFF0A84FF", null, "created_desc", null),
                ShoppingListEntity("l1", "数码", "0xFF34C759", 2000.0, "price_asc", "大件数码"),
            ),
            crossRefs = listOf(
                ProductListCrossRef("p1", "default"),
                ProductListCrossRef("p1", "l1"),
            ),
        )

        val restored = BackupSerializer.fromMap(BackupSerializer.toMap(data, exportedAt = now), now = now)

        assertEquals(data, restored)
    }

    @Test
    fun `缺少版本号报备份文件无效`() {
        val e = assertThrows(BackupFormatException::class.java) {
            BackupSerializer.fromMap(mapOf("products" to emptyList<Any>()))
        }
        assertTrue(e.message!!.startsWith("备份文件无效"))
    }

    @Test
    fun `备份版本过新报备份文件无效`() {
        val e = assertThrows(BackupFormatException::class.java) {
            BackupSerializer.fromMap(mapOf("version" to BackupSerializer.BACKUP_VERSION + 1))
        }
        assertTrue(e.message!!.contains("不支持的备份版本"))
    }

    @Test
    fun `版本号为零或负数报备份文件无效`() {
        assertThrows(BackupFormatException::class.java) {
            BackupSerializer.fromMap(mapOf("version" to 0))
        }
    }

    @Test
    fun `根节点不是对象报备份文件无效`() {
        assertThrows(BackupFormatException::class.java) {
            BackupSerializer.fromMap(listOf("not", "a", "map"))
        }
        assertThrows(BackupFormatException::class.java) {
            BackupSerializer.fromMap(null)
        }
    }

    @Test
    fun `三张表字段缺失时按空表处理`() {
        val data = BackupSerializer.fromMap(mapOf("version" to 1))
        assertEquals(BackupData(emptyList(), emptyList(), emptyList(), preferencesIncluded = false), data)
    }

    @Test
    fun `数组字段类型错误报备份文件无效`() {
        assertThrows(BackupFormatException::class.java) {
            BackupSerializer.fromMap(mapOf("version" to 1, "products" to "oops"))
        }
    }

    @Test
    fun `商品缺少必填字段报备份文件无效`() {
        // 缺 title
        assertThrows(BackupFormatException::class.java) {
            BackupSerializer.fromMap(mapOf("version" to 1, "products" to listOf(mapOf("id" to "p1"))))
        }
        // 缺 id
        assertThrows(BackupFormatException::class.java) {
            BackupSerializer.fromMap(mapOf("version" to 1, "products" to listOf(mapOf("title" to "x"))))
        }
        // id 空白
        assertThrows(BackupFormatException::class.java) {
            BackupSerializer.fromMap(
                mapOf("version" to 1, "products" to listOf(mapOf("id" to "  ", "title" to "x")))
            )
        }
    }

    @Test
    fun `商品可选字段缺失时使用默认值`() {
        val data = BackupSerializer.fromMap(
            mapOf(
                "version" to 1,
                "products" to listOf(mapOf("id" to "p1", "title" to "裸字段商品")),
            ),
            now = now,
        )
        val p = data.products.single()
        assertEquals("other", p.categoryId)
        assertEquals("captured", p.status)
        assertEquals("casual", p.priority)
        assertEquals(now, p.createdAt)
        assertEquals(now, p.updatedAt)
        assertNull(p.currentPrice)
        assertNull(p.note)
        assertNull(p.lastActionAt)
    }

    @Test
    fun `清单缺少必填字段报备份文件无效`() {
        assertThrows(BackupFormatException::class.java) {
            BackupSerializer.fromMap(mapOf("version" to 1, "shoppingLists" to listOf(mapOf("id" to "l1"))))
        }
    }

    @Test
    fun `清单可选字段缺失时使用默认值`() {
        val data = BackupSerializer.fromMap(
            mapOf("version" to 1, "shoppingLists" to listOf(mapOf("id" to "l1", "name" to "清单")))
        )
        val l = data.shoppingLists.single()
        assertEquals("0xFF0A84FF", l.colorHex)
        assertEquals("created_desc", l.sortRule)
        assertNull(l.budgetCap)
        assertNull(l.description)
    }

    @Test
    fun `关联记录缺少字段报备份文件无效`() {
        assertThrows(BackupFormatException::class.java) {
            BackupSerializer.fromMap(mapOf("version" to 1, "crossRefs" to listOf(mapOf("productId" to "p1"))))
        }
    }

    @Test
    fun `未知字段被忽略`() {
        val data = BackupSerializer.fromMap(
            mapOf(
                "version" to 1,
                "futureField" to "whatever",
                "products" to listOf(
                    mapOf("id" to "p1", "title" to "x", "brandNewColumn" to 42)
                ),
            )
        )
        assertEquals("p1", data.products.single().id)
    }

    @Test
    fun `JSON 数字自动转换为字段类型`() {
        // JSON 解析可能给出 Int/Double，Long/Double 字段都要能正确转换
        val data = BackupSerializer.fromMap(
            mapOf(
                "version" to 1,
                "products" to listOf(
                    mapOf(
                        "id" to "p1", "title" to "x",
                        "createdAt" to 123,           // Int -> Long
                        "updatedAt" to 1.5e11,        // Double -> Long
                        "currentPrice" to 199,        // Int -> Double
                    )
                ),
            )
        )
        val p = data.products.single()
        assertEquals(123L, p.createdAt)
        assertEquals(150000000000L, p.updatedAt)
        assertEquals(199.0, p.currentPrice!!, 0.0001)
    }

    @Test
    fun `关联指向不存在的数据时拒绝恢复`() {
        assertThrows(BackupFormatException::class.java) {
            BackupSerializer.fromMap(
                mapOf(
                    "version" to BackupSerializer.BACKUP_VERSION,
                    "products" to listOf(mapOf("id" to "p1", "title" to "商品")),
                    "crossRefs" to listOf(mapOf("productId" to "p1", "listId" to "missing")),
                )
            )
        }
    }

    @Test
    fun `非法价格和非法购物节日期时拒绝恢复`() {
        assertThrows(BackupFormatException::class.java) {
            BackupSerializer.fromMap(
                mapOf(
                    "version" to BackupSerializer.BACKUP_VERSION,
                    "products" to listOf(mapOf("id" to "p1", "title" to "商品", "currentPrice" to -1)),
                )
            )
        }
        assertThrows(BackupFormatException::class.java) {
            BackupSerializer.fromMap(
                mapOf(
                    "version" to BackupSerializer.BACKUP_VERSION,
                    "festivalDates" to mapOf("customDates" to mapOf("double11" to "2026-99-99")),
                )
            )
        }
    }
}
