package com.buylater.data.repository

import androidx.room.withTransaction
import com.buylater.data.local.AppDatabase
import com.buylater.data.local.dao.ProductDao
import com.buylater.data.local.dao.ShoppingListDao
import com.buylater.data.local.entity.ProductListCrossRef
import com.buylater.domain.model.ListSortRule
import com.buylater.domain.model.ShoppingList
import io.mockk.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ShoppingListRepositoryTest {

    private val productDao = mockk<ProductDao>(relaxed = true)
    private val listDao = mockk<ShoppingListDao>(relaxed = true)
    private val db = mockk<AppDatabase>()
    private val repository = ShoppingListRepositoryImpl(productDao, listDao, db)

    @Before
    fun setUp() {
        // withTransaction 是 RoomDatabase 的静态扩展：receiver(db) 占第一个参数，
        // 事务 block 是第二个参数，mock 为直接执行 block
        mockkStatic("androidx.room.RoomDatabaseKt")
        coEvery { db.withTransaction(any<suspend () -> Any?>()) } coAnswers {
            secondArg<suspend () -> Any?>().invoke()
        }
    }

    @Test
    fun `删除清单时清理关联`() = runTest {
        val list = ShoppingList("l1", "测试", "0xFF0A84FF", null, ListSortRule.CREATED_DESC, null)
        repository.deleteList(list)

        coVerify { listDao.deleteCrossRefsForList("l1") }
        coVerify { listDao.deleteList(any()) }
    }

    @Test
    fun `默认清单不可删除`() = runTest {
        val list = ShoppingList("default", "默认清单", "0xFF0A84FF", null, ListSortRule.CREATED_DESC, null)
        repository.deleteList(list)

        coVerify(exactly = 0) { listDao.deleteCrossRefsForList(any()) }
        coVerify(exactly = 0) { listDao.deleteList(any()) }
    }

    @Test
    fun `设置商品清单同步关联`() = runTest {
        repository.setProductLists("p1", listOf("l1", "l2"))

        coVerify { listDao.deleteCrossRefsForProduct("p1") }
        coVerify { listDao.insertCrossRef(ProductListCrossRef("p1", "l1")) }
        coVerify { listDao.insertCrossRef(ProductListCrossRef("p1", "l2")) }
    }
}
