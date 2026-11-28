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
 * 备份格式的序列化、校验与容错逻辑，全部在纯 JVM 覆盖。
 * 直接用 JSON 文本作为输入，与真实备份文件保持一致。
 */
class BackupSerializerTest {

    private val now = 1_752_800_000_000L

    private fun decode(json: String): BackupData = BackupSerializer.fromJson(json, now = now)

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
                    id = "p2", title = "已买商品",
                    categoryId = "daily", status = "bought", priority = "optional",
                    currentPrice = null, targetPrice = null,
                    createdAt = 1700000000000L, updatedAt = 1701000000000L,
                    purchasedAt = 1700500000000L, purchasedPrice = 39.9,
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

        val json = BackupSerializer.toJson(data, exportedAt = now)
        val restored = BackupSerializer.fromJson(json, now = now)

        assertEquals(data, restored)
    }

    @Test
    fun `缺少版本号不能识别为备份`() {
        assertThrows(BackupFormatException::class.java) { decode("""{"products":[],"shoppingLists":[],"crossRefs":[]}""") }
    }

    @Test
    fun `备份版本过新报备份文件无效`() {
        val e = assertThrows(BackupFormatException::class.java) {
            decode("""{"products":[],"shoppingLists":[],"crossRefs":[],"format":"BuyLater","version":${BackupSerializer.BACKUP_VERSION + 1}}""")
        }
        assertTrue(e.message!!.contains("不支持的备份版本"))
    }

    @Test
    fun `版本号为零或负数报备份文件无效`() {
        assertThrows(BackupFormatException::class.java) { decode("""{"products":[],"shoppingLists":[],"crossRefs":[],"format":"BuyLater","version":0}""") }
        assertThrows(BackupFormatException::class.java) { decode("""{"products":[],"shoppingLists":[],"crossRefs":[],"format":"BuyLater","version":-1}""") }
    }

    @Test
    fun `根节点不是对象报备份文件无效`() {
        assertThrows(BackupFormatException::class.java) { decode("""["not","a","map"]""") }
        assertThrows(BackupFormatException::class.java) { decode("""null""") }
        assertThrows(BackupFormatException::class.java) { decode("""这不是 JSON""") }
    }

    @Test
    fun `三张表字段缺失拒绝恢复`() {
        assertThrows(BackupFormatException::class.java) { decode("""{"version":1}""") }
    }

    @Test
    fun `数组字段类型错误报备份文件无效`() {
        assertThrows(BackupFormatException::class.java) {
            decode("""{"shoppingLists":[],"crossRefs":[],"format":"BuyLater","version":1,"products":"oops"}""")
        }
    }

    @Test
    fun `商品缺少必填字段报备份文件无效`() {
        // 缺 title
        assertThrows(BackupFormatException::class.java) {
            decode("""{"shoppingLists":[],"crossRefs":[],"format":"BuyLater","version":1,"products":[{"id":"p1"}]}""")
        }
        // 缺 id
        assertThrows(BackupFormatException::class.java) {
            decode("""{"shoppingLists":[],"crossRefs":[],"format":"BuyLater","version":1,"products":[{"title":"x"}]}""")
        }
    }

    @Test
    fun `商品可选字段缺失时使用默认值`() {
        val data = decode("""{"shoppingLists":[],"crossRefs":[],"format":"BuyLater","version":1,"products":[{"id":"p1","title":"裸字段商品"}]}""")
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
            decode("""{"products":[],"crossRefs":[],"format":"BuyLater","version":1,"shoppingLists":[{"id":"l1"}]}""")
        }
    }

    @Test
    fun `清单可选字段缺失时使用默认值`() {
        val data = decode("""{"products":[],"crossRefs":[],"format":"BuyLater","version":1,"shoppingLists":[{"id":"l1","name":"清单"}]}""")
        val l = data.shoppingLists.single()
        assertEquals("0xFF0A84FF", l.colorHex)
        assertEquals("created_desc", l.sortRule)
        assertNull(l.budgetCap)
        assertNull(l.description)
    }

    @Test
    fun `关联记录缺少字段报备份文件无效`() {
        assertThrows(BackupFormatException::class.java) {
            decode("""{"products":[],"shoppingLists":[],"format":"BuyLater","version":1,"crossRefs":[{"productId":"p1"}]}""")
        }
    }

    @Test
    fun `未知字段被忽略`() {
        val data = decode(
            """{"shoppingLists":[],"crossRefs":[],"format":"BuyLater","version":1,"futureField":"whatever","products":[{"id":"p1","title":"x","brandNewColumn":42}]}"""
        )
        assertEquals("p1", data.products.single().id)
    }

    @Test
    fun `JSON 数字自动转换为字段类型`() {
        // JSON 数字可能是整数或小数，Long/Double 字段都要能正确转换
        val data = decode(
            """{"shoppingLists":[],"crossRefs":[],"format":"BuyLater","version":1,"products":[{"id":"p1","title":"x","createdAt":123,"updatedAt":150000000000,"currentPrice":199}]}"""
        )
        val p = data.products.single()
        assertEquals(123L, p.createdAt)
        assertEquals(150000000000L, p.updatedAt)
        assertEquals(199.0, p.currentPrice!!, 0.0001)
    }

    @Test
    fun `关联指向不存在的数据时拒绝恢复`() {
        assertThrows(BackupFormatException::class.java) {
            decode(
                """{"shoppingLists":[],"format":"BuyLater","version":${BackupSerializer.BACKUP_VERSION},"products":[{"id":"p1","title":"商品"}],
                   "crossRefs":[{"productId":"p1","listId":"missing"}]}"""
            )
        }
    }

    @Test
    fun `非法价格和非法购物节日期时拒绝恢复`() {
        assertThrows(BackupFormatException::class.java) {
            decode(
                """{"shoppingLists":[],"crossRefs":[],"format":"BuyLater","version":${BackupSerializer.BACKUP_VERSION},"products":[{"id":"p1","title":"商品","currentPrice":-1}]}"""
            )
        }
        assertThrows(BackupFormatException::class.java) {
            decode(
                """{"products":[],"shoppingLists":[],"crossRefs":[],"format":"BuyLater","version":${BackupSerializer.BACKUP_VERSION},"festivalDates":{"customDates":{"double11":"2026-99-99"}}}"""
            )
        }
    }

    @Test
    fun `v1 备份缺少偏好字段时标记为未包含偏好`() {
        val data = decode("""{"products":[],"shoppingLists":[],"crossRefs":[],"format":"BuyLater","version":1}""")
        assertEquals(false, data.preferencesIncluded)
    }

    @Test
    fun `v2 备份包含偏好字段`() {
        val data = decode(
            """{"products":[],"shoppingLists":[],"crossRefs":[],"format":"BuyLater","version":2,"settings":{"theme":"DARK","notificationsEnabled":false,"onboardingCompleted":true}}"""
        )
        assertEquals(true, data.preferencesIncluded)
        assertEquals("DARK", data.settings.theme)
        assertEquals(false, data.settings.notificationsEnabled)
    }

    @Test
    fun `v1 备份旧状态可正常恢复并归一到新版状态`() {
        val data = decode(
            """{"shoppingLists":[],"crossRefs":[],"version":1,"products":[
                {"id":"p1","title":"旧记录","status":"want"},
                {"id":"p2","title":"旧复盘","status":"pending"},
                {"id":"p3","title":"旧已买","status":"purchased"}
            ]}"""
        )
        assertEquals(listOf("captured", "review_due", "bought"), data.products.map { it.status })
    }

    @Test
    fun `清单缺少或空白 ID 和名称时拒绝恢复`() {
        assertThrows(BackupFormatException::class.java) {
            decode("""{"products":[],"crossRefs":[],"format":"BuyLater","version":3,"shoppingLists":[{"id":" ","name":"清单"}]}""")
        }
        assertThrows(BackupFormatException::class.java) {
            decode("""{"products":[],"crossRefs":[],"format":"BuyLater","version":3,"shoppingLists":[{"id":"l1","name":"  "}]}""")
        }
    }

    @Test
    fun `路由不安全字符的 ID 拒绝恢复`() {
        assertThrows(BackupFormatException::class.java) {
            decode("""{"shoppingLists":[],"crossRefs":[],"format":"BuyLater","version":3,"products":[{"id":"p/1","title":"坏ID"}]}""")
        }
        assertThrows(BackupFormatException::class.java) {
            decode("""{"products":[],"crossRefs":[],"format":"BuyLater","version":3,"shoppingLists":[{"id":"l?1","name":"坏清单"}]}""")
        }
    }
}
